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
package org.apache.syncope.fit.core;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.apache.commons.lang3.StringUtils;
import org.apache.syncope.common.lib.OIDCStandardScope;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.policy.AccessPolicyTO;
import org.apache.syncope.common.lib.policy.AuthPolicyTO;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.to.CASSPClientAppTO;
import org.apache.syncope.common.lib.to.OIDCOpEntityTO;
import org.apache.syncope.common.lib.to.OIDCRPClientAppTO;
import org.apache.syncope.common.lib.to.RoleTO;
import org.apache.syncope.common.lib.to.SAML2SPClientAppTO;
import org.apache.syncope.common.lib.to.UserTO;
import org.apache.syncope.common.lib.types.AMEntitlement;
import org.apache.syncope.common.lib.types.ClientAppType;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.lib.types.PolicyType;
import org.apache.syncope.common.rest.api.service.ClientAppService;
import org.apache.syncope.fit.AbstractITCase;
import org.junit.jupiter.api.Test;

public class ClientAppITCase extends AbstractITCase {

    private static OIDCOpEntityTO getOIDCOpEntityTO() {
        OIDCOpEntityTO oidcOpEntityTO = null;
        try {
            oidcOpEntityTO = OIDC_OP_ENTITY_SERVICE.get();
        } catch (SyncopeClientException e) {
            if (e.getType() == ClientExceptionType.NotFound) {
                try (Response response = OIDC_OP_ENTITY_SERVICE.generate("syncope", "RSA", 2048)) {
                    oidcOpEntityTO = response.readEntity(OIDCOpEntityTO.class);
                } catch (Exception ge) {
                    fail("While generating new OIDC JWKS", ge);
                }
            } else {
                throw e;
            }
        }
        assertNotNull(oidcOpEntityTO);
        return oidcOpEntityTO;
    }

    @Test
    public void createSAML2SP() {
        createClientApp(ClientAppType.SAML2SP, buildSAML2SP());
    }

    @Test
    public void readSAML2SP() {
        SAML2SPClientAppTO samlSpTO = buildSAML2SP();
        samlSpTO = createClientApp(ClientAppType.SAML2SP, samlSpTO);

        SAML2SPClientAppTO found = CLIENT_APP_SERVICE.read(ClientAppType.SAML2SP, samlSpTO.getKey());
        assertNotNull(found);
        assertFalse(StringUtils.isBlank(found.getEntityId()));
        assertFalse(StringUtils.isBlank(found.getMetadataLocation()));
        assertTrue(found.isEncryptAssertions());
        assertTrue(found.isEncryptionOptional());
        assertNotNull(found.getRequiredNameIdFormat());
        assertNotNull(found.getAccessPolicy());
        assertNotNull(found.getAuthPolicy());
    }

    @Test
    public void updateSAML2SP() {
        SAML2SPClientAppTO samlSpTO = buildSAML2SP();
        samlSpTO = createClientApp(ClientAppType.SAML2SP, samlSpTO);

        AccessPolicyTO accessPolicyTO = new AccessPolicyTO();
        accessPolicyTO.setKey("NewAccessPolicyTest_" + getUUIDString());
        accessPolicyTO.setName("New Access policy");
        accessPolicyTO = createPolicy(PolicyType.ACCESS, accessPolicyTO);
        assertNotNull(accessPolicyTO);

        samlSpTO.setEntityId("newEntityId");
        samlSpTO.setAccessPolicy(accessPolicyTO.getKey());

        CLIENT_APP_SERVICE.update(ClientAppType.SAML2SP, samlSpTO);
        SAML2SPClientAppTO updated = CLIENT_APP_SERVICE.read(ClientAppType.SAML2SP, samlSpTO.getKey());

        assertNotNull(updated);
        assertEquals("newEntityId", updated.getEntityId());
        assertNotNull(updated.getAccessPolicy());
    }

    @Test
    public void deleteSAML2SP() {
        SAML2SPClientAppTO samlSpTO = buildSAML2SP();
        samlSpTO = createClientApp(ClientAppType.SAML2SP, samlSpTO);

        CLIENT_APP_SERVICE.delete(ClientAppType.SAML2SP, samlSpTO.getKey());

        try {
            CLIENT_APP_SERVICE.read(ClientAppType.SAML2SP, samlSpTO.getKey());
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertNotNull(e);
        }
    }

    @Test
    public void createOIDCRP() {
        createClientApp(ClientAppType.OIDCRP, buildOIDCRP());
    }

    @Test
    public void createCASSP() {
        createClientApp(ClientAppType.CASSP, buildCASSP());
    }

