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
package org.apache.syncope.core.starter;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jose.jca.JCAContext;
import com.nimbusds.jose.util.Base64URL;
import com.nimbusds.jwt.JWTClaimsSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.core.persistence.api.ApplicationContextProvider;
import org.apache.syncope.core.persistence.api.dao.AnySearchDAO;
import org.apache.syncope.core.persistence.api.dao.search.AttrCond;
import org.apache.syncope.core.persistence.api.dao.search.SearchCond;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.spring.security.AuthDataAccessor;
import org.apache.syncope.core.spring.security.JWTSSOProvider;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.apache.syncope.fit.core.reference.CustomJWTSSOProvider;
import org.springframework.transaction.annotation.Transactional;

/**
 * Native FIT equivalent of {@code CustomJWTSSOProvider}: {@code AuthDataAccessor} is resolved at call time instead
 * of being injected through the {@code @Lazy} proxy, whose AOT-generated CGLIB class is not available in Native Image.
 */
public class NativeCustomJWTSSOProvider implements JWTSSOProvider {

    private final JWSVerifier delegate;

    private final AnySearchDAO anySearchDAO;

    public NativeCustomJWTSSOProvider(final AnySearchDAO anySearchDAO) {
        try {
            this.delegate = new MACVerifier(CustomJWTSSOProvider.CUSTOM_KEY);
        } catch (JOSEException e) {
            throw new IllegalStateException("Could not create JWT verifier", e);
        }
        this.anySearchDAO = anySearchDAO;
    }

    @Override
    public String getIssuer() {
        return CustomJWTSSOProvider.ISSUER;
    }

    @Override
    public Set<JWSAlgorithm> supportedJWSAlgorithms() {
        return delegate.supportedJWSAlgorithms();
    }

    @Override
    public JCAContext getJCAContext() {
        return delegate.getJCAContext();
    }

    @Override
    public boolean verify(
            final JWSHeader header,
            final byte[] signingInput,
            final Base64URL signature) throws JOSEException {

        return delegate.verify(header, signingInput, signature);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<ResolvedClaims> resolve(final JWTClaimsSet jwtClaims) {
        AttrCond userIdCond = new AttrCond();
        userIdCond.setSchema("userId");
        userIdCond.setType(AttrCond.Type.EQ);
        userIdCond.setExpression(jwtClaims.getSubject());

        List<User> matching = anySearchDAO.search(SearchCond.of(userIdCond), AnyTypeKind.USER);
        if (matching.size() == 1) {
            User user = matching.getFirst();
            Set<SyncopeGrantedAuthority> authorities = ApplicationContextProvider.getApplicationContext().
                    getBean(AuthDataAccessor.class).getAuthorities(user.getUsername(), null);

            return Optional.of(new ResolvedClaims(user, authorities));
        }

        return Optional.empty();
    }
}
