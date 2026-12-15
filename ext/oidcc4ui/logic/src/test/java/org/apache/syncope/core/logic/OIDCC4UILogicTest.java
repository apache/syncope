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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.oauth2.sdk.id.Issuer;
import com.nimbusds.openid.connect.sdk.AuthenticationRequest;
import com.nimbusds.openid.connect.sdk.SubjectType;
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata;
import java.lang.reflect.Method;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.cache.Cache;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.oidc.OIDCLoginResponse;
import org.apache.syncope.common.lib.oidc.OIDCRequest;
import org.apache.syncope.common.lib.to.Item;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.core.logic.oidc.OIDCClientCache;
import org.apache.syncope.core.logic.oidc.OIDCUserManager;
import org.apache.syncope.core.persistence.api.dao.AccessTokenDAO;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.dao.OIDCC4UIProviderDAO;
import org.apache.syncope.core.persistence.api.entity.OIDCC4UIProvider;
import org.apache.syncope.core.provisioning.api.data.AccessTokenDataBinder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pac4j.core.context.CallContext;
import org.pac4j.core.context.session.SessionStore;
import org.pac4j.core.credentials.Credentials;
import org.pac4j.core.credentials.SessionKeyCredentials;
import org.pac4j.core.credentials.authenticator.Authenticator;
import org.pac4j.core.exception.http.FoundAction;
import org.pac4j.core.http.callback.NoParameterCallbackUrlResolver;
import org.pac4j.oidc.client.OidcClient;
import org.pac4j.oidc.config.OidcConfiguration;
import org.pac4j.oidc.credentials.OidcCredentials;
import org.pac4j.oidc.metadata.StaticOidcOpMetadataResolver;

class OIDCC4UILogicTest {

    private static final String KEY = "0123456789abcdef0123456789abcdef";

    private static Method logoutMethod() {
        try {
            return OIDCC4UILogic.class.getMethod("createLogoutRequest", String.class, String.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final Method METHOD = logoutMethod();

    private OIDCClientCache loginCache;

    private OIDCClientCache logoutCache;

    private AccessTokenDataBinder accessTokenDataBinder;

    private OIDCC4UIProviderDAO opDAO;

    private AccessTokenDAO accessTokenDAO;

    private OIDCUserManager userManager;

    private Cache<String, String> stateCache;

    private OIDCC4UILogic logic;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        loginCache = mock(OIDCClientCache.class);
        logoutCache = mock(OIDCClientCache.class);
        accessTokenDataBinder = mock(AccessTokenDataBinder.class);
        opDAO = mock(OIDCC4UIProviderDAO.class);
        accessTokenDAO = mock(AccessTokenDAO.class);
        userManager = mock(OIDCUserManager.class);
        stateCache = mock(Cache.class);
        when(stateCache.get("requestId")).thenReturn("state");

        logic = new OIDCC4UILogic(
                loginCache,
                logoutCache,
                accessTokenDataBinder,
                opDAO,
                accessTokenDAO,
                userManager,
                mock(SessionStore.class),
                stateCache);
    }

    private static OIDCC4UIProvider provider() {
        OIDCC4UIProvider op = mock(OIDCC4UIProvider.class);
        when(op.getName()).thenReturn("op");
        when(op.getIssuer()).thenReturn("https://op.example.com");
        when(op.getEndSessionEndpoint()).thenReturn("https://op.example.com/logout");
        when(op.getItems()).thenReturn(List.of());
        when(op.getConnObjectKeyItem()).thenReturn(Optional.of(new Item()));
        return op;
    }

    private static String signedJwt(final JWTClaimsSet claims) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(KEY));
        return jwt.serialize();
    }

    private static OidcClient oidcClient() {
        OidcClient client = mock(OidcClient.class);
        when(client.getCallbackUrl()).thenReturn("https://client.example.com/callback");
        return client;
    }

    private static OidcClient configuredOidcClient() {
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

        OidcClient client = new OidcClient(cfg);
        client.setName("op");
        client.setCallbackUrlResolver(new NoParameterCallbackUrlResolver());
        client.setCallbackUrl("https://client.example.com/callback");
        client.init();
        return client;
    }

