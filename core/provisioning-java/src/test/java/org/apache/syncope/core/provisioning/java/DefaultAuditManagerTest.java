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
package org.apache.syncope.core.provisioning.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.syncope.common.keymaster.client.api.model.JPADomain;
import org.apache.syncope.common.lib.attr.LDAPAttrRepoConf;
import org.apache.syncope.common.lib.auth.LDAPAuthModuleConf;
import org.apache.syncope.common.lib.request.PasswordPatch;
import org.apache.syncope.common.lib.request.StringReplacePatchItem;
import org.apache.syncope.common.lib.to.OIDCRPClientAppTO;
import org.apache.syncope.common.lib.to.UserTO;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.ConnConfPropSchema;
import org.apache.syncope.common.lib.types.ConnConfProperty;
import org.apache.syncope.common.lib.types.Mfa;
import org.apache.syncope.common.lib.types.MfaCheck;
import org.apache.syncope.common.lib.types.ResourceOperation;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthAccount;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthToken;
import org.apache.syncope.common.lib.wa.MfaTrustedDevice;
import org.apache.syncope.common.lib.wa.WAConsentDecision;
import org.apache.syncope.common.lib.wa.WebAuthnAccount;
import org.apache.syncope.common.lib.wa.WebAuthnDeviceCredential;
import org.apache.syncope.common.rest.api.beans.ComplianceQuery;
import org.apache.syncope.core.persistence.api.entity.ExternalResource;
import org.apache.syncope.core.persistence.api.entity.task.PropagationData;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.data.AccessTokenDataBinder;
import org.apache.syncope.core.provisioning.api.propagation.PropagationTaskInfo;
import org.apache.syncope.core.provisioning.api.serialization.POJOHelper;
import org.apache.syncope.core.spring.security.ConnIdEncryptorLoader;
import org.apache.syncope.core.spring.security.DefaultCredentialChecker;
import org.apache.syncope.core.spring.security.SecurityProperties;
import org.identityconnectors.framework.common.objects.AttributeBuilder;
import org.identityconnectors.framework.common.objects.AttributeDeltaBuilder;
import org.identityconnectors.framework.common.objects.ObjectClass;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class DefaultAuditManagerTest {

    @BeforeAll
    static void init() {
        SecurityProperties securityProperties = new SecurityProperties();
        securityProperties.setConnIdEncKey("1abcdefghilmnopqrstuvz2!3abcdefg");

        new ConnIdEncryptorLoader(securityProperties, mock(DefaultCredentialChecker.class)).load();
    }

    @Test
    void masksJwtFromAccessTokenInfo() {
        String masked = DefaultAuditManager.maskAndSerialize(
                new AccessTokenDataBinder.AccessTokenInfo("eyJhbGciOiJIUzUxMiJ9.secret", null));

        assertFalse(masked.contains("eyJhbGciOiJIUzUxMiJ9.secret"));
        assertTrue(masked.contains(AuditManager.MASKED_VALUE));
    }

    @Test
    void masksComplianceQuerySecretsAndKeepsOtherValues() {
        ComplianceQuery query = new ComplianceQuery.Builder().
                username("bellini").
                password("Reset-N3w-Secret-42!").
                token("kHVMiOUC").
                realm("/").
                build();

        String masked = DefaultAuditManager.maskAndSerialize(query);

        assertFalse(masked.contains("Reset-N3w-Secret-42!"));
        assertFalse(masked.contains("kHVMiOUC"));
        assertTrue(masked.contains("bellini"));
        assertTrue(masked.contains("\"/\""));
    }

    @Test
    void masksPasswordPatchValueButKeepsMetadata() {
        PasswordPatch patch = new PasswordPatch.Builder().
                value("Forced-Chg-Secret-77!").
                onSyncope(true).
                resource("res").
                build();

        String masked = DefaultAuditManager.maskAndSerialize(patch);

        assertFalse(masked.contains("Forced-Chg-Secret-77!"));
        assertTrue(masked.contains("\"onSyncope\":true"));
        assertTrue(masked.contains("res"));
    }

    @Test
    void masksStringReplacePatchValueButKeepsMetadata() {
        String masked = DefaultAuditManager.maskAndSerialize(
                new StringReplacePatchItem.Builder().value("Rossi-poc-answer").build());

        assertFalse(masked.contains("Rossi-poc-answer"));
        assertTrue(masked.contains("\"operation\":"));
    }

    @Test
    void masksConfidentialConnectorValues() {
        ConnConfPropSchema schema = new ConnConfPropSchema();
        schema.setName("password");
        schema.setConfidential(true);

        ConnConfProperty property = new ConnConfProperty();
        property.setSchema(schema);
        property.getValues().add("Conn-Secret-31!");

        String masked = DefaultAuditManager.maskAndSerialize(property);

        assertFalse(masked.contains("Conn-Secret-31!"));
        assertTrue(masked.contains("\"confidential\":true"));
        assertTrue(masked.contains(AuditManager.MASKED_VALUE));
    }

    @Test
    void masksPropagationPasswordAttribute() {
        ExternalResource resource = mock(ExternalResource.class);
        when(resource.getKey()).thenReturn("ldap");

        PropagationTaskInfo taskInfo = new PropagationTaskInfo(
                resource,
                ResourceOperation.UPDATE,
                ObjectClass.ACCOUNT,
                AnyTypeKind.USER,
                AnyTypeKind.USER.name(),
                "entity-key",
                "conn-object-key",
                new PropagationData(Set.of(AttributeBuilder.buildPassword("Prop-Secret-81!".toCharArray()))));

        String masked = DefaultAuditManager.maskAndSerialize(taskInfo);

        assertFalse(masked.contains("encryptedBytes"));
        assertFalse(masked.contains("base64SHA1Hash"));
        assertTrue(masked.contains("\"name\":\"__PASSWORD__\""));
        assertTrue(masked.contains(AuditManager.MASKED_VALUE));

        String maskedDelta = DefaultAuditManager.maskAndSerialize(
                AttributeDeltaBuilder.build("__PASSWORD__", List.of("Delta-Secret-82!")));

        assertFalse(maskedDelta.contains("Delta-Secret-82!"));
        assertTrue(maskedDelta.contains("\"name\":\"__PASSWORD__\""));
        assertTrue(maskedDelta.contains(AuditManager.MASKED_VALUE));
    }

    @Test
    void masksDomainAdminPasswordAndMfaSecret() {
        JPADomain domain = new JPADomain.Builder("Master").adminPassword("Master-Secret-42!").build();
        domain.setAdminMfaSecret("Master-Mfa-Secret-42!");

        String masked = DefaultAuditManager.maskAndSerialize(domain);

        assertFalse(masked.contains("Master-Secret-42!"));
        assertFalse(masked.contains("Master-Mfa-Secret-42!"));
        assertTrue(masked.contains("\"key\":\"Master\""));
        assertTrue(masked.contains(AuditManager.MASKED_VALUE));
    }

    @Test
    void masksMfaSecretAndRecoveryCodesButKeepsDataUri() {
        String masked = DefaultAuditManager.maskAndSerialize(
                new Mfa("Mfa-Secret-51!", "data:image/png;base64,AAA", List.of("Recovery-Code-61")));

        assertFalse(masked.contains("Mfa-Secret-51!"));
        assertFalse(masked.contains("Recovery-Code-61"));
        assertTrue(masked.contains("\"dataUri\":\"data:image/png;base64,AAA\""));
    }

    @Test
    void masksMfaCheckSecretAndOtp() {
        String masked = DefaultAuditManager.maskAndSerialize(new MfaCheck("Mfa-Secret-71!", "123456"));

        assertFalse(masked.contains("Mfa-Secret-71!"));
        assertFalse(masked.contains("123456"));
        assertTrue(masked.contains(AuditManager.MASKED_VALUE));
    }

    @Test
    void masksCredentialsByName() {
        String masked = DefaultAuditManager.maskAndSerialize(Map.of(
                "principal", "bellini",
                "credentials", "Victim-Pass-4242!:819932",
                "other", "kept"));

        assertTrue(masked.contains("\"principal\":\"bellini\""));
        assertTrue(masked.contains("\"credentials\":\"" + AuditManager.MASKED_VALUE + "\""));
        assertTrue(masked.contains("\"other\":\"kept\""));
    }

    @Test
    void masksAmSecretsByName() {
        OIDCRPClientAppTO oidc = new OIDCRPClientAppTO();
        oidc.setClientSecret("Oidc-Secret-91!");

        LDAPAuthModuleConf authModule = new LDAPAuthModuleConf();
        authModule.setBindCredential("Auth-Secret-92!");

        LDAPAttrRepoConf attrRepo = new LDAPAttrRepoConf();
        attrRepo.setBindCredential("AttrRepo-Secret-93!");

        for (Object object : List.of(oidc, authModule, attrRepo)) {
            String masked = DefaultAuditManager.maskAndSerialize(object);

            assertFalse(masked.contains("Oidc-Secret-91!"));
            assertFalse(masked.contains("Auth-Secret-92!"));
            assertFalse(masked.contains("AttrRepo-Secret-93!"));
            assertTrue(masked.contains(AuditManager.MASKED_VALUE));
        }
    }

    @Test
    void masksWaSecretsByName() {
        GoogleMfaAuthAccount account = new GoogleMfaAuthAccount.Builder().
                id(7L).
                name("googleAccount").
                username("bellini").
                secretKey("G-Secret-01!").
                validationCode(654321).
                scratchCodes(List.of(1, 2, 3)).
                registrationDate(ZonedDateTime.now()).
                build();
        String masked = DefaultAuditManager.maskAndSerialize(account);
        assertFalse(masked.contains("G-Secret-01!"));
        assertFalse(masked.contains("654321"));
        assertFalse(masked.contains("\"scratchCodes\":[1"));
        assertTrue(masked.contains("googleAccount"));

        GoogleMfaAuthToken token = new GoogleMfaAuthToken.Builder().
                token(987654).
                issueDate(LocalDateTime.of(2026, 1, 1, 12, 0)).
                build();
        masked = DefaultAuditManager.maskAndSerialize(token);
        assertFalse(masked.contains("987654"));

        MfaTrustedDevice device = new MfaTrustedDevice();
        device.setId(11L);
        device.setName("trustedDevice");
        device.setRecordKey("Record-Key-02!");
        masked = DefaultAuditManager.maskAndSerialize(device);
        assertFalse(masked.contains("Record-Key-02!"));
        assertTrue(masked.contains("trustedDevice"));

        WebAuthnDeviceCredential credential = new WebAuthnDeviceCredential.Builder().
                identifier("fFGyV3K5x1").
                json("{\"credentialId\":\"fFGyV3K5x1\"}").
                build();
        WebAuthnAccount webAuthnAccount = new WebAuthnAccount.Builder().
                credentials(List.of(credential)).
                build();
        masked = DefaultAuditManager.maskAndSerialize(webAuthnAccount);
        assertFalse(masked.contains("\"credentialId\""));
        assertTrue(masked.contains(AuditManager.MASKED_VALUE));

        WAConsentDecision decision = new WAConsentDecision.Builder(
                21L, "bellini", "https://service.example", LocalDateTime.of(2026, 1, 1, 12, 0)).
                attributes("{\"email\":\"bellini@syncope.org\"}").
                build();
        masked = DefaultAuditManager.maskAndSerialize(decision);
        assertFalse(masked.contains("bellini@syncope.org"));
        assertTrue(masked.contains("https://service.example"));
    }

    @Test
    void masksTypedAndSerializedValuesInOneStep() {
        UserTO user = new UserTO();
        user.setPassword("Typed-Secret-99!");

        String masked = DefaultAuditManager.maskAndSerialize(user);

        assertFalse(masked.contains("Typed-Secret-99!"));
        assertTrue(masked.contains(AuditManager.MASKED_VALUE));
    }

    @Test
    void masksSerializedJson() {
        String masked = DefaultAuditManager.maskSerialized(
                "{\"username\":\"bellini\",\"password\":\"Victim-Pass-4242!\"}");

        assertTrue(masked.contains("\"username\":\"bellini\""));
        assertTrue(masked.contains("\"password\":\"" + AuditManager.MASKED_VALUE + "\""));
    }

    @Test
    void keepsPlainStringInputs() {
        String serialized = POJOHelper.serialize("Rossi-poc-answer");

        assertEquals(serialized, DefaultAuditManager.maskAndSerialize("Rossi-poc-answer"));
    }

    @Test
    void handlesNull() {
        assertNull(DefaultAuditManager.maskSerialized(null));
        assertEquals("null", DefaultAuditManager.maskAndSerialize(null));
    }
}
