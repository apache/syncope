/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.syncope.core.spring.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.jca.JCAContext;
import com.nimbusds.jose.util.Base64URL;
import com.nimbusds.jwt.JWTClaimsSet;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.spring.security.jws.MSEntraAccessTokenJWSVerifier;
import org.springframework.transaction.annotation.Transactional;

/**
 * JWT authorisation for access tokens issued by Microsoft Entra (formerly Azure)
 * for Microsoft Entra-only applications (v1.0 tokens)
 * cf. https://learn.microsoft.com/en-us/entra/identity-platform/access-tokens
 *
 * <p>
 * Used to allow calls to Syncope REST endpoints with a Bearer token obtained from Microsoft Entra.
 * Tokens matching the configured tenant, audience and validity window are mapped to the single configured
 * {@code authUsername}; optional required roles and scopes can further restrict which tokens are accepted.
 * </p>
 */
public class MSEntraJWTSSOProvider implements JWTSSOProvider {

    protected static Set<String> claimValues(final JWTClaimsSet jwtClaims, final String claimName) {
        Set<String> values = new HashSet<>();
        switch (jwtClaims.getClaim(claimName)) {
            case null -> {
            }
            case String value -> {
                for (String token : value.split("\\s+")) {
                    if (!token.isBlank()) {
                        values.add(token);
                    }
                }
            }
            case Collection<?> collection -> {
                for (Object item : collection) {
                    if (item instanceof String value && !value.isBlank()) {
                        values.add(value);
                    }
                }
            }
            default -> {
            }
        }
        return values;
    }

    protected static boolean matchesRequiredValues(final Set<String> required, final Set<String> actual) {
        return required.stream().allMatch(actual::contains);
    }

    protected final UserDAO userDAO;

    protected final AuthDataAccessor authDataAccessor;

    protected final String tenantId;

    protected final String appId;

    protected final String authUsername;

    protected final Duration clockSkew;

    protected final MSEntraAccessTokenJWSVerifier verifier;

    protected final Set<String> requiredRoles;

    protected final Set<String> requiredScopes;

    public MSEntraJWTSSOProvider(
            final UserDAO userDAO,
            final AuthDataAccessor authDataAccessor,
            final String tenantId,
            final String appId,
            final String authUsername,
            final Duration clockSkew,
            final MSEntraAccessTokenJWSVerifier verifier) {

        this(userDAO, authDataAccessor, tenantId, appId, authUsername, clockSkew, verifier, Set.of(), Set.of());
    }

    public MSEntraJWTSSOProvider(
            final UserDAO userDAO,
            final AuthDataAccessor authDataAccessor,
            final String tenantId,
            final String appId,
            final String authUsername,
            final Duration clockSkew,
            final MSEntraAccessTokenJWSVerifier verifier,
            final Set<String> requiredRoles,
            final Set<String> requiredScopes) {

        this.userDAO = userDAO;
        this.authDataAccessor = authDataAccessor;
        this.tenantId = tenantId;
        this.appId = appId;
        this.authUsername = authUsername;
        this.clockSkew = clockSkew;
        this.verifier = verifier;
        this.requiredRoles = Optional.ofNullable(requiredRoles).map(Set::copyOf).orElse(Set.of());
        this.requiredScopes = Optional.ofNullable(requiredScopes).map(Set::copyOf).orElse(Set.of());
    }

    @Override
    public String getIssuer() {
        return "https://sts.windows.net/%s/".formatted(tenantId);
    }

    @Override
    public Set<JWSAlgorithm> supportedJWSAlgorithms() {
        return verifier.supportedJWSAlgorithms();
    }

    @Override
    public JCAContext getJCAContext() {
        return verifier.getJCAContext();
    }

    /*
     * When parsing the token, you must [...] ensure the token meets these requirements:
     *
     * - The token was sent in the HTTP Authorization header with "Bearer" scheme.
     * - The token is valid JSON that conforms to the JWT standard.
     * - The token contains an "issuer" claim with one of the highlighted values for non-governmental cases.
     * - The token contains an "audience" claim with a value equal to the Microsoft App ID.
     * - The token is within its validity period. Industry-standard clock-skew is 5 minutes.
     * - The token has a valid cryptographic signature with a key listed in the OpenID keys document that was retrieved
     * from the `jwks_uri` property in the OpenID metadata document via GET request.
     *
     * cf. https://learn.microsoft.com/en-us/entra/identity-platform/security-tokens#validate-security-tokens
     */
    @Override
    public boolean verify(final JWSHeader header, final byte[] signingInput, final Base64URL signature)
            throws JOSEException {

        return verifier.verify(header, signingInput, signature);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<ResolvedClaims> resolve(final JWTClaimsSet jwtClaims) {
        if (!getIssuer().equals(jwtClaims.getIssuer())) {
            return Optional.empty();
        }

        User authUser = userDAO.findByUsername(authUsername).orElse(null);
        if (authUser == null) {
            return Optional.empty();
        }

        List<String> audience = jwtClaims.getAudience();
        Date issuedDate = jwtClaims.getIssueTime();
        Date notBeforeDate = jwtClaims.getNotBeforeTime();
        Date expiredDate = jwtClaims.getExpirationTime();
        if (audience == null || !audience.contains(appId)
                || issuedDate == null || notBeforeDate == null || expiredDate == null) {

            return Optional.empty();
        }

        Instant now = OffsetDateTime.now(ZoneOffset.UTC).toInstant();
        Instant issued = issuedDate.toInstant();
        Instant notBefore = notBeforeDate.toInstant();
        Instant expired = expiredDate.toInstant();
        if (!now.isAfter(issued.minus(clockSkew))
                || !now.isAfter(notBefore.minus(clockSkew))
                || !now.isBefore(expired.plus(clockSkew))) {

            return Optional.empty();
        }

        if (!matchesRequiredValues(requiredRoles, claimValues(jwtClaims, "roles"))
                || !matchesRequiredValues(requiredScopes, claimValues(jwtClaims, "scp"))) {

            return Optional.empty();
        }

        Set<SyncopeGrantedAuthority> authorities = authDataAccessor.getAuthorities(authUser.getUsername(), null);
        return Optional.of(new ResolvedClaims(authUser, authorities));
    }
}