    @Test
    void createLoginRequestMissingProvider() {
        doReturn(Optional.empty()).when(opDAO).findByName("op");

        assertThrows(NotFoundException.class, () -> logic.createLoginRequest("https://client/callback", "op", false));
    }

    @Test
    void createLoginRequestUsesClientForCallbackUrl() {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = configuredOidcClient();
        when(loginCache.get(op, "https://client.example.com/callback")).thenReturn(client);

        OIDCRequest request = logic.createLoginRequest("https://client.example.com/callback", "op", false);

        assertTrue(!"noop".equals(request.id()));
        assertTrue(request.location().startsWith("https://issuer.example/authorize?"));
        verify(loginCache).get(op, "https://client.example.com/callback");
    }

    @Test
    void createLoginRequestFailsWithoutRedirectionAction() {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = oidcClient();
        when(loginCache.get(op, "https://client.example.com/callback")).thenReturn(client);
        when(client.getRedirectionAction(any(CallContext.class))).thenReturn(Optional.empty());

        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.createLoginRequest("https://client.example.com/callback", "op", false));
        assertEquals(ClientExceptionType.Unknown, sce.getType());
    }

    @Test
    void loginReturnsTokensAndAttributes() throws Exception {
        OIDCC4UIProvider op = provider();
        Item email = new Item();
        email.setExtAttrName("email");
        when(op.getItems()).thenReturn(List.of(email));
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = oidcClient();
        when(loginCache.get(op, "https://client/callback")).thenReturn(client);

        JWTClaimsSet claims = new JWTClaimsSet.Builder().
                subject("sub").
                claim("email", "john@example.com").
                build();
        String idToken = new PlainJWT(claims).serialize();

        Authenticator authenticator = mock(Authenticator.class);
        when(client.getAuthenticator()).thenReturn(authenticator);
        doAnswer(invocation -> {
            OidcCredentials credentials = invocation.getArgument(1);
            credentials.setIdToken(idToken);
            return null;
        }).when(authenticator).validate(any(CallContext.class), any(Credentials.class));

        when(userManager.findMatchingUser(eq("sub"), any(Item.class))).thenReturn(List.of("john"));
        when(op.isUpdateMatching()).thenReturn(false);

        OffsetDateTime expiration = OffsetDateTime.now().plusMinutes(5);
        when(accessTokenDataBinder.create(
                eq(Optional.empty()), eq("john"), anyMap(), eq(true))).
                thenReturn(new AccessTokenDataBinder.AccessTokenInfo("jwt", expiration));

        OIDCLoginResponse response = logic.login("requestId", "https://client/callback", "op", "code", "state");

        assertEquals("john", response.getUsername());
        assertEquals("jwt", response.getAccessToken());
        assertEquals(expiration, response.getAccessTokenExpiryTime());
        assertTrue(response.isLogoutSupported());
        assertFalse(response.isSelfReg());
        assertEquals("john@example.com", response.getAttr("email").orElseThrow().getValues().getFirst());
        assertTrue(response.getAttrs().stream().noneMatch(attr -> "sub".equals(attr.getSchema())));
    }

    @Test
    void loginSelfRegistersUnmatchingUser() throws Exception {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");
        when(op.isSelfRegUnmatching()).thenReturn(true);

        OidcClient client = oidcClient();
        when(loginCache.get(op, "https://client/callback")).thenReturn(client);

        JWTClaimsSet claims = new JWTClaimsSet.Builder().subject("sub").build();
        String idToken = new PlainJWT(claims).serialize();

        Authenticator authenticator = mock(Authenticator.class);
        when(client.getAuthenticator()).thenReturn(authenticator);
        doAnswer(invocation -> {
            OidcCredentials credentials = invocation.getArgument(1);
            credentials.setIdToken(idToken);
            return null;
        }).when(authenticator).validate(any(CallContext.class), any(Credentials.class));

        when(userManager.findMatchingUser(eq("sub"), any(Item.class))).thenReturn(List.of());

        OIDCLoginResponse response = logic.login("requestId", "https://client/callback", "op", "code", "state");

        assertTrue(response.isSelfReg());
        assertEquals("sub", response.getUsername());
        assertEquals(null, response.getAccessToken());
        verify(accessTokenDataBinder, never()).create(any(), anyString(), anyMap(), eq(true));
    }

    @Test
    void loginFailsWhenValidationFails() {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = oidcClient();
        when(loginCache.get(op, "https://client/callback")).thenReturn(client);

        Authenticator authenticator = mock(Authenticator.class);
        when(client.getAuthenticator()).thenReturn(authenticator);
        doAnswer(invocation -> {
            throw new IllegalStateException("broken");
        }).when(authenticator).validate(any(CallContext.class), any(Credentials.class));

        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.login("requestId", "https://client/callback", "op", "code", "state"));
        assertEquals(ClientExceptionType.Unknown, sce.getType());
        assertTrue(sce.getElements().contains("broken"));
    }

    @Test
    void loginFailsWithoutClaims() {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = oidcClient();
        when(loginCache.get(op, "https://client/callback")).thenReturn(client);
        when(client.getAuthenticator()).thenReturn(mock(Authenticator.class));

        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.login("requestId", "https://client/callback", "op", "code", "state"));
        assertEquals(ClientExceptionType.Unknown, sce.getType());
        assertTrue(sce.getElements().contains("Unable to extract OIDC claims"));
    }

    @Test
    void loginFailsWhenSeveralUsersMatch() throws Exception {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = oidcClient();
        when(loginCache.get(op, "https://client/callback")).thenReturn(client);

        JWTClaimsSet claims = new JWTClaimsSet.Builder().subject("sub").build();
        Authenticator authenticator = mock(Authenticator.class);
        when(client.getAuthenticator()).thenReturn(authenticator);
        doAnswer(invocation -> {
            OidcCredentials credentials = invocation.getArgument(1);
            credentials.setIdToken(new PlainJWT(claims).serialize());
            return null;
        }).when(authenticator).validate(any(CallContext.class), any(Credentials.class));

        when(userManager.findMatchingUser(eq("sub"), any(Item.class))).thenReturn(List.of("john", "jane"));

        assertThrows(IllegalArgumentException.class,
                () -> logic.login("requestId", "https://client/callback", "op", "code", "state"));
    }

    @Test
    void createLogoutRequestParsesAccessToken() throws Exception {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = oidcClient();
        when(logoutCache.get(op, "https://client.example.com/callback")).thenReturn(client);
        when(client.getLogoutAction(any(CallContext.class), any(), eq("https://client.example.com/callback"))).
                thenReturn(Optional.of(new FoundAction("https://op.example.com/logout")));

        String accessToken = signedJwt(new JWTClaimsSet.Builder().
                claim(OIDCC4UILogic.JWT_CLAIM_OP_NAME, "op").
                claim(OIDCC4UILogic.JWT_CLAIM_ID_TOKEN, "idToken").
                build());

        OIDCRequest request = logic.createLogoutRequest(accessToken, "https://client.example.com/callback");

        assertEquals("noop", request.id());
        assertEquals("https://op.example.com/logout", request.location());
    }

    @Test
    void createLogoutRequestRejectsInvalidToken() {
        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.createLogoutRequest("not-a-jwt", "https://client.example.com/callback"));
        assertEquals(ClientExceptionType.ExecutionError, sce.getType());
    }

    @Test
    void createLogoutRequestMissingProvider() throws Exception {
        doReturn(Optional.empty()).when(opDAO).findByName("op");

        String accessToken = signedJwt(new JWTClaimsSet.Builder().
                claim(OIDCC4UILogic.JWT_CLAIM_OP_NAME, "op").
                build());

        assertThrows(NotFoundException.class,
                () -> logic.createLogoutRequest(accessToken, "https://client.example.com/callback"));
    }

    @Test
    void createLogoutRequestFailsWithoutLogoutAction() throws Exception {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = oidcClient();
        when(logoutCache.get(op, "https://client.example.com/callback")).thenReturn(client);
        when(client.getLogoutAction(any(CallContext.class), any(), anyString())).thenReturn(Optional.empty());

        String accessToken = signedJwt(new JWTClaimsSet.Builder().
                claim(OIDCC4UILogic.JWT_CLAIM_OP_NAME, "op").
                build());

        assertThrows(SyncopeClientException.class,
                () -> logic.createLogoutRequest(accessToken, "https://client.example.com/callback"));
    }

    @Test
    void backChannelLogoutDeletesAccessToken() throws Exception {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = oidcClient();
        when(logoutCache.get(op, "https://client.example.com/callback")).thenReturn(client);

        SessionKeyCredentials credentials = new SessionKeyCredentials();
        credentials.setSessionKey("sessionKey");
        when(client.getCredentials(any(CallContext.class))).thenReturn(Optional.of(credentials));

        String logoutToken = signedJwt(new JWTClaimsSet.Builder().audience("op").build());

        logic.backChannelLogout(logoutToken, "https://client.example.com/callback");

        verify(accessTokenDAO).deleteById("sessionKey");
    }

    @Test
    void backChannelLogoutRejectsInvalidToken() {
        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.backChannelLogout("not-a-jwt", "https://client.example.com/callback"));
        assertEquals(ClientExceptionType.ExecutionError, sce.getType());
    }

    @Test
    void backChannelLogoutMissingProvider() throws Exception {
        doReturn(Optional.empty()).when(opDAO).findByName("op");

        String logoutToken = signedJwt(new JWTClaimsSet.Builder().audience("op").build());

        assertThrows(NotFoundException.class,
                () -> logic.backChannelLogout(logoutToken, "https://client.example.com/callback"));
        verify(accessTokenDAO, never()).deleteById(anyString());
    }

    @Test
    void backChannelLogoutFailsWhenTokenCannotBeValidated() throws Exception {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");

        OidcClient client = oidcClient();
        when(logoutCache.get(op, "https://client.example.com/callback")).thenReturn(client);
        when(client.getCredentials(any(CallContext.class))).thenReturn(Optional.empty());

        String logoutToken = signedJwt(new JWTClaimsSet.Builder().audience("op").build());

        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.backChannelLogout(logoutToken, "https://client.example.com/callback"));
        assertEquals(ClientExceptionType.Unknown, sce.getType());
        assertTrue(sce.getElements().contains("Could not validate the logout token"));
    }

    @Test
    void createLoginRequestStoresStateUnderRequestId() throws Exception {
        OIDCC4UIProvider op = provider();
        doReturn(Optional.of(op)).when(opDAO).findByName("op");
        when(loginCache.get(op, "https://client.example.com/callback")).thenReturn(configuredOidcClient());

        OIDCRequest request = logic.createLoginRequest("https://client.example.com/callback", "op", false);

        assertTrue(!"noop".equals(request.id()));
        String state = AuthenticationRequest.parse(URI.create(request.location())).getState().getValue();
        verify(stateCache).put(request.id(), state);
    }

    @Test
    void loginRejectsMissingState() {
        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.login(
                        "requestId", "https://client.example.com/callback", "op", "code", null));

        assertEquals(ClientExceptionType.InvalidRequest, sce.getType());
        verify(stateCache, never()).remove(any());
        verify(opDAO, never()).findByName(any());
    }

    @Test
    void loginRejectsMismatchedState() {
        when(stateCache.get("requestId")).thenReturn("expected");

        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.login(
                        "requestId", "https://client.example.com/callback", "op", "code", "attackerState"));

        assertEquals(ClientExceptionType.InvalidRequest, sce.getType());
        verify(stateCache, never()).remove(any());
        verify(opDAO, never()).findByName(any());
    }

    @Test
    void loginRejectsUnknownState() {
        when(stateCache.get("requestId")).thenReturn(null);

        SyncopeClientException sce = assertThrows(SyncopeClientException.class,
                () -> logic.login("requestId", "https://client.example.com/callback", "op", "code", "state"));

        assertEquals(ClientExceptionType.InvalidRequest, sce.getType());
        verify(stateCache, never()).remove(any());
        verify(opDAO, never()).findByName(any());
    }

    @Test
    void loginAcceptsMatchingStateAndConsumesIt() {
        when(stateCache.get("requestId")).thenReturn("expected");
        doReturn(Optional.empty()).when(opDAO).findByName("op");

        assertThrows(NotFoundException.class, () -> logic.login(
                "requestId", "https://client.example.com/callback", "op", "code", "expected"));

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

    @Test
    void resolveReferenceIsNotSupported() {
        assertThrows(UnresolvedReferenceException.class, () -> logic.resolveBeanReference(METHOD, "arg"));
    }
}
