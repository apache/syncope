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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.to.AuthProfileTO;
import org.apache.syncope.common.lib.types.AMEntitlement;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthAccount;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthToken;
import org.apache.syncope.common.lib.wa.MfaTrustedDevice;
import org.apache.syncope.common.lib.wa.WAConsentDecision;
import org.apache.syncope.common.lib.wa.WebAuthnDeviceCredential;
import org.apache.syncope.core.persistence.api.dao.AuthProfileDAO;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.am.AuthProfile;
import org.apache.syncope.core.persistence.api.search.SyncopePage;
import org.apache.syncope.core.provisioning.api.data.AuthProfileDataBinder;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

public class AuthProfileLogic extends AbstractAuthProfileLogic {

    protected static <T> boolean isSubset(
            final List<T> current,
            final List<T> update,
            final BiPredicate<T, T> matcher) {

        List<T> remaining = new ArrayList<>(current == null ? List.of() : current);
        for (T incoming : update == null ? List.<T>of() : update) {
            int match = -1;
            for (int i = 0; i < remaining.size() && match < 0; i++) {
                if (matcher.test(remaining.get(i), incoming)) {
                    match = i;
                }
            }
            if (match < 0) {
                return false;
            }
            remaining.remove(match);
        }
        return true;
    }

    protected static <T> boolean listMatches(
            final List<T> current,
            final List<T> update,
            final BiPredicate<T, T> matcher) {

        int currentSize = current == null ? 0 : current.size();
        int updateSize = update == null ? 0 : update.size();
        return currentSize == updateSize && isSubset(current, update, matcher);
    }

    protected static boolean googleMfaAuthTokenMatches(
            final GoogleMfaAuthToken current,
            final GoogleMfaAuthToken incoming) {

        return Objects.equals(current.getIssueDate(), incoming.getIssueDate())
                && (incoming.getOtp() == 0 || current.getOtp() == incoming.getOtp());
    }

    protected static boolean googleMfaAuthAccountMatches(
            final GoogleMfaAuthAccount current,
            final GoogleMfaAuthAccount incoming) {

        return current.getId() == incoming.getId()
                && Objects.equals(current.getName(), incoming.getName())
                && Objects.equals(current.getUsername(), incoming.getUsername())
                && (incoming.getSecretKey() == null || Objects.equals(current.getSecretKey(), incoming.getSecretKey()))
                && (incoming.getValidationCode() == 0
                        || current.getValidationCode() == incoming.getValidationCode())
                && (incoming.getScratchCodes() == null || incoming.getScratchCodes().isEmpty()
                        || Objects.equals(current.getScratchCodes(), incoming.getScratchCodes()))
                && Objects.equals(current.getRegistrationDate(), incoming.getRegistrationDate())
                && Objects.equals(current.getSource(), incoming.getSource());
    }

    protected static boolean mfaTrustedDeviceMatches(
            final MfaTrustedDevice current,
            final MfaTrustedDevice incoming) {

        return current.getId() == incoming.getId()
                && Objects.equals(current.getName(), incoming.getName())
                && Objects.equals(current.getDeviceFingerprint(), incoming.getDeviceFingerprint())
                && (incoming.getRecordKey() == null || Objects.equals(current.getRecordKey(), incoming.getRecordKey()))
                && Objects.equals(current.getRecordDate(), incoming.getRecordDate())
                && Objects.equals(current.getExpirationDate(), incoming.getExpirationDate());
    }

    protected static boolean webAuthnDeviceCredentialMatches(
            final WebAuthnDeviceCredential current,
            final WebAuthnDeviceCredential incoming) {

        return Objects.equals(current.getIdentifier(), incoming.getIdentifier())
                && (incoming.getJson() == null || Objects.equals(current.getJson(), incoming.getJson()));
    }

    protected static boolean consentDecisionMatches(
            final WAConsentDecision current,
            final WAConsentDecision incoming) {

        return current.getId() == incoming.getId()
                && Objects.equals(current.getPrincipal(), incoming.getPrincipal())
                && Objects.equals(current.getService(), incoming.getService())
                && Objects.equals(current.getCreatedDate(), incoming.getCreatedDate())
                && Objects.equals(current.getOptions(), incoming.getOptions())
                && current.getReminder() == incoming.getReminder()
                && Objects.equals(current.getReminderTimeUnit(), incoming.getReminderTimeUnit())
                && (incoming.getAttributes() == null
                        || Objects.equals(current.getAttributes(), incoming.getAttributes()));
    }

    public AuthProfileLogic(
            final AuthProfileDataBinder binder,
            final AuthProfileDAO authProfileDAO,
            final EntityFactory entityFactory) {

        super(binder, authProfileDAO, entityFactory);
    }

