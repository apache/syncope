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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.oauth2.sdk.id.Issuer;
import com.nimbusds.openid.connect.sdk.SubjectType;
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.apache.syncope.core.persistence.api.entity.OIDCC4UIProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.pac4j.core.context.session.SessionStore;
import org.pac4j.oidc.client.OidcClient;
import org.pac4j.oidc.config.OidcConfiguration;
import org.pac4j.oidc.metadata.StaticOidcOpMetadataResolver;

class OIDCClientCacheTest {

    private static OIDCC4UIProvider provider() {
        OIDCC4UIProvider op = mock(OIDCC4UIProvider.class);
        when(op.getName()).thenReturn("op");
        when(op.getClientID()).thenReturn("clientID");
        when(op.getClientSecret()).thenReturn("clientSecret");
        when(op.getIssuer()).thenReturn("https://op.example.com");
        when(op.getJwksUri()).thenReturn("https://op.example.com/jwks");
        when(op.getAuthorizationEndpoint()).thenReturn("https://op.example.com/authorize");
        when(op.getTokenEndpoint()).thenReturn("https://op.example.com/token");
        when(op.getUserinfoEndpoint()).thenReturn("https://op.example.com/userinfo");
        when(op.getEndSessionEndpoint()).thenReturn("https://op.example.com/logout");
        when(op.getScopes()).thenReturn(List.of("openid", "email"));
        when(op.getHasDiscovery()).thenReturn(false);
        return op;
    }

    private OIDCC4UIProvider provider;

    private OIDCClientCache cache;

    @BeforeEach
    void setUp() {
        provider = mock(OIDCC4UIProvider.class);
        when(provider.getName()).thenReturn("provider");

        cache = new OIDCClientCache(NoOpSessionStore.INSTANCE) {

            @Override
            protected OidcConfiguration createConfiguration(final OIDCC4UIProvider op) {
                OidcConfiguration cfg = new OidcConfiguration();
                cfg.setClientId("clientId");
                cfg.setSecret("clientSecret");
                cfg.setScope("openid");

                OIDCProviderMetadata metadata = new OIDCProviderMetadata(
                        new Issuer("https://issuer.example"),
                        List.of(SubjectType.PUBLIC),
                        URI.create("https://issuer.example/jwks"));
                metadata.setIDTokenJWSAlgs(new ArrayList<>(List.of(JWSAlgorithm.RS256)));
                metadata.setAuthorizationEndpointURI(URI.create("https://issuer.example/authorize"));
                metadata.setTokenEndpointURI(URI.create("https://issuer.example/token"));
                cfg.setOpMetadataResolver(new StaticOidcOpMetadataResolver(cfg, metadata));
                ((StaticOidcOpMetadataResolver) cfg.getOpMetadataResolver()).init();

                return cfg;
            }
        };
    }

    @Test
    void nonceOnlyWithRealSessionStore() {
        assertFalse(new OIDCClientCache(NoOpSessionStore.INSTANCE).useNonce);
        assertTrue(new OIDCClientCache(mock(SessionStore.class)).useNonce);
    }

    @Test
    void getWithDiscoveryAndRemove() {
        OIDCClientCache discoveryCache = new OIDCClientCache(NoOpSessionStore.INSTANCE);

        assertFalse(discoveryCache.removeAll("op"));

        OIDCProviderMetadata metadata = new OIDCProviderMetadata(
                new Issuer("https://op.example.com"),
                List.of(SubjectType.PUBLIC),
                URI.create("https://op.example.com/jwks"));
        metadata.setIDTokenJWSAlgs(new ArrayList<>(List.of(JWSAlgorithm.RS256)));

        OIDCC4UIProvider op = provider();
        when(op.getHasDiscovery()).thenReturn(true);

        try (MockedStatic<OIDCClientCache> mocked = mockStatic(OIDCClientCache.class)) {
            mocked.when(() -> OIDCClientCache.fetchMetadata("https://op.example.com")).thenReturn(metadata);

            OidcClient client = discoveryCache.get(op, "https://client.example.com/callback");

            assertEquals("https://client.example.com/callback", client.getCallbackUrl());
            assertFalse(client.getConfiguration().isUseNonce());
        }

        assertTrue(discoveryCache.removeAll("op"));
        assertFalse(discoveryCache.removeAll("op"));
    }

    @Test
    void perRequestCallbackUrlsAreIsolated() {
        OidcClient legitimate = cache.get(provider, "https://syncope.example/oidcc4ui/code-consumer");
        OidcClient attacker = cache.get(provider, "https://attacker.example/callback");

        assertNotSame(legitimate, attacker);
        assertEquals("https://syncope.example/oidcc4ui/code-consumer", legitimate.getCallbackUrl());
        assertEquals("https://attacker.example/callback", attacker.getCallbackUrl());
        assertSame(legitimate.getConfiguration(), attacker.getConfiguration());
    }

    @Test
    void removeAllEvictsCachedConfiguration() {
        OidcClient first = cache.get(provider, "https://syncope.example/oidcc4ui/code-consumer");

        assertTrue(cache.removeAll(provider.getName()));
        assertFalse(cache.removeAll(provider.getName()));

        OidcClient second = cache.get(provider, "https://syncope.example/oidcc4ui/code-consumer");
        assertNotSame(first.getConfiguration(), second.getConfiguration());
    }
}
