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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import org.apache.syncope.common.lib.to.AuthProfileTO;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthAccount;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthToken;
import org.apache.syncope.common.lib.wa.ImpersonationAccount;
import org.apache.syncope.common.lib.wa.MfaTrustedDevice;
import org.apache.syncope.common.lib.wa.WAConsentDecision;
import org.apache.syncope.common.lib.wa.WebAuthnDeviceCredential;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.am.AuthProfile;
import org.apache.syncope.core.provisioning.api.data.AuthProfileDataBinder;

public class AuthProfileDataBinderImpl implements AuthProfileDataBinder {

    protected static <T> int matchIndex(
            final List<T> current,
            final boolean[] used,
            final Predicate<T> matcher) {

        for (int i = 0; i < current.size(); i++) {
            if (!used[i] && matcher.test(current.get(i))) {
                return i;
            }
        }
        return -1;
    }

    protected final EntityFactory entityFactory;

    public AuthProfileDataBinderImpl(final EntityFactory entityFactory) {
        this.entityFactory = entityFactory;
    }

    @Override
    public AuthProfileTO getAuthProfileTO(final AuthProfile authProfile) {
        return new AuthProfileTO.Builder().
                key(authProfile.getKey()).
                owner(authProfile.getOwner()).
                impersonationAccounts(authProfile.getImpersonationAccounts().stream().
                        map(account -> new ImpersonationAccount.Builder().
                                impersonated(account.getImpersonated()).
                                build()).
                        toList()).
                googleMfaAuthTokens(authProfile.getGoogleMfaAuthTokens().stream().
                        map(token -> new GoogleMfaAuthToken.Builder().
                                token(0).
                                issueDate(token.getIssueDate()).
                                build()).
                        toList()).
                googleMfaAuthAccounts(authProfile.getGoogleMfaAuthAccounts().stream().
                        map(account -> new GoogleMfaAuthAccount.Builder().
                                id(account.getId()).
                                name(account.getName()).
                                username(account.getUsername()).
                                secretKey(null).
                                validationCode(0).
                                scratchCodes(null).
                                registrationDate(account.getRegistrationDate()).
                                source(account.getSource()).
                                build()).
                        toList()).
                mfaTrustedDevices(authProfile.getMfaTrustedDevices().stream().
                        map(device -> {
                            MfaTrustedDevice redacted = new MfaTrustedDevice();
                            redacted.setId(device.getId());
                            redacted.setName(device.getName());
                            redacted.setDeviceFingerprint(device.getDeviceFingerprint());
                            redacted.setRecordKey(null);
                            redacted.setRecordDate(device.getRecordDate());
                            redacted.setExpirationDate(device.getExpirationDate());
                            return redacted;
                        }).
                        toList()).
                webAuthnDeviceCredentials(authProfile.getWebAuthnDeviceCredentials().stream().
                        map(credential -> new WebAuthnDeviceCredential.Builder().
                                json(null).
                                identifier(credential.getIdentifier()).
                                build()).
                        toList()).
                consentDecisions(authProfile.getConsentDecisions().stream().
                        map(decision -> new WAConsentDecision.Builder(
                                decision.getId(),
                                decision.getPrincipal(),
                                decision.getService(),
                                decision.getCreatedDate()).
                                options(decision.getOptions()).
                                reminder(decision.getReminder()).
                                reminderTimeUnit(decision.getReminderTimeUnit()).
                                attributes(null).
                                build()).
                        toList()).
                build();
    }

    @Override
    public AuthProfile create(final AuthProfileTO authProfileTO) {
        AuthProfile authProfile = entityFactory.newEntity(AuthProfile.class);
        authProfile.setOwner(authProfileTO.getOwner());
        return update(authProfile, authProfileTO);
    }

