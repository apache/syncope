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
package org.apache.syncope.core.persistence.jpa.inner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Clob;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthAccount;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthToken;
import org.apache.syncope.common.lib.wa.ImpersonationAccount;
import org.apache.syncope.common.lib.wa.MfaTrustedDevice;
import org.apache.syncope.common.lib.wa.WAConsentDecision;
import org.apache.syncope.common.lib.wa.WebAuthnDeviceCredential;
import org.apache.syncope.core.persistence.api.dao.AuthProfileDAO;
import org.apache.syncope.core.persistence.api.entity.am.AuthProfile;
import org.apache.syncope.core.persistence.jpa.AbstractTest;
import org.apache.syncope.core.persistence.jpa.entity.am.JPAAuthProfile;
import org.apache.syncope.core.provisioning.api.serialization.POJOHelper;
import org.apache.syncope.core.spring.security.SecureRandomUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class AuthProfileTest extends AbstractTest {

    @Autowired
    private AuthProfileDAO authProfileDAO;

    @BeforeEach
    void beforeEach() {
        entityManager.createQuery("DELETE FROM " + JPAAuthProfile.class.getSimpleName()).executeUpdate();
    }

    @Test
    void googleMfaToken() {
        String id = SecureRandomUtils.generateRandomUUID().toString();

        AuthProfile profile = entityFactory.newEntity(AuthProfile.class);
        profile.setOwner(id);
        GoogleMfaAuthToken token = new GoogleMfaAuthToken.Builder().issueDate(LocalDateTime.now()).token(12345).build();
        profile.add(token);
        authProfileDAO.save(profile);

        entityManager.flush();

        profile = authProfileDAO.findByOwner(id).orElseThrow();
        assertEquals(profile, authProfileDAO.findById(profile.getKey()).orElseThrow());
        assertEquals(1, profile.getGoogleMfaAuthTokens().size());
        assertEquals(token, profile.getGoogleMfaAuthTokens().getFirst());

        profile.setOwner("SyncopeCreate-New");
        profile.getGoogleMfaAuthTokens().clear();
        profile.add(new GoogleMfaAuthToken.Builder().issueDate(LocalDateTime.now()).token(54321).build());
        authProfileDAO.save(profile);

        entityManager.flush();

        assertFalse(authProfileDAO.findByOwner(id).isPresent());

        profile = authProfileDAO.findByOwner("SyncopeCreate-New").orElseThrow();
        assertEquals(1, profile.getGoogleMfaAuthTokens().size());
        assertEquals(54321, profile.getGoogleMfaAuthTokens().getFirst().getOtp());
    }

    @Test
    void webAuthnRegisteredDevice() {
        String id = SecureRandomUtils.generateRandomUUID().toString();
        String record = "[ {"
                + "    \"userIdentity\" : {"
                + "      \"name\" : \"casuser\","
                + "      \"displayName\" : \"casuser\""
                + "    },"
                + "    \"credential\" : {"
                + "      \"credentialId\" : \"fFGyV3K5x1\""
                + "    },"
                + "    \"username\" : \"casuser\""
                + "  } ]";

        WebAuthnDeviceCredential credential = new WebAuthnDeviceCredential.Builder().
                json(record).
                identifier("fFGyV3K5x1").
                build();

        createAuthProfileWithWebAuthnDevice(id, List.of(credential));

        Optional<? extends AuthProfile> result = authProfileDAO.findByOwner(id);
        assertTrue(result.isPresent());

        assertFalse(authProfileDAO.findAll(Pageable.unpaged()).isEmpty());

        AuthProfile authProfile = result.get();
        result = authProfileDAO.findById(authProfile.getKey());
        assertTrue(result.isPresent());

        authProfile.setOwner("newowner");
        authProfile.getWebAuthnDeviceCredentials().clear();
        authProfileDAO.save(authProfile);

        assertFalse(authProfileDAO.findByOwner(id).isPresent());
    }

    @Test
    void googleMfaAccount() {
        String id = SecureRandomUtils.generateRandomUUID().toString();

        createAuthProfileWithAccount(id);

        AuthProfile authProfile = authProfileDAO.findByOwner(id).orElseThrow();

        assertFalse(authProfileDAO.findAll(Pageable.unpaged()).isEmpty());

        authProfile = authProfileDAO.findById(authProfile.getKey()).orElseThrow();

        String secret = SecureRandomUtils.generateRandomUUID().toString();
        GoogleMfaAuthAccount googleMfaAuthAccount = authProfile.getGoogleMfaAuthAccounts().getFirst();
        googleMfaAuthAccount.setSecretKey(secret);

        authProfile.getGoogleMfaAuthAccounts().clear();
        authProfile.add(googleMfaAuthAccount);
        authProfile = authProfileDAO.save(authProfile);
        assertEquals(secret, authProfile.getGoogleMfaAuthAccounts().getFirst().getSecretKey());
    }

    @Test
    void impersonationAccounts() {
        String id = SecureRandomUtils.generateRandomUUID().toString();

        createAuthProfileWithAccount(id);

        Optional<? extends AuthProfile> result = authProfileDAO.findByOwner(id);
        assertTrue(result.isPresent());

        AuthProfile authProfile = result.get();
        result = authProfileDAO.findById(authProfile.getKey());
        assertTrue(result.isPresent());

        List<ImpersonationAccount> accounts = IntStream.range(1, 10).
                mapToObj(i -> new ImpersonationAccount.Builder().impersonated("impersonatee" + i).build()).
                toList();

        authProfile.getImpersonationAccounts().clear();
        accounts.forEach(authProfile::add);
        authProfile = authProfileDAO.save(authProfile);
        assertEquals(accounts.size(), authProfile.getImpersonationAccounts().size());
    }

    @Test
    void findByOwnerLike() {
        createAuthProfileWithAccount("owner1");
        createAuthProfileWithAccount("owner2");
        createAuthProfileWithAccount("test");

        entityManager.flush();

        List<? extends AuthProfile> result = authProfileDAO.findByOwnerLike("owner%", Pageable.unpaged());
        assertEquals(2, result.size());
        assertEquals(2, authProfileDAO.countByOwnerLike("owner%"));
    }

    @Test
    void sensitiveDataIsEncryptedAtRest() throws SQLException {
        String owner = SecureRandomUtils.generateRandomUUID().toString();

        MfaTrustedDevice device = new MfaTrustedDevice();
        device.setId(11L);
        device.setName("device");
        device.setRecordKey("record-key-at-rest");
        device.setRecordDate(ZonedDateTime.now());
        device.setExpirationDate(ZonedDateTime.now().plusDays(30));

        WAConsentDecision decision = new WAConsentDecision.Builder(
                21L, owner, "https://service.example", LocalDateTime.now()).
                attributes("{\"email\":\"someone@syncope.org\"}").
                build();

        AuthProfile profile = entityFactory.newEntity(AuthProfile.class);
        profile.setOwner(owner);
        profile.add(new ImpersonationAccount.Builder().impersonated("impersonated-at-rest").build());
        profile.add(new GoogleMfaAuthToken.Builder().token(654321).issueDate(LocalDateTime.now()).build());
        profile.add(new GoogleMfaAuthAccount.Builder().
                id(7L).
                name("account-at-rest").
                username(owner).
                secretKey("secret-key-at-rest").
                validationCode(123456).
                scratchCodes(List.of(1, 2)).
                registrationDate(ZonedDateTime.now()).
                build());
        profile.add(device);
        profile.add(new WebAuthnDeviceCredential.Builder().
                identifier("identifier-at-rest").
                json("{\"credentialId\":\"identifier-at-rest\"}").
                build());
        profile.add(decision);
        authProfileDAO.save(profile);
        entityManager.flush();

        for (String field : List.of(
                "impersonationAccounts", "googleMfaAuthAccounts", "googleMfaAuthTokens",
                "mfaTrustedDevices", "webAuthnDeviceCredentials", "waConsentDecisions")) {

            String raw = rawField(field, owner);
            assertFalse(raw.isBlank(), field + " must not be empty");
            assertFalse(raw.trim().startsWith("["), field + " must be stored encrypted");
        }
        assertFalse(rawField("googleMfaAuthAccounts", owner).contains("secret-key-at-rest"));
        assertFalse(rawField("waConsentDecisions", owner).contains("someone@syncope.org"));

        AuthProfile reloaded = authProfileDAO.findByOwner(owner).orElseThrow();
        assertEquals("secret-key-at-rest", reloaded.getGoogleMfaAuthAccounts().getFirst().getSecretKey());
        assertEquals("record-key-at-rest", reloaded.getMfaTrustedDevices().getFirst().getRecordKey());
        assertEquals("{\"credentialId\":\"identifier-at-rest\"}",
                reloaded.getWebAuthnDeviceCredentials().getFirst().getJson());
    }

    @Test
    void legacyPlaintextIsDecodedAndReencrypted() throws SQLException {
        String owner = SecureRandomUtils.generateRandomUUID().toString();

        createAuthProfileWithAccount(owner);
        entityManager.flush();

        // simulate a row written before encryption at rest was introduced
        GoogleMfaAuthAccount legacy = new GoogleMfaAuthAccount.Builder().
                id(42L).
                name("legacy").
                username(owner).
                secretKey("legacy-secret-key").
                validationCode(987654).
                scratchCodes(List.of(7, 8)).
                registrationDate(ZonedDateTime.now()).
                build();
        entityManager.createNativeQuery("UPDATE " + JPAAuthProfile.TABLE
                + " SET googleMfaAuthAccounts = ?1 WHERE owner = ?2").
                setParameter(1, POJOHelper.serialize(List.of(legacy))).
                setParameter(2, owner).
                executeUpdate();
        entityManager.clear();

        AuthProfile profile = authProfileDAO.findByOwner(owner).orElseThrow();
        GoogleMfaAuthAccount account = profile.getGoogleMfaAuthAccounts().getFirst();
        assertEquals(42L, account.getId());
        assertEquals("legacy", account.getName());
        assertEquals("legacy-secret-key", account.getSecretKey());
        assertEquals(987654, account.getValidationCode());

        // any subsequent update re-encrypts the row
        profile.getGoogleMfaAuthAccounts().clear();
        profile.add(new GoogleMfaAuthAccount.Builder().
                id(account.getId()).
                name(account.getName()).
                username(account.getUsername()).
                secretKey(account.getSecretKey()).
                validationCode(account.getValidationCode()).
                scratchCodes(List.copyOf(account.getScratchCodes())).
                registrationDate(account.getRegistrationDate()).
                source("migrated").
                build());
        authProfileDAO.save(profile);
        entityManager.flush();

        String raw = rawField("googleMfaAuthAccounts", owner);
        assertFalse(raw.isBlank());
        assertFalse(raw.trim().startsWith("["));
        assertFalse(raw.contains("legacy-secret-key"));
    }

    private String rawField(final String field, final String owner) throws SQLException {
        Object raw = entityManager.createNativeQuery(
                "SELECT " + field + " FROM " + JPAAuthProfile.TABLE + " WHERE owner = ?1").
                setParameter(1, owner).
                getSingleResult();
        return raw instanceof Clob clob
                ? clob.getSubString(1, (int) clob.length())
                : raw.toString();
    }

    private AuthProfile createAuthProfileWithWebAuthnDevice(
            final String owner,
            final List<WebAuthnDeviceCredential> credentials) {

        AuthProfile profile = entityFactory.newEntity(AuthProfile.class);
        profile.setOwner(owner);
        credentials.forEach(profile::add);
        return authProfileDAO.save(profile);
    }

    private AuthProfile createAuthProfileWithAccount(final String owner) {
        AuthProfile profile = entityFactory.newEntity(AuthProfile.class);
        profile.setOwner(owner);
        GoogleMfaAuthAccount account = new GoogleMfaAuthAccount.Builder()
                .registrationDate(ZonedDateTime.now())
                .scratchCodes(List.of(1, 2, 3, 4, 5))
                .secretKey(SecureRandomUtils.generateRandomUUID().toString())
                .validationCode(123456)
                .name(SecureRandomUtils.generateRandomUUID().toString())
                .username(owner)
                .build();
        profile.getGoogleMfaAuthAccounts().add(account);
        return authProfileDAO.save(profile);
    }
}