    @Test
    public void readOIDCRP() {
        OIDCRPClientAppTO oidcrpTO = buildOIDCRP();
        oidcrpTO = createClientApp(ClientAppType.OIDCRP, oidcrpTO);

        OIDCRPClientAppTO found = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, oidcrpTO.getKey());
        assertNotNull(found);
        assertFalse(StringUtils.isBlank(found.getClientId()));
        assertFalse(StringUtils.isBlank(found.getClientSecret()));
        assertNotNull(found.getSubjectType());
        assertFalse(found.getSupportedGrantTypes().isEmpty());
        assertFalse(found.getSupportedResponseTypes().isEmpty());
        assertNotNull(found.getAccessPolicy());
        assertNotNull(found.getAuthPolicy());
        assertNotNull(found.getAccessTokenMaxTimeToLive());
        assertEquals(Boolean.TRUE, found.getRenewRefreshToken());
        assertEquals("PT5M", found.getIdTokenTimeToKill());
        assertEquals("PT30S", found.getAuthorizationCodeTimeToLive());
        assertEquals(List.of("https://api.apache.org"), found.getAudience());
        assertEquals(List.of("https://api\\.example\\.org/.*"), found.getTokenExchangeAllowedResources());
        assertEquals(List.of("service-[0-9]+"), found.getTokenExchangeAllowedAudience());
        assertEquals(List.of("urn:ietf:params:oauth:token-type:access_token"),
                found.getTokenExchangeAllowedActorTokenTypes());
        assertEquals(Map.of("service", List.of("api-.*", " backend ")),
                found.getTokenExchangeRequiredActorTokenAttributes());
        assertEquals(List.of("urn:ietf:params:oauth:token-type:access_token"),
                found.getTokenExchangeAllowedTokenTypes());
    }

    @Test
    public void readCASSP() {
        CASSPClientAppTO casspTO = buildCASSP();
        casspTO = createClientApp(ClientAppType.CASSP, casspTO);
        CASSPClientAppTO found = CLIENT_APP_SERVICE.read(ClientAppType.CASSP, casspTO.getKey());
        assertNotNull(found);
        assertNotNull(found.getServiceId());
        assertNotNull(found.getAccessPolicy());
        assertNotNull(found.getAuthPolicy());
    }

    @Test
    public void updateOIDCRP() {
        OIDCRPClientAppTO oidcrpTO = buildOIDCRP();
        oidcrpTO = createClientApp(ClientAppType.OIDCRP, oidcrpTO);

        // attempt to set a scope not defined by OIDC OP -> fail
        oidcrpTO.getScopes().add(OIDCStandardScope.openid.name());
        oidcrpTO.getScopes().add(OIDCStandardScope.profile.name());
        oidcrpTO.getScopes().add("missing");

        OIDCOpEntityTO oidcOpEntityTO = getOIDCOpEntityTO();
        oidcOpEntityTO.getCustomScopes().clear();
        OIDC_OP_ENTITY_SERVICE.set(oidcOpEntityTO);

        try {
            CLIENT_APP_SERVICE.update(ClientAppType.OIDCRP, oidcrpTO);
            fail();
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.InvalidValues, e.getType());
            assertTrue(e.getElements().iterator().next().startsWith("Undefined OIDC scope(s)"));
        }

        // adjust OIDC OP to support the new scope
        oidcOpEntityTO.getCustomScopes().put("missing", Set.of());
        OIDC_OP_ENTITY_SERVICE.set(oidcOpEntityTO);

        AccessPolicyTO accessPolicyTO = new AccessPolicyTO();
        accessPolicyTO.setKey("NewAccessPolicyTest_" + getUUIDString());
        accessPolicyTO.setName("New Access policy");
        accessPolicyTO = createPolicy(PolicyType.ACCESS, accessPolicyTO);
        assertNotNull(accessPolicyTO);

        oidcrpTO.setClientId("newClientId");
        oidcrpTO.setAccessPolicy(accessPolicyTO.getKey());
        oidcrpTO.setDeviceTokenTimeToKill("PT6M");
        oidcrpTO.setRenewRefreshToken(false);
        oidcrpTO.setIdTokenTimeToKill("PT10M");
        oidcrpTO.setAuthorizationCodeTimeToLive("PT1M");
        oidcrpTO.getAudience().clear();
        oidcrpTO.getAudience().add("https://new-api.apache.org");
        oidcrpTO.getTokenExchangeAllowedResources().clear();
        oidcrpTO.getTokenExchangeAllowedResources().add("updated-0");
        oidcrpTO.getTokenExchangeAllowedAudience().clear();
        oidcrpTO.getTokenExchangeAllowedAudience().add("updated-1");
        oidcrpTO.getTokenExchangeAllowedTokenTypes().clear();
        oidcrpTO.getTokenExchangeAllowedTokenTypes().add("updated-2");
        oidcrpTO.getTokenExchangeAllowedActorTokenTypes().clear();
        oidcrpTO.getTokenExchangeAllowedActorTokenTypes().add("updated-actor");
        oidcrpTO.getTokenExchangeRequiredActorTokenAttributes().clear();
        oidcrpTO.getTokenExchangeRequiredActorTokenAttributes().put("other", List.of("new-.*"));

        CLIENT_APP_SERVICE.update(ClientAppType.OIDCRP, oidcrpTO);
        OIDCRPClientAppTO updated = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, oidcrpTO.getKey());

        assertNotNull(updated);
        assertEquals("newClientId", updated.getClientId());
        assertNotNull(updated.getAccessPolicy());
        assertEquals("PT6M", updated.getDeviceTokenTimeToKill());
        assertEquals(Boolean.FALSE, updated.getRenewRefreshToken());
        assertEquals("PT10M", updated.getIdTokenTimeToKill());
        assertEquals("PT1M", updated.getAuthorizationCodeTimeToLive());
        assertEquals(List.of("https://new-api.apache.org"), updated.getAudience());
        assertEquals(List.of("updated-0"), updated.getTokenExchangeAllowedResources());
        assertEquals(List.of("updated-1"), updated.getTokenExchangeAllowedAudience());
        assertEquals(List.of("updated-2"), updated.getTokenExchangeAllowedTokenTypes());
        assertEquals(List.of("updated-actor"), updated.getTokenExchangeAllowedActorTokenTypes());
        assertEquals(Map.of("other", List.of("new-.*")), updated.getTokenExchangeRequiredActorTokenAttributes());

        updated.getTokenExchangeAllowedActorTokenTypes().clear();
        updated.getTokenExchangeRequiredActorTokenAttributes().clear();
        CLIENT_APP_SERVICE.update(ClientAppType.OIDCRP, updated);
        updated = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, updated.getKey());
        assertTrue(updated.getTokenExchangeAllowedActorTokenTypes().isEmpty());
        assertTrue(updated.getTokenExchangeRequiredActorTokenAttributes().isEmpty());
    }

    @Test
    public void updateRealmDelegatedAdministration() {
        RoleTO role = new RoleTO();
        role.setKey("clientAppAdmin_" + getUUIDString());
        role.getEntitlements().add(AMEntitlement.CLIENTAPP_UPDATE);
        role.getRealms().add("/even");
        role = createRole(role);

        UserCR userCR = UserITCase.getUniqueSample("clientAppAdmin@syncope.apache.org");
        userCR.setRealm("/even");
        userCR.getRoles().add(role.getKey());
        UserTO user = createUser(userCR).getEntity();

        OIDCRPClientAppTO victim = buildOIDCRP();
        victim.setRealm("/odd");
        victim = createClientApp(ClientAppType.OIDCRP, victim);

        OIDCRPClientAppTO managed = buildOIDCRP();
        managed.setRealm("/even");
        managed = createClientApp(ClientAppType.OIDCRP, managed);

        try {
            ClientAppService userService = CLIENT_FACTORY.create(user.getUsername(), DEFAULT_PASSWORD).
                    getService(ClientAppService.class);

            OIDCRPClientAppTO update = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, victim.getKey());
            update.setRealm("/even");
            update.setClientSecret("attacker-secret");
            update.getRedirectUris().clear();
            update.getRedirectUris().add("https://acme.invalid/callback");
            update.setDescription("changed by Alice");

            SyncopeClientException e = assertThrows(SyncopeClientException.class,
                    () -> userService.update(ClientAppType.OIDCRP, update));
            assertEquals(ClientExceptionType.DelegatedAdministration, e.getType());

            OIDCRPClientAppTO unchanged = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, victim.getKey());
            assertEquals("/odd", unchanged.getRealm());
            assertEquals(victim.getClientSecret(), unchanged.getClientSecret());
            assertEquals(victim.getRedirectUris(), unchanged.getRedirectUris());
            assertEquals(victim.getDescription(), unchanged.getDescription());

            OIDCRPClientAppTO invalidRealmUpdate = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, victim.getKey());
            invalidRealmUpdate.setRealm("/doesnotexist");
            e = assertThrows(SyncopeClientException.class,
                    () -> userService.update(ClientAppType.OIDCRP, invalidRealmUpdate));
            assertEquals(ClientExceptionType.DelegatedAdministration, e.getType());

            OIDCRPClientAppTO allowed = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, managed.getKey());
            allowed.setDescription("updated by Alice");
            assertDoesNotThrow(() -> userService.update(ClientAppType.OIDCRP, allowed));
            assertEquals("updated by Alice",
                    CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, managed.getKey()).getDescription());
        } finally {
            CLIENT_APP_SERVICE.delete(ClientAppType.OIDCRP, victim.getKey());
            CLIENT_APP_SERVICE.delete(ClientAppType.OIDCRP, managed.getKey());
            USER_SERVICE.delete(user.getKey());
            ROLE_SERVICE.delete(role.getKey());
        }
    }

    @Test
    public void invalidActorTokenAttributes() {
        OIDCRPClientAppTO original = createClientApp(ClientAppType.OIDCRP, buildOIDCRP());
        List<Map<String, List<String>>> invalid = List.of(
                Map.of(" ", List.of(".*")), Map.of("service", List.of()),
                Map.of("service", List.of(" ")), Map.of("service", List.of("[")));
        for (Map<String, List<String>> attributes : invalid) {
            OIDCRPClientAppTO update = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, original.getKey());
            update.getTokenExchangeRequiredActorTokenAttributes().clear();
            update.getTokenExchangeRequiredActorTokenAttributes().putAll(attributes);
            SyncopeClientException error = assertThrows(SyncopeClientException.class,
                    () -> CLIENT_APP_SERVICE.update(ClientAppType.OIDCRP, update));
            assertEquals(ClientExceptionType.InvalidValues, error.getType());
            OIDCRPClientAppTO unchanged = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, original.getKey());
            assertEquals(original.getTokenExchangeRequiredActorTokenAttributes(),
                    unchanged.getTokenExchangeRequiredActorTokenAttributes());
        }
    }

    @Test
    public void invalidActorTokenType() {
        OIDCRPClientAppTO original = createClientApp(ClientAppType.OIDCRP, buildOIDCRP());
        OIDCRPClientAppTO update = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, original.getKey());
        update.getTokenExchangeAllowedActorTokenTypes().clear();
        update.getTokenExchangeAllowedActorTokenTypes().add(" ");

        SyncopeClientException error = assertThrows(SyncopeClientException.class,
                () -> CLIENT_APP_SERVICE.update(ClientAppType.OIDCRP, update));
        assertEquals(ClientExceptionType.InvalidValues, error.getType());

        OIDCRPClientAppTO unchanged = CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, original.getKey());
        assertEquals(original.getTokenExchangeAllowedActorTokenTypes(),
                unchanged.getTokenExchangeAllowedActorTokenTypes());
    }

    @Test
    public void deleteOIDCRP() {
        OIDCRPClientAppTO oidcrpTO = buildOIDCRP();
        oidcrpTO = createClientApp(ClientAppType.OIDCRP, oidcrpTO);

        CLIENT_APP_SERVICE.delete(ClientAppType.OIDCRP, oidcrpTO.getKey());

        try {
            CLIENT_APP_SERVICE.read(ClientAppType.OIDCRP, oidcrpTO.getKey());
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertNotNull(e);
        }
    }

    @Test
    public void deleteCASSP() {
        CASSPClientAppTO casspTO = buildCASSP();
        casspTO = createClientApp(ClientAppType.CASSP, casspTO);

        CLIENT_APP_SERVICE.delete(ClientAppType.CASSP, casspTO.getKey());

        try {
            CLIENT_APP_SERVICE.read(ClientAppType.CASSP, casspTO.getKey());
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertNotNull(e);
        }
    }

    private CASSPClientAppTO buildCASSP() {
        AuthPolicyTO authPolicyTO = new AuthPolicyTO();
        authPolicyTO.setKey("AuthPolicyTest_" + getUUIDString());
        authPolicyTO.setName("Authentication Policy");
        authPolicyTO = createPolicy(PolicyType.AUTH, authPolicyTO);
        assertNotNull(authPolicyTO);

        AccessPolicyTO accessPolicyTO = new AccessPolicyTO();
        accessPolicyTO.setKey("AccessPolicyTest_" + getUUIDString());
        accessPolicyTO.setName("Access policy");
        accessPolicyTO = createPolicy(PolicyType.ACCESS, accessPolicyTO);
        assertNotNull(accessPolicyTO);

        CASSPClientAppTO casspTO = new CASSPClientAppTO();
        casspTO.setName("ExampleRP_" + getUUIDString());
        casspTO.setClientAppId(UUID.randomUUID().getMostSignificantBits() & Long.MAX_VALUE);
        casspTO.setDescription("Example OIDC RP application");
        casspTO.setServiceId("https://cassp.example.org/" + UUID.randomUUID().getMostSignificantBits());

        casspTO.setAuthPolicy(authPolicyTO.getKey());
        casspTO.setAccessPolicy(accessPolicyTO.getKey());
        return casspTO;
    }
}