    @Override
    public AuthProfile update(final AuthProfile authProfile, final AuthProfileTO authProfileTO) {
        // Impersonation accounts have no redacted fields: replace them with copies of the incoming values.
        List<ImpersonationAccount> impersonationAccounts = authProfileTO.getImpersonationAccounts().stream().
                map(account -> new ImpersonationAccount.Builder().
                        impersonated(account.getImpersonated()).
                        build()).
                toList();
        authProfile.setImpersonationAccounts(impersonationAccounts);

        // Merge tokens by identity, preserving stored OTPs when the incoming value is redacted (0).
        List<GoogleMfaAuthToken> currentGoogleMfaAuthTokens =
                authProfile.getGoogleMfaAuthTokens() == null
                        ? List.of() : authProfile.getGoogleMfaAuthTokens();
        List<GoogleMfaAuthToken> googleMfaAuthTokens = new ArrayList<>();
        boolean[] usedGoogleMfaAuthTokens = new boolean[currentGoogleMfaAuthTokens.size()];
        for (GoogleMfaAuthToken original : authProfileTO.getGoogleMfaAuthTokens()) {
            GoogleMfaAuthToken copy = new GoogleMfaAuthToken.Builder().
                    token(original.getOtp()).
                    issueDate(original.getIssueDate()).
                    build();

            int match = matchIndex(currentGoogleMfaAuthTokens, usedGoogleMfaAuthTokens, candidate -> {
                if (original.getIssueDate() != null) {
                    return Objects.equals(candidate.getIssueDate(), original.getIssueDate())
                            && (original.getOtp() == 0 || candidate.getOtp() == original.getOtp());
                }
                return original.getOtp() != 0 && candidate.getOtp() == original.getOtp();
            });
            if (match >= 0) {
                usedGoogleMfaAuthTokens[match] = true;
                if (copy.getOtp() == 0) {
                    copy.setOtp(currentGoogleMfaAuthTokens.get(match).getOtp());
                }
            }
            googleMfaAuthTokens.add(copy);
        }
        authProfile.setGoogleMfaAuthTokens(googleMfaAuthTokens);

        // Merge accounts by identity, preserving stored secrets when incoming values are redacted.
        List<GoogleMfaAuthAccount> currentGoogleMfaAuthAccounts =
                authProfile.getGoogleMfaAuthAccounts() == null
                        ? List.of() : authProfile.getGoogleMfaAuthAccounts();
        List<GoogleMfaAuthAccount> googleMfaAuthAccounts = new ArrayList<>();
        boolean[] usedGoogleMfaAuthAccounts = new boolean[currentGoogleMfaAuthAccounts.size()];
        for (GoogleMfaAuthAccount original : authProfileTO.getGoogleMfaAuthAccounts()) {
            GoogleMfaAuthAccount copy = new GoogleMfaAuthAccount.Builder().
                    id(original.getId()).
                    name(original.getName()).
                    username(original.getUsername()).
                    secretKey(original.getSecretKey()).
                    validationCode(original.getValidationCode()).
                    scratchCodes(original.getScratchCodes() == null
                            ? null : new ArrayList<>(original.getScratchCodes())).
                    registrationDate(original.getRegistrationDate()).
                    source(original.getSource()).
                    build();

            int match = matchIndex(currentGoogleMfaAuthAccounts, usedGoogleMfaAuthAccounts, candidate -> {
                if (original.getId() != 0) {
                    return candidate.getId() == original.getId();
                }
                if (original.getUsername() != null && original.getName() != null) {
                    return Objects.equals(candidate.getUsername(), original.getUsername())
                            && Objects.equals(candidate.getName(), original.getName());
                }
                if (original.getUsername() != null) {
                    return Objects.equals(candidate.getUsername(), original.getUsername());
                }
                if (original.getName() != null) {
                    return Objects.equals(candidate.getName(), original.getName());
                }
                return original.getRegistrationDate() != null
                        && Objects.equals(candidate.getRegistrationDate(), original.getRegistrationDate());
            });
            if (match >= 0) {
                usedGoogleMfaAuthAccounts[match] = true;
                GoogleMfaAuthAccount existing = currentGoogleMfaAuthAccounts.get(match);
                if (copy.getSecretKey() == null) {
                    copy.setSecretKey(existing.getSecretKey());
                }
                if (copy.getValidationCode() == 0) {
                    copy.setValidationCode(existing.getValidationCode());
                }
                if (copy.getScratchCodes() == null || copy.getScratchCodes().isEmpty()) {
                    copy.setScratchCodes(existing.getScratchCodes() == null
                            ? null : new ArrayList<>(existing.getScratchCodes()));
                }
            }
            googleMfaAuthAccounts.add(copy);
        }
        authProfile.setGoogleMfaAuthAccounts(googleMfaAuthAccounts);

        // Merge trusted devices by identity, preserving stored record keys when redacted.
        List<MfaTrustedDevice> currentMfaTrustedDevices =
                authProfile.getMfaTrustedDevices() == null
                        ? List.of() : authProfile.getMfaTrustedDevices();
        List<MfaTrustedDevice> mfaTrustedDevices = new ArrayList<>();
        boolean[] usedMfaTrustedDevices = new boolean[currentMfaTrustedDevices.size()];
        for (MfaTrustedDevice original : authProfileTO.getMfaTrustedDevices()) {
            MfaTrustedDevice copy = new MfaTrustedDevice();
            copy.setId(original.getId());
            copy.setName(original.getName());
            copy.setDeviceFingerprint(original.getDeviceFingerprint());
            copy.setRecordKey(original.getRecordKey());
            copy.setRecordDate(original.getRecordDate());
            copy.setExpirationDate(original.getExpirationDate());

            int match = matchIndex(currentMfaTrustedDevices, usedMfaTrustedDevices, candidate -> {
                if (original.getId() != 0) {
                    return candidate.getId() == original.getId();
                }
                if (original.getDeviceFingerprint() != null) {
                    return Objects.equals(candidate.getDeviceFingerprint(), original.getDeviceFingerprint());
                }
                if (original.getName() != null && original.getRecordDate() != null) {
                    return Objects.equals(candidate.getName(), original.getName())
                            && Objects.equals(candidate.getRecordDate(), original.getRecordDate());
                }
                return original.getRecordDate() != null
                        && Objects.equals(candidate.getRecordDate(), original.getRecordDate());
            });
            if (match >= 0) {
                usedMfaTrustedDevices[match] = true;
                if (copy.getRecordKey() == null) {
                    copy.setRecordKey(currentMfaTrustedDevices.get(match).getRecordKey());
                }
            }
            mfaTrustedDevices.add(copy);
        }
        authProfile.setMfaTrustedDevices(mfaTrustedDevices);

        // Merge WebAuthn credentials by identity, preserving stored JSON when redacted.
        List<WebAuthnDeviceCredential> currentWebAuthnDeviceCredentials =
                authProfile.getWebAuthnDeviceCredentials() == null
                        ? List.of() : authProfile.getWebAuthnDeviceCredentials();
        List<WebAuthnDeviceCredential> webAuthnDeviceCredentials = new ArrayList<>();
        boolean[] usedWebAuthnDeviceCredentials = new boolean[currentWebAuthnDeviceCredentials.size()];
        for (WebAuthnDeviceCredential original : authProfileTO.getWebAuthnDeviceCredentials()) {
            WebAuthnDeviceCredential copy = new WebAuthnDeviceCredential.Builder().
                    json(original.getJson()).
                    identifier(original.getIdentifier()).
                    build();

            int match = matchIndex(currentWebAuthnDeviceCredentials, usedWebAuthnDeviceCredentials,
                    candidate -> original.getIdentifier() != null
                            && Objects.equals(candidate.getIdentifier(), original.getIdentifier()));
            if (match >= 0) {
                usedWebAuthnDeviceCredentials[match] = true;
                if (copy.getJson() == null) {
                    copy.setJson(currentWebAuthnDeviceCredentials.get(match).getJson());
                }
            }
            webAuthnDeviceCredentials.add(copy);
        }
        authProfile.setWebAuthnDeviceCredentials(webAuthnDeviceCredentials);

        // Merge consent decisions by identity, preserving stored attributes when redacted.
        List<WAConsentDecision> currentConsentDecisions =
                authProfile.getConsentDecisions() == null
                        ? List.of() : authProfile.getConsentDecisions();
        List<WAConsentDecision> consentDecisions = new ArrayList<>();
        boolean[] usedConsentDecisions = new boolean[currentConsentDecisions.size()];
        for (WAConsentDecision original : authProfileTO.getConsentDecisions()) {
            WAConsentDecision copy = new WAConsentDecision.Builder(
                    original.getId(),
                    original.getPrincipal(),
                    original.getService(),
                    original.getCreatedDate()).
                    options(original.getOptions()).
                    reminder(original.getReminder()).
                    reminderTimeUnit(original.getReminderTimeUnit()).
                    attributes(original.getAttributes()).
                    build();

            int match = matchIndex(currentConsentDecisions, usedConsentDecisions, candidate -> {
                if (original.getId() != 0) {
                    return candidate.getId() == original.getId();
                }
                if (original.getPrincipal() != null && original.getService() != null) {
                    return Objects.equals(candidate.getPrincipal(), original.getPrincipal())
                            && Objects.equals(candidate.getService(), original.getService());
                }
                if (original.getPrincipal() != null) {
                    return Objects.equals(candidate.getPrincipal(), original.getPrincipal());
                }
                return original.getCreatedDate() != null
                        && Objects.equals(candidate.getCreatedDate(), original.getCreatedDate());
            });
            if (match >= 0) {
                usedConsentDecisions[match] = true;
                if (copy.getAttributes() == null) {
                    copy.setAttributes(currentConsentDecisions.get(match).getAttributes());
                }
            }
            consentDecisions.add(copy);
        }
        authProfile.setConsentDecisions(consentDecisions);

        return authProfile;
    }
}
