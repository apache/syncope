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
package org.apache.syncope.core.logic.oidc;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.oauth2.sdk.ParseException;
import com.nimbusds.oauth2.sdk.auth.ClientAuthentication;
import com.nimbusds.oauth2.sdk.id.Issuer;
import com.nimbusds.openid.connect.sdk.SubjectType;
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.apache.syncope.common.lib.to.OIDCC4UIProviderTO;
import org.apache.syncope.core.persistence.api.entity.OIDCC4UIProvider;
import org.pac4j.core.context.session.SessionStore;
import org.pac4j.core.http.callback.NoParameterCallbackUrlResolver;
import org.pac4j.oidc.client.OidcClient;
import org.pac4j.oidc.config.OidcConfiguration;
import org.pac4j.oidc.credentials.clientauth.DefaultClientAuthenticationBuilder;
import org.pac4j.oidc.metadata.StaticOidcOpMetadataResolver;
import org.pac4j.oidc.profile.creator.TokenValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Basic in-memory cache for the {@link OidcConfiguration} of available OIDC providers.
 * A fresh {@link OidcClient} is created for each request so that request-specific
 * settings, such as the callback URL, are never shared across concurrent requests.
 */
public class OIDCClientCache {

    protected static final Logger LOG = LoggerFactory.getLogger(OIDCClientCache.class);

    protected static final Function<String, String> DISCOVERY_URI =
            issuer -> issuer + "/.well-known/openid-configuration";

    protected static OIDCProviderMetadata fetchMetadata(final String issuer)
            throws IOException, InterruptedException, ParseException {

        String discoveryDocumentURI = DISCOVERY_URI.apply(issuer);
        HttpResponse<String> response = HttpClient.newBuilder().build().send(
                HttpRequest.newBuilder(URI.create(discoveryDocumentURI)).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        return OIDCProviderMetadata.parse(response.body());
    }

    public static void importMetadata(final OIDCC4UIProviderTO opTO)
            throws IOException, InterruptedException, ParseException {

        OIDCProviderMetadata metadata = fetchMetadata(opTO.getIssuer());

        opTO.setIssuer(
                Optional.ofNullable(metadata.getIssuer()).map(Issuer::getValue).orElse(null));
        opTO.setJwksUri(
                Optional.ofNullable(metadata.getJWKSetURI()).map(URI::toASCIIString).orElse(null));
        opTO.setAuthorizationEndpoint(
                Optional.ofNullable(metadata.getAuthorizationEndpointURI()).map(URI::toASCIIString).orElse(null));
        opTO.setTokenEndpoint(
                Optional.ofNullable(metadata.getTokenEndpointURI()).map(URI::toASCIIString).orElse(null));
        opTO.setUserinfoEndpoint(
                Optional.ofNullable(metadata.getUserInfoEndpointURI()).map(URI::toASCIIString).orElse(null));
        opTO.setEndSessionEndpoint(
                Optional.ofNullable(metadata.getEndSessionEndpointURI()).map(URI::toASCIIString).orElse(null));
        Optional.ofNullable(metadata.getScopes()).ifPresent(s -> opTO.getScopes().addAll(s.toStringList()));
    }

    protected final Map<String, OidcConfiguration> cache = new ConcurrentHashMap<>();

    protected final boolean useNonce;

    public OIDCClientCache(final SessionStore sessionStore) {
        useNonce = !(sessionStore instanceof NoOpSessionStore);
    }

    public OidcClient get(final OIDCC4UIProvider op, final String callbackUrl) {
        OidcConfiguration cfg = cache.computeIfAbsent(op.getName(), name -> createConfiguration(op));

        OidcClient client = new OidcClient(cfg);
        client.setName(op.getName());
        client.setCallbackUrlResolver(new NoParameterCallbackUrlResolver());
        client.setCallbackUrl(callbackUrl);
        client.init();
        return client;
    }

    protected OidcConfiguration createConfiguration(final OIDCC4UIProvider op) {
        OidcConfiguration cfg = new OidcConfiguration();
        cfg.setClientId(op.getClientID());
        cfg.setSecret(op.getClientSecret());
        cfg.setScope(String.join(" ", op.getScopes()));
        cfg.setUseNonce(useNonce);

        OIDCProviderMetadata metadata = new OIDCProviderMetadata(
                new Issuer(op.getIssuer()),
                List.of(SubjectType.PUBLIC),
                Optional.ofNullable(op.getJwksUri()).map(URI::create).orElse(null));
        metadata.setAuthorizationEndpointURI(
                Optional.ofNullable(op.getAuthorizationEndpoint()).map(URI::create).orElse(null));
        metadata.setTokenEndpointURI(
                Optional.ofNullable(op.getTokenEndpoint()).map(URI::create).orElse(null));
        metadata.setUserInfoEndpointURI(
                Optional.ofNullable(op.getUserinfoEndpoint()).map(URI::create).orElse(null));
        metadata.setEndSessionEndpointURI(
                Optional.ofNullable(op.getEndSessionEndpoint()).map(URI::create).orElse(null));
        if (op.getHasDiscovery()) {
            try {
                OIDCProviderMetadata fetched = fetchMetadata(op.getIssuer());

                metadata.setIDTokenJWSAlgs(fetched.getIDTokenJWSAlgs());

                metadata.setSupportsBackChannelLogout(fetched.supportsBackChannelLogout());
                metadata.setSupportsBackChannelLogoutSession(fetched.supportsBackChannelLogoutSession());
            } catch (Exception e) {
                LOG.error("While fetching OIDC metadata for issuer {}", op.getIssuer(), e);
                metadata.setIDTokenJWSAlgs(List.of(JWSAlgorithm.HS256));
            }
        }
        cfg.setOpMetadataResolver(new StaticOidcOpMetadataResolver(cfg, metadata) {

            @Override
            public boolean hasChanged() {
                return true;
            }

            @Override
            public ClientAuthentication getClientAuthenticationTokenEndpoint() {
                if (clientAuthToken == null) {
                    clientAuthToken = new DefaultClientAuthenticationBuilder(
                            configuration, metadata, metadata.getTokenEndpointURI());
                    clientAuthToken.buildClientAuthentication();
                }
                return super.getClientAuthenticationTokenEndpoint();
            }

            @Override
            protected TokenValidator createTokenValidator() {
                return new TokenValidator(configuration, metadata);
            }
        });
        ((StaticOidcOpMetadataResolver) cfg.getOpMetadataResolver()).init();

        return cfg;
    }

    public boolean removeAll(final String opName) {
        return cache.remove(opName) != null;
    }
}
