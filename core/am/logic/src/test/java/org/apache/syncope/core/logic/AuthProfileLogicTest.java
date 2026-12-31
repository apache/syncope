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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.to.AuthProfileTO;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthAccount;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthToken;
import org.apache.syncope.common.lib.wa.ImpersonationAccount;
import org.apache.syncope.common.lib.wa.MfaTrustedDevice;
import org.apache.syncope.common.lib.wa.WAConsentDecision;
import org.apache.syncope.common.lib.wa.WebAuthnDeviceCredential;
import org.apache.syncope.core.persistence.api.dao.AuthProfileDAO;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.am.AuthProfile;
import org.apache.syncope.core.provisioning.api.data.AuthProfileDataBinder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

public class AuthProfileLogicTest {

    private static final String KEY = "AuthProfile-key";

    private static final String OWNER = "bellini";

    private AuthProfileDataBinder binder;

    private AuthProfileDAO authProfileDAO;

    private AuthProfileLogic logic;

    private Authentication authentication;

    @BeforeEach
    public void setUp() {
        binder = mock(AuthProfileDataBinder.class);
        authProfileDAO = mock(AuthProfileDAO.class);
        logic = new AuthProfileLogic(binder, authProfileDAO, mock(EntityFactory.class));

        authentication = SecurityContextHolder.getContext().getAuthentication();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                OWNER, "unused", List.of(new SimpleGrantedAuthority(OWNER))));
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private AuthProfile authProfile() {
        GoogleMfaAuthAccount account = new GoogleMfaAuthAccount.Builder().
                id(7L).
                name("account").
                username(OWNER).
                secretKey("secret-key-01").
                validationCode(123456).
                scratchCodes(List.of(1, 2)).
                registrationDate(ZonedDateTime.now(ZoneOffset.UTC)).
                build();
        GoogleMfaAuthToken token = new GoogleMfaAuthToken.Builder().
                token(654321).
                issueDate(LocalDateTime.of(2026, 1, 1, 12, 0)).
                build();
        MfaTrustedDevice device = new MfaTrustedDevice();
        device.setId(11L);
        device.setName("device");
        device.setRecordKey("record-key-01");
        WebAuthnDeviceCredential credential = new WebAuthnDeviceCredential.Builder().
                identifier("identifier-01").
                json("{\"credentialId\":\"identifier-01\"}").
                build();
        WAConsentDecision consent1 = new WAConsentDecision.Builder(
                1L, OWNER, "https://service1.example", LocalDateTime.of(2026, 1, 1, 12, 0)).build();
        WAConsentDecision consent2 = new WAConsentDecision.Builder(
                2L, OWNER, "https://service2.example", LocalDateTime.of(2026, 1, 2, 12, 0)).build();

        AuthProfile profile = mock(AuthProfile.class);
        when(profile.getKey()).thenReturn(KEY);
        when(profile.getOwner()).thenReturn(OWNER);
        when(profile.getImpersonationAccounts()).
                thenAnswer(inv -> new ArrayList<ImpersonationAccount>());
        when(profile.getGoogleMfaAuthTokens()).
                thenAnswer(inv -> new ArrayList<>(List.of(token)));
        when(profile.getGoogleMfaAuthAccounts()).
                thenAnswer(inv -> new ArrayList<>(List.of(account)));
        when(profile.getMfaTrustedDevices()).
                thenAnswer(inv -> new ArrayList<>(List.of(device)));
        when(profile.getWebAuthnDeviceCredentials()).
                thenAnswer(inv -> new ArrayList<>(List.of(credential)));
        when(profile.getConsentDecisions()).
                thenAnswer(inv -> new ArrayList<>(List.of(consent1, consent2)));

        doReturn(Optional.of(profile)).when(authProfileDAO).findByOwner(OWNER);

        return profile;
    }

    private AuthProfileTO redactedTO(final AuthProfile profile) {
        GoogleMfaAuthAccount account = profile.getGoogleMfaAuthAccounts().getFirst();
        GoogleMfaAuthToken token = profile.getGoogleMfaAuthTokens().getFirst();
        MfaTrustedDevice device = profile.getMfaTrustedDevices().getFirst();
        WebAuthnDeviceCredential credential = profile.getWebAuthnDeviceCredentials().getFirst();

        MfaTrustedDevice redactedDevice = new MfaTrustedDevice();
        redactedDevice.setId(device.getId());
        redactedDevice.setName(device.getName());
        redactedDevice.setDeviceFingerprint(device.getDeviceFingerprint());
        redactedDevice.setRecordDate(device.getRecordDate());
        redactedDevice.setExpirationDate(device.getExpirationDate());

        return new AuthProfileTO.Builder().
                key(KEY).
                owner(OWNER).
                googleMfaAuthToken(new GoogleMfaAuthToken.Builder().
                        issueDate(token.getIssueDate()).token(0).build()).
                googleMfaAuthAccount(new GoogleMfaAuthAccount.Builder().
                        id(account.getId()).
                        name(account.getName()).
                        username(account.getUsername()).
                        registrationDate(account.getRegistrationDate()).
                        validationCode(0).
                        build()).
                mfaTrustedDevice(redactedDevice).
                webAuthnDeviceCredential(new WebAuthnDeviceCredential.Builder().
                        identifier(credential.getIdentifier()).build()).
                consentDecision(profile.getConsentDecisions().getFirst()).
                build();
    }

    @Test
    public void redactedPlaceholdersMatchCurrentValues() {
        AuthProfile profile = authProfile();
        GoogleMfaAuthAccount current = profile.getGoogleMfaAuthAccounts().getFirst();

        assertTrue(AuthProfileLogic.googleMfaAuthAccountMatches(current, new GoogleMfaAuthAccount.Builder().
                id(current.getId()).
                name(current.getName()).
                username(current.getUsername()).
                registrationDate(current.getRegistrationDate()).
                build()));

        assertFalse(AuthProfileLogic.googleMfaAuthAccountMatches(current, new GoogleMfaAuthAccount.Builder().
                id(current.getId()).
                name(current.getName()).
                username(current.getUsername()).
                secretKey("tampered").
                build()));
    }

    @Test
    public void selfUpdateAcceptsRedactedUpdate() {
        AuthProfile profile = authProfile();
        AuthProfileTO to = redactedTO(profile);

        assertDoesNotThrow(() -> logic.selfUpdate(to));

        verify(binder).update(profile, to);
        verify(authProfileDAO).save(profile);
    }

    @Test
    public void selfUpdateRejectsSecretChange() {
        AuthProfile profile = authProfile();
        AuthProfileTO to = redactedTO(profile);

        to.getGoogleMfaAuthAccounts().getFirst().setSecretKey("tampered-secret");

        assertThrows(SyncopeClientException.class, () -> logic.selfUpdate(to));
    }

    @Test
    public void selfUpdateRejectsNewItem() {
        AuthProfile profile = authProfile();
        AuthProfileTO to = redactedTO(profile);

        to.getGoogleMfaAuthTokens().add(new GoogleMfaAuthToken.Builder().
                issueDate(LocalDateTime.of(2026, 1, 2, 12, 0)).token(0).build());

        assertThrows(SyncopeClientException.class, () -> logic.selfUpdate(to));
    }

    @Test
    public void selfUpdateRejectsAddedConsentDecision() {
        AuthProfile profile = authProfile();
        AuthProfileTO to = redactedTO(profile);

        to.getConsentDecisions().add(new WAConsentDecision.Builder(
                3L, OWNER, "https://service3.example", LocalDateTime.of(2026, 1, 3, 12, 0)).build());

        assertThrows(SyncopeClientException.class, () -> logic.selfUpdate(to));
    }
}
