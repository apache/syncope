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
package org.apache.syncope.core.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.oauth2.sdk.id.Issuer;
import com.nimbusds.openid.connect.sdk.AuthenticationRequest;
import com.nimbusds.openid.connect.sdk.SubjectType;
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.cache.Cache;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.oidc.OIDCRequest;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.core.logic.oidc.NoOpSessionStore;
import org.apache.syncope.core.logic.oidc.OIDCClientCache;
import org.apache.syncope.core.logic.oidc.OIDCUserManager;
import org.apache.syncope.core.persistence.api.dao.AccessTokenDAO;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.dao.OIDCC4UIProviderDAO;
import org.apache.syncope.core.persistence.api.entity.OIDCC4UIProvider;
import org.apache.syncope.core.provisioning.api.data.AccessTokenDataBinder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pac4j.core.http.callback.NoParameterCallbackUrlResolver;
import org.pac4j.oidc.client.OidcClient;
import org.pac4j.oidc.config.OidcConfiguration;
import org.pac4j.oidc.metadata.StaticOidcOpMetadataResolver;

class OIDCC4UILogicTest {

    private OIDCClientCache loginCache;

    private OIDCC4UIProviderDAO opDAO;

    private Cache<String, String> stateCache;

    private OIDCC4UILogic logic;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        loginCache = mock(OIDCClientCache.class);
        opDAO = mock(OIDCC4UIProviderDAO.class);
        stateCache = mock(Cache.class);

        logic = new OIDCC4UILogic(
                loginCache,
                mock(OIDCClientCache.class),
                mock(AccessTokenDataBinder.class),
                opDAO,
                mock(AccessTokenDAO.class),
                mock(OIDCUserManager.class),
                NoOpSessionStore.INSTANCE,
                stateCache);
    }

    private static OidcClient oidcClient() {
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
        cfg.getOpMetadataResolver().init();

        OidcClient client = new OidcClient(cfg);
        client.setName("op");
        client.setCallbackUrlResolver(new NoParameterCallbackUrlResolver());
        client.setCallbackUrl("https://client.example.com/callback");
        client.init();
        return client;
    }

    private OIDCC4UIProvider provider() {
        OIDCC4UIProvider op = mock(OIDCC4UIProvider.class);
        when(op.getName()).thenReturn("op");
        return op;
    }

    @Test
    void createLoginRequestStoresStateUnderRequestId() throws Exception {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");
        when(loginCache.get(op, "https://client.example.com/callback")).thenReturn(oidcClient());

        OIDCRequest request = logic.createLoginRequest("https://client.example.com/callback", "op", false);

        assertTrue(!"noop".equals(request.id()));
        String state = AuthenticationRequest.parse(URI.create(request.location())).getState().getValue();
        verify(stateCache).put(request.id(), state);
    }

    @Test
    void loginRejectsMissingState() {
        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.login("requestId", "https://client.example.com/callback", "code", "op", null));

        assertEquals(ClientExceptionType.InvalidRequest, sce.getType());
        verify(stateCache, never()).remove(any());
        verify(opDAO, never()).findByName(any());
    }

    @Test
    void loginRejectsMismatchedState() {
        when(stateCache.get("requestId")).thenReturn("expected");

        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.login(
                        "requestId", "https://client.example.com/callback", "code", "op", "attackerState"));

        assertEquals(ClientExceptionType.InvalidRequest, sce.getType());
        verify(stateCache, never()).remove(any());
        verify(opDAO, never()).findByName(any());
    }

    @Test
    void loginRejectsUnknownState() {
        when(stateCache.get("requestId")).thenReturn(null);

        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.login("requestId", "https://client.example.com/callback", "code", "op", "state"));

        assertEquals(ClientExceptionType.InvalidRequest, sce.getType());
        verify(stateCache, never()).remove(any());
        verify(opDAO, never()).findByName(any());
    }

    @Test
    void loginAcceptsMatchingStateAndConsumesIt() {
        when(stateCache.get("requestId")).thenReturn("expected");
        doReturn(Optional.empty()).when(opDAO).findByName("op");

        assertThrows(NotFoundException.class, () -> logic.login(
                "requestId", "https://client.example.com/callback", "code", "op", "expected"));

        verify(stateCache).remove("requestId");
    }

    @Test
    void loginConsumesStateOnlyOnce() {
        when(stateCache.get("requestId")).thenReturn("expected", (String) null);

        logic.validateState("requestId", "expected");

        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.validateState("requestId", "expected"));
        assertEquals(ClientExceptionType.InvalidRequest, sce.getType());
    }
}