    @PreAuthorize("hasRole('" + AMEntitlement.AUTH_PROFILE_LIST + "')")
    @Transactional(readOnly = true)
    public Page<AuthProfileTO> search(final String keyword, final Pageable pageable) {
        long count = authProfileDAO.countByOwnerLike(keyword);
        List<AuthProfileTO> result = authProfileDAO.findByOwnerLike(keyword, pageable).
                stream().map(binder::getAuthProfileTO).toList();
        return new SyncopePage<>(result, pageable, count);
    }

    @PreAuthorize("hasRole('" + AMEntitlement.AUTH_PROFILE_READ + "') ")
    @Transactional(readOnly = true)
    public AuthProfileTO read(final String key) {
        return authProfileDAO.findById(key).
                map(binder::getAuthProfileTO).
                orElseThrow(() -> new NotFoundException("AuthProfile " + key));
    }

    @PreAuthorize("isAuthenticated() and not(hasRole('" + IdRepoEntitlement.ANONYMOUS + "'))")
    @Transactional(readOnly = true)
    public AuthProfileTO selfRead() {
        return authProfileDAO.findByOwner(AuthContextUtils.getUsername()).
                map(binder::getAuthProfileTO).
                orElseThrow(() -> new NotFoundException("AuthProfile for " + AuthContextUtils.getUsername()));
    }

    @PreAuthorize("hasRole('" + AMEntitlement.AUTH_PROFILE_CREATE + "') ")
    public AuthProfileTO create(final AuthProfileTO authProfileTO) {
        return binder.getAuthProfileTO(authProfileDAO.save(binder.create(authProfileTO)));
    }

    protected void doUpdate(final AuthProfile authProfile, final AuthProfileTO authProfileTO) {
        binder.update(authProfile, authProfileTO);
        authProfileDAO.save(authProfile);
    }

    @PreAuthorize("hasRole('" + AMEntitlement.AUTH_PROFILE_UPDATE + "') ")
    public void update(final AuthProfileTO authProfileTO) {
        AuthProfile authProfile = authProfileDAO.findById(authProfileTO.getKey()).
                orElseThrow(() -> new NotFoundException("AuthProfile " + authProfileTO.getKey()));
        doUpdate(authProfile, authProfileTO);
    }

    @PreAuthorize("isAuthenticated() and not(hasRole('" + IdRepoEntitlement.ANONYMOUS + "'))")
    public void selfUpdate(final AuthProfileTO authProfileTO) {
        AuthProfile authProfile = authProfileDAO.findByOwner(AuthContextUtils.getUsername()).
                filter(p -> p.getKey().equals(authProfileTO.getKey()) && p.getOwner().equals(authProfileTO.getOwner())).
                orElseThrow(() -> new DelegatedAdministrationException(
                        SyncopeConstants.ROOT_REALM, AnyTypeKind.USER.name(), authProfileTO.getOwner()));

        if (!listMatches(
                authProfile.getImpersonationAccounts(), authProfileTO.getImpersonationAccounts(),
                Objects::equals)
                || !listMatches(
                        authProfile.getGoogleMfaAuthTokens(), authProfileTO.getGoogleMfaAuthTokens(),
                        AuthProfileLogic::googleMfaAuthTokenMatches)
                || !listMatches(
                        authProfile.getGoogleMfaAuthAccounts(), authProfileTO.getGoogleMfaAuthAccounts(),
                        AuthProfileLogic::googleMfaAuthAccountMatches)
                || !listMatches(
                        authProfile.getMfaTrustedDevices(), authProfileTO.getMfaTrustedDevices(),
                        AuthProfileLogic::mfaTrustedDeviceMatches)
                || !listMatches(
                        authProfile.getWebAuthnDeviceCredentials(),
                        authProfileTO.getWebAuthnDeviceCredentials(),
                        AuthProfileLogic::webAuthnDeviceCredentialMatches)
                || !isSubset(
                        authProfile.getConsentDecisions(), authProfileTO.getConsentDecisions(),
                        AuthProfileLogic::consentDecisionMatches)) {

            SyncopeClientException sce = SyncopeClientException.build(ClientExceptionType.InvalidRequest);
            sce.getElements().add("Self update can only remove existing consent decisions");
            throw sce;
        }

        doUpdate(authProfile, authProfileTO);
    }

    @PreAuthorize("hasRole('" + AMEntitlement.AUTH_PROFILE_DELETE + "') ")
    public void delete(final String key) {
        authProfileDAO.deleteById(key);
    }
}
