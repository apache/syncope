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
package org.apache.syncope.core.provisioning.java.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import org.apache.syncope.common.lib.to.AuthProfileTO;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthAccount;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthToken;
import org.apache.syncope.common.lib.wa.ImpersonationAccount;
import org.apache.syncope.common.lib.wa.MfaTrustedDevice;
import org.apache.syncope.common.lib.wa.WAConsentDecision;
import org.apache.syncope.common.lib.wa.WebAuthnDeviceCredential;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.am.AuthProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthProfileDataBinderImplTest {

    private static final String KEY = "AuthProfile-key";

    private static final String OWNER = "bellini";

    private EntityFactory entityFactory;

    private AuthProfileDataBinderImpl binder;

    @BeforeEach
    void setUp() {
        entityFactory = mock(EntityFactory.class);
        binder = new AuthProfileDataBinderImpl(entityFactory);
    }

    private MfaTrustedDevice device() {
        MfaTrustedDevice device = new MfaTrustedDevice();
        device.setId(11L);
        device.setName("device");
        device.setDeviceFingerprint("fingerprint-01");
        device.setRecordKey("record-key-01");
        device.setRecordDate(ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC));
        device.setExpirationDate(ZonedDateTime.of(2026, 2, 1, 12, 0, 0, 0, ZoneOffset.UTC));
        return device;
    }

    private AuthProfile authProfile() {
        AuthProfile profile = mock(AuthProfile.class);
        when(profile.getKey()).thenReturn(KEY);
        when(profile.getOwner()).thenReturn(OWNER);

        List<ImpersonationAccount> impersonationAccounts = new ArrayList<>();
        List<GoogleMfaAuthToken> googleMfaAuthTokens = new ArrayList<>(List.of(
                new GoogleMfaAuthToken.Builder().
                        token(654321).
                        issueDate(LocalDateTime.of(2026, 1, 1, 12, 0)).
                        build()));
        List<GoogleMfaAuthAccount> googleMfaAuthAccounts = new ArrayList<>(List.of(
                new GoogleMfaAuthAccount.Builder().
                        id(7L).
                        name("account").
                        username(OWNER).
                        secretKey("secret-key-01").
                        validationCode(123456).
                        scratchCodes(List.of(1, 2)).
                        registrationDate(ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC)).
                        build()));
        List<MfaTrustedDevice> mfaTrustedDevices = new ArrayList<>(List.of(device()));
        List<WebAuthnDeviceCredential> webAuthnDeviceCredentials = new ArrayList<>(List.of(
                new WebAuthnDeviceCredential.Builder().
                        identifier("identifier-01").
                        json("{\"credentialId\":\"identifier-01\"}").
                        build()));
        List<WAConsentDecision> consentDecisions = new ArrayList<>(List.of(
                new WAConsentDecision.Builder(
                        1L, OWNER, "https://service.example", LocalDateTime.of(2026, 1, 1, 12, 0)).
                        attributes("{\"email\":\"someone@syncope.org\"}").
                        build()));

        when(profile.getImpersonationAccounts()).thenReturn(impersonationAccounts);
        when(profile.getGoogleMfaAuthTokens()).thenReturn(googleMfaAuthTokens);
        when(profile.getGoogleMfaAuthAccounts()).thenReturn(googleMfaAuthAccounts);
        when(profile.getMfaTrustedDevices()).thenReturn(mfaTrustedDevices);
        when(profile.getWebAuthnDeviceCredentials()).thenReturn(webAuthnDeviceCredentials);
        when(profile.getConsentDecisions()).thenReturn(consentDecisions);

        when(profile.add(any(GoogleMfaAuthToken.class))).
                thenAnswer(inv -> googleMfaAuthTokens.add(inv.<GoogleMfaAuthToken>getArgument(0)));
        when(profile.add(any(GoogleMfaAuthAccount.class))).
                thenAnswer(inv -> googleMfaAuthAccounts.add(inv.<GoogleMfaAuthAccount>getArgument(0)));
        when(profile.add(any(MfaTrustedDevice.class))).
                thenAnswer(inv -> mfaTrustedDevices.add(inv.<MfaTrustedDevice>getArgument(0)));
        when(profile.add(any(WebAuthnDeviceCredential.class))).
                thenAnswer(inv -> webAuthnDeviceCredentials.add(inv.<WebAuthnDeviceCredential>getArgument(0)));
        when(profile.add(any(WAConsentDecision.class))).
                thenAnswer(inv -> consentDecisions.add(inv.<WAConsentDecision>getArgument(0)));

        return profile;
    }

    private MfaTrustedDevice redacted(final MfaTrustedDevice device) {
        MfaTrustedDevice redacted = new MfaTrustedDevice();
        redacted.setId(device.getId());
        redacted.setName(device.getName());
        redacted.setDeviceFingerprint(device.getDeviceFingerprint());
        redacted.setRecordDate(device.getRecordDate());
        redacted.setExpirationDate(device.getExpirationDate());
        return redacted;
    }

    private AuthProfileTO redactedTO(final AuthProfile profile) {
        GoogleMfaAuthAccount account = profile.getGoogleMfaAuthAccounts().getFirst();
        GoogleMfaAuthToken token = profile.getGoogleMfaAuthTokens().getFirst();
        MfaTrustedDevice device = profile.getMfaTrustedDevices().getFirst();
        WebAuthnDeviceCredential credential = profile.getWebAuthnDeviceCredentials().getFirst();
        WAConsentDecision consent = profile.getConsentDecisions().getFirst();

        return new AuthProfileTO.Builder().
                key(profile.getKey()).
                owner(profile.getOwner()).
                googleMfaAuthToken(new GoogleMfaAuthToken.Builder().
                        issueDate(token.getIssueDate()).token(0).build()).
                googleMfaAuthAccount(new GoogleMfaAuthAccount.Builder().
                        id(account.getId()).
                        name(account.getName()).
                        username(account.getUsername()).
                        registrationDate(account.getRegistrationDate()).
                        validationCode(0).
                        build()).
                mfaTrustedDevice(redacted(device)).
                webAuthnDeviceCredential(new WebAuthnDeviceCredential.Builder().
                        identifier(credential.getIdentifier()).build()).
                consentDecision(new WAConsentDecision.Builder(
                        consent.getId(), consent.getPrincipal(), consent.getService(), consent.getCreatedDate()).
                        options(consent.getOptions()).
                        reminder(consent.getReminder()).
                        reminderTimeUnit(consent.getReminderTimeUnit()).
                        build()).
                build();
    }

    @Test
    void redactsSensitiveDataByDefault() {
        AuthProfileTO to = binder.getAuthProfileTO(authProfile());

        assertEquals(0, to.getGoogleMfaAuthTokens().getFirst().getOtp());
        assertNull(to.getGoogleMfaAuthAccounts().getFirst().getSecretKey());
        assertEquals(0, to.getGoogleMfaAuthAccounts().getFirst().getValidationCode());
        assertNull(to.getGoogleMfaAuthAccounts().getFirst().getScratchCodes());
        assertNull(to.getMfaTrustedDevices().getFirst().getRecordKey());
        assertNull(to.getWebAuthnDeviceCredentials().getFirst().getJson());
        assertNull(to.getConsentDecisions().getFirst().getAttributes());

        // metadata is kept
        assertEquals(7L, to.getGoogleMfaAuthAccounts().getFirst().getId());
        assertEquals("account", to.getGoogleMfaAuthAccounts().getFirst().getName());
        assertEquals("identifier-01", to.getWebAuthnDeviceCredentials().getFirst().getIdentifier());
        assertEquals("https://service.example", to.getConsentDecisions().getFirst().getService());
    }

    @Test
    void updatePreservesSecretsForMatchingEntries() {
        AuthProfile profile = authProfile();
        AuthProfileTO to = redactedTO(profile);
        to.getGoogleMfaAuthAccounts().getFirst().setName("renamed");

        binder.update(profile, to);

        assertEquals(1, profile.getGoogleMfaAuthAccounts().size());
        GoogleMfaAuthAccount merged = profile.getGoogleMfaAuthAccounts().getFirst();
        assertEquals("renamed", merged.getName());
        assertEquals("secret-key-01", merged.getSecretKey());
        assertEquals(123456, merged.getValidationCode());
        assertEquals(List.of(1, 2), merged.getScratchCodes());

        assertEquals(654321, profile.getGoogleMfaAuthTokens().getFirst().getOtp());
        assertEquals("record-key-01", profile.getMfaTrustedDevices().getFirst().getRecordKey());
        assertEquals("{\"credentialId\":\"identifier-01\"}",
                profile.getWebAuthnDeviceCredentials().getFirst().getJson());
        assertEquals("{\"email\":\"someone@syncope.org\"}",
                profile.getConsentDecisions().getFirst().getAttributes());
    }

    @Test
    void updateDoesNotInheritSecretsForNewEntries() {
        AuthProfile profile = authProfile();
        AuthProfileTO to = redactedTO(profile);
        to.getGoogleMfaAuthAccounts().add(new GoogleMfaAuthAccount.Builder().
                name("new-account").username("someone").build());

        binder.update(profile, to);

        assertEquals(2, profile.getGoogleMfaAuthAccounts().size());

        GoogleMfaAuthAccount added = profile.getGoogleMfaAuthAccounts().getLast();
        assertEquals("new-account", added.getName());
        assertNull(added.getSecretKey());
        assertEquals(0, added.getValidationCode());
        assertTrue(added.getScratchCodes().isEmpty());
    }

    @Test
    void updateOverwritesWithExplicitValues() {
        AuthProfile profile = authProfile();
        AuthProfileTO to = redactedTO(profile);
        to.getGoogleMfaAuthAccounts().getFirst().setSecretKey("new-secret");
        to.getGoogleMfaAuthAccounts().getFirst().setValidationCode(987654);

        binder.update(profile, to);

        assertEquals("new-secret", profile.getGoogleMfaAuthAccounts().getFirst().getSecretKey());
        assertEquals(987654, profile.getGoogleMfaAuthAccounts().getFirst().getValidationCode());
    }

    @Test
    void buildsCopies() {
        AuthProfile profile = authProfile();
        AuthProfileTO to = binder.getAuthProfileTO(profile);

        assertNotSame(profile.getGoogleMfaAuthAccounts().getFirst(), to.getGoogleMfaAuthAccounts().getFirst());
        assertNotSame(profile.getConsentDecisions().getFirst(), to.getConsentDecisions().getFirst());

        to.getGoogleMfaAuthAccounts().clear();
        assertEquals(1, profile.getGoogleMfaAuthAccounts().size());
    }

    @Test
    void createSetsOwnerAndContent() {
        AuthProfile profile = authProfile();
        when(entityFactory.newEntity(AuthProfile.class)).thenReturn(profile);

        AuthProfileTO to = redactedTO(profile);
        AuthProfile created = binder.create(to);

        assertSame(profile, created);
        verify(profile).setOwner(OWNER);
        assertEquals(1, profile.getGoogleMfaAuthAccounts().size());
    }
}
