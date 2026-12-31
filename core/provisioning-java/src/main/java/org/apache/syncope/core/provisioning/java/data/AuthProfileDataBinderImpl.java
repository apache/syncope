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

    protected final EntityFactory entityFactory;

    public AuthProfileDataBinderImpl(final EntityFactory entityFactory) {
        this.entityFactory = entityFactory;
    }

    protected ImpersonationAccount copy(final ImpersonationAccount account) {
        return new ImpersonationAccount.Builder().
                impersonated(account.getImpersonated()).
                build();
    }

    protected GoogleMfaAuthToken copy(final GoogleMfaAuthToken token) {
        return new GoogleMfaAuthToken.Builder().
                token(token.getOtp()).
                issueDate(token.getIssueDate()).
                build();
    }

    protected GoogleMfaAuthAccount copy(final GoogleMfaAuthAccount account) {
        return new GoogleMfaAuthAccount.Builder().
                id(account.getId()).
                name(account.getName()).
                username(account.getUsername()).
                secretKey(account.getSecretKey()).
                validationCode(account.getValidationCode()).
                scratchCodes(account.getScratchCodes() == null
                        ? null : new ArrayList<>(account.getScratchCodes())).
                registrationDate(account.getRegistrationDate()).
                source(account.getSource()).
                build();
    }

    protected MfaTrustedDevice copy(final MfaTrustedDevice device) {
        MfaTrustedDevice copy = new MfaTrustedDevice();
        copy.setId(device.getId());
        copy.setName(device.getName());
        copy.setDeviceFingerprint(device.getDeviceFingerprint());
        copy.setRecordKey(device.getRecordKey());
        copy.setRecordDate(device.getRecordDate());
        copy.setExpirationDate(device.getExpirationDate());
        return copy;
    }

    protected WebAuthnDeviceCredential copy(final WebAuthnDeviceCredential credential) {
        return new WebAuthnDeviceCredential.Builder().
                json(credential.getJson()).
                identifier(credential.getIdentifier()).
                build();
    }

    protected WAConsentDecision copy(final WAConsentDecision decision) {
        return new WAConsentDecision.Builder(
                decision.getId(),
                decision.getPrincipal(),
                decision.getService(),
                decision.getCreatedDate()).
                options(decision.getOptions()).
                reminder(decision.getReminder()).
                reminderTimeUnit(decision.getReminderTimeUnit()).
                attributes(decision.getAttributes()).
                build();
    }

    protected AuthProfileTO buildAuthProfileTO(final AuthProfile authProfile) {
        return new AuthProfileTO.Builder().
                key(authProfile.getKey()).
                owner(authProfile.getOwner()).
                impersonationAccounts(authProfile.getImpersonationAccounts().stream().map(this::copy).toList()).
                googleMfaAuthTokens(authProfile.getGoogleMfaAuthTokens().stream().map(this::copy).toList()).
                googleMfaAuthAccounts(authProfile.getGoogleMfaAuthAccounts().stream().map(this::copy).toList()).
                mfaTrustedDevices(authProfile.getMfaTrustedDevices().stream().map(this::copy).toList()).
                webAuthnDeviceCredentials(authProfile.getWebAuthnDeviceCredentials().stream().
                        map(this::copy).toList()).
                consentDecisions(authProfile.getConsentDecisions().stream().map(this::copy).toList()).
                build();
    }

    protected void redact(final AuthProfileTO authProfileTO) {
        authProfileTO.getGoogleMfaAuthTokens().forEach(token -> token.setOtp(0));
        authProfileTO.getGoogleMfaAuthAccounts().forEach(account -> {
            account.setSecretKey(null);
            account.setValidationCode(0);
            account.setScratchCodes(null);
        });
        authProfileTO.getMfaTrustedDevices().forEach(device -> device.setRecordKey(null));
        authProfileTO.getWebAuthnDeviceCredentials().forEach(credential -> credential.setJson(null));
        authProfileTO.getConsentDecisions().forEach(decision -> decision.setAttributes(null));
    }

    @Override
    public AuthProfileTO getAuthProfileTO(final AuthProfile authProfile) {
        AuthProfileTO authProfileTO = buildAuthProfileTO(authProfile);
        redact(authProfileTO);
        return authProfileTO;
    }

    @Override
    public AuthProfile create(final AuthProfileTO authProfileTO) {
        AuthProfile authProfile = entityFactory.newEntity(AuthProfile.class);
        authProfile.setOwner(authProfileTO.getOwner());
        return update(authProfile, authProfileTO);
    }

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

    protected static boolean googleMfaAuthTokenMatches(
            final GoogleMfaAuthToken current,
            final GoogleMfaAuthToken incoming) {

        if (incoming.getIssueDate() != null) {
            return Objects.equals(current.getIssueDate(), incoming.getIssueDate())
                    && (incoming.getOtp() == 0 || current.getOtp() == incoming.getOtp());
        }
        return incoming.getOtp() != 0 && current.getOtp() == incoming.getOtp();
    }

    protected static boolean googleMfaAuthAccountMatches(
            final GoogleMfaAuthAccount current,
            final GoogleMfaAuthAccount incoming) {

        if (incoming.getId() != 0) {
            return current.getId() == incoming.getId();
        }
        if (incoming.getUsername() != null && incoming.getName() != null) {
            return Objects.equals(current.getUsername(), incoming.getUsername())
                    && Objects.equals(current.getName(), incoming.getName());
        }
        if (incoming.getUsername() != null) {
            return Objects.equals(current.getUsername(), incoming.getUsername());
        }
        if (incoming.getName() != null) {
            return Objects.equals(current.getName(), incoming.getName());
        }
        return incoming.getRegistrationDate() != null
                && Objects.equals(current.getRegistrationDate(), incoming.getRegistrationDate());
    }

    protected static boolean mfaTrustedDeviceMatches(
            final MfaTrustedDevice current,
            final MfaTrustedDevice incoming) {

        if (incoming.getId() != 0) {
            return current.getId() == incoming.getId();
        }
        if (incoming.getDeviceFingerprint() != null) {
            return Objects.equals(current.getDeviceFingerprint(), incoming.getDeviceFingerprint());
        }
        if (incoming.getName() != null && incoming.getRecordDate() != null) {
            return Objects.equals(current.getName(), incoming.getName())
                    && Objects.equals(current.getRecordDate(), incoming.getRecordDate());
        }
        return incoming.getRecordDate() != null
                && Objects.equals(current.getRecordDate(), incoming.getRecordDate());
    }

    protected static boolean webAuthnDeviceCredentialMatches(
            final WebAuthnDeviceCredential current,
            final WebAuthnDeviceCredential incoming) {

        return incoming.getIdentifier() != null
                && Objects.equals(current.getIdentifier(), incoming.getIdentifier());
    }

    protected static boolean consentDecisionMatches(
            final WAConsentDecision current,
            final WAConsentDecision incoming) {

        if (incoming.getId() != 0) {
            return current.getId() == incoming.getId();
        }
        if (incoming.getPrincipal() != null && incoming.getService() != null) {
            return Objects.equals(current.getPrincipal(), incoming.getPrincipal())
                    && Objects.equals(current.getService(), incoming.getService());
        }
        if (incoming.getPrincipal() != null) {
            return Objects.equals(current.getPrincipal(), incoming.getPrincipal());
        }
        return incoming.getCreatedDate() != null
                && Objects.equals(current.getCreatedDate(), incoming.getCreatedDate());
    }

    protected List<GoogleMfaAuthToken> mergeGoogleMfaAuthTokens(
            final List<GoogleMfaAuthToken> current,
            final List<GoogleMfaAuthToken> incoming) {

        List<GoogleMfaAuthToken> currentList = current == null ? List.of() : current;
        boolean[] used = new boolean[currentList.size()];
        List<GoogleMfaAuthToken> merged = new ArrayList<>(incoming.size());
        for (GoogleMfaAuthToken original : incoming) {
            GoogleMfaAuthToken copy = copy(original);

            int match = matchIndex(currentList, used,
                    candidate -> googleMfaAuthTokenMatches(candidate, original));
            if (match >= 0) {
                used[match] = true;
                if (copy.getOtp() == 0) {
                    copy.setOtp(currentList.get(match).getOtp());
                }
            }
            merged.add(copy);
        }
        return merged;
    }

    protected List<GoogleMfaAuthAccount> mergeGoogleMfaAuthAccounts(
            final List<GoogleMfaAuthAccount> current,
            final List<GoogleMfaAuthAccount> incoming) {

        List<GoogleMfaAuthAccount> currentList = current == null ? List.of() : current;
        boolean[] used = new boolean[currentList.size()];
        List<GoogleMfaAuthAccount> merged = new ArrayList<>(incoming.size());
        for (GoogleMfaAuthAccount original : incoming) {
            GoogleMfaAuthAccount copy = copy(original);

            int match = matchIndex(currentList, used,
                    candidate -> googleMfaAuthAccountMatches(candidate, original));
            if (match >= 0) {
                used[match] = true;
                GoogleMfaAuthAccount existing = currentList.get(match);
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
            merged.add(copy);
        }
        return merged;
    }

    protected List<MfaTrustedDevice> mergeMfaTrustedDevices(
            final List<MfaTrustedDevice> current,
            final List<MfaTrustedDevice> incoming) {

        List<MfaTrustedDevice> currentList = current == null ? List.of() : current;
        boolean[] used = new boolean[currentList.size()];
        List<MfaTrustedDevice> merged = new ArrayList<>(incoming.size());
        for (MfaTrustedDevice original : incoming) {
            MfaTrustedDevice copy = copy(original);

            int match = matchIndex(currentList, used,
                    candidate -> mfaTrustedDeviceMatches(candidate, original));
            if (match >= 0) {
                used[match] = true;
                if (copy.getRecordKey() == null) {
                    copy.setRecordKey(currentList.get(match).getRecordKey());
                }
            }
            merged.add(copy);
        }
        return merged;
    }

    protected List<WebAuthnDeviceCredential> mergeWebAuthnDeviceCredentials(
            final List<WebAuthnDeviceCredential> current,
            final List<WebAuthnDeviceCredential> incoming) {

        List<WebAuthnDeviceCredential> currentList = current == null ? List.of() : current;
        boolean[] used = new boolean[currentList.size()];
        List<WebAuthnDeviceCredential> merged = new ArrayList<>(incoming.size());
        for (WebAuthnDeviceCredential original : incoming) {
            WebAuthnDeviceCredential copy = copy(original);

            int match = matchIndex(currentList, used,
                    candidate -> webAuthnDeviceCredentialMatches(candidate, original));
            if (match >= 0) {
                used[match] = true;
                if (copy.getJson() == null) {
                    copy.setJson(currentList.get(match).getJson());
                }
            }
            merged.add(copy);
        }
        return merged;
    }

    protected List<WAConsentDecision> mergeConsentDecisions(
            final List<WAConsentDecision> current,
            final List<WAConsentDecision> incoming) {

        List<WAConsentDecision> currentList = current == null ? List.of() : current;
        boolean[] used = new boolean[currentList.size()];
        List<WAConsentDecision> merged = new ArrayList<>(incoming.size());
        for (WAConsentDecision original : incoming) {
            WAConsentDecision copy = copy(original);

            int match = matchIndex(currentList, used,
                    candidate -> consentDecisionMatches(candidate, original));
            if (match >= 0) {
                used[match] = true;
                if (copy.getAttributes() == null) {
                    copy.setAttributes(currentList.get(match).getAttributes());
                }
            }
            merged.add(copy);
        }
        return merged;
    }

    @Override
    public AuthProfile update(final AuthProfile authProfile, final AuthProfileTO authProfileTO) {
        authProfile.setImpersonationAccounts(authProfileTO.getImpersonationAccounts().stream().
                map(this::copy).toList());
        authProfile.setGoogleMfaAuthTokens(
                mergeGoogleMfaAuthTokens(
                        authProfile.getGoogleMfaAuthTokens(),
                        authProfileTO.getGoogleMfaAuthTokens()));
        authProfile.setGoogleMfaAuthAccounts(
                mergeGoogleMfaAuthAccounts(
                        authProfile.getGoogleMfaAuthAccounts(),
                        authProfileTO.getGoogleMfaAuthAccounts()));
        authProfile.setMfaTrustedDevices(
                mergeMfaTrustedDevices(
                        authProfile.getMfaTrustedDevices(),
                        authProfileTO.getMfaTrustedDevices()));
        authProfile.setWebAuthnDeviceCredentials(
                mergeWebAuthnDeviceCredentials(
                        authProfile.getWebAuthnDeviceCredentials(),
                        authProfileTO.getWebAuthnDeviceCredentials()));
        authProfile.setConsentDecisions(
                mergeConsentDecisions(
                        authProfile.getConsentDecisions(),
                        authProfileTO.getConsentDecisions()));
        return authProfile;
    }
}
