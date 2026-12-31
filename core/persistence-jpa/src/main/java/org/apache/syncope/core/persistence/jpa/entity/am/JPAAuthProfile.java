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
package org.apache.syncope.core.persistence.jpa.entity.am;

import com.fasterxml.jackson.core.type.TypeReference;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.apache.syncope.common.lib.types.CipherAlgorithm;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthAccount;
import org.apache.syncope.common.lib.wa.GoogleMfaAuthToken;
import org.apache.syncope.common.lib.wa.ImpersonationAccount;
import org.apache.syncope.common.lib.wa.MfaTrustedDevice;
import org.apache.syncope.common.lib.wa.WAConsentDecision;
import org.apache.syncope.common.lib.wa.WebAuthnDeviceCredential;
import org.apache.syncope.core.persistence.api.ApplicationContextProvider;
import org.apache.syncope.core.persistence.api.Encryptor;
import org.apache.syncope.core.persistence.api.EncryptorManager;
import org.apache.syncope.core.persistence.api.entity.am.AuthProfile;
import org.apache.syncope.core.persistence.jpa.entity.AbstractGeneratedKeyEntity;
import org.apache.syncope.core.provisioning.api.serialization.POJOHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Entity
@Table(name = JPAAuthProfile.TABLE, uniqueConstraints =
        @UniqueConstraint(columnNames = { "owner" }))
public class JPAAuthProfile extends AbstractGeneratedKeyEntity implements AuthProfile {

    private static final long serialVersionUID = 57352617217394093L;

    public static final String TABLE = "AuthProfile";

    protected static final Logger LOG = LoggerFactory.getLogger(JPAAuthProfile.class);

    protected static final TypeReference<List<GoogleMfaAuthToken>> GOOGLE_MFA_TOKENS_TYPEREF =
            new TypeReference<List<GoogleMfaAuthToken>>() {
    };

    protected static final TypeReference<List<GoogleMfaAuthAccount>> GOOGLE_MFA_ACCOUNTS_TYPEREF =
            new TypeReference<List<GoogleMfaAuthAccount>>() {
    };

    protected static final TypeReference<List<MfaTrustedDevice>> MFA_TRUSTED_DEVICE_TYPEREF =
            new TypeReference<List<MfaTrustedDevice>>() {
    };

    protected static final TypeReference<List<ImpersonationAccount>> IMPERSONATION_TYPEREF =
            new TypeReference<List<ImpersonationAccount>>() {
    };

    protected static final TypeReference<List<WebAuthnDeviceCredential>> WEBAUTHN_TYPEREF =
            new TypeReference<List<WebAuthnDeviceCredential>>() {
    };

    protected static final TypeReference<List<WAConsentDecision>> WA_CONSENT_DECISION_TYPEREF =
            new TypeReference<List<WAConsentDecision>>() {
    };

    @Column(nullable = false)
    private String owner;

    @Lob
    private String impersonationAccounts;

    @Lob
    private String googleMfaAuthAccounts;

    @Lob
    private String googleMfaAuthTokens;

    @Lob
    private String mfaTrustedDevices;

    @Lob
    private String webAuthnDeviceCredentials;

    @Lob
    private String waConsentDecisions;

    protected Encryptor encryptor() {
        return ApplicationContextProvider.getApplicationContext().getBean(EncryptorManager.class).getInstance();
    }

    protected String encode(final List<?> value) {
        if (value == null) {
            return null;
        }

        try {
            return encryptor().encode(POJOHelper.serialize(value), CipherAlgorithm.AES);
        } catch (Exception e) {
            LOG.error("Could not encrypt AuthProfile data", e);
            throw new IllegalStateException("Could not encrypt AuthProfile data", e);
        }
    }

    protected <T> List<T> decode(final String value, final TypeReference<List<T>> typeReference) {
        if (value == null) {
            return new ArrayList<>(0);
        }

        try {
            String json = value.trim().startsWith("[")
                    ? value
                    : encryptor().decode(value, CipherAlgorithm.AES);
            return Optional.ofNullable(json).
                    map(v -> POJOHelper.deserialize(v, typeReference)).
                    orElseGet(() -> new ArrayList<>(0));
        } catch (Exception e) {
            LOG.error("Could not decrypt AuthProfile data", e);
            return new ArrayList<>(0);
        }
    }

    @Override
    public String getOwner() {
        return owner;
    }

    @Override
    public void setOwner(final String owner) {
        this.owner = owner;
    }

    @Override
    public List<GoogleMfaAuthToken> getGoogleMfaAuthTokens() {
        return decode(googleMfaAuthTokens, GOOGLE_MFA_TOKENS_TYPEREF);
    }

    @Override
    public void setGoogleMfaAuthTokens(final List<GoogleMfaAuthToken> tokens) {
        googleMfaAuthTokens = encode(tokens);
    }

    @Override
    public List<GoogleMfaAuthAccount> getGoogleMfaAuthAccounts() {
        return decode(googleMfaAuthAccounts, GOOGLE_MFA_ACCOUNTS_TYPEREF);
    }

    @Override
    public void setGoogleMfaAuthAccounts(final List<GoogleMfaAuthAccount> accounts) {
        googleMfaAuthAccounts = encode(accounts);
    }

    @Override
    public List<MfaTrustedDevice> getMfaTrustedDevices() {
        return decode(mfaTrustedDevices, MFA_TRUSTED_DEVICE_TYPEREF);
    }

    @Override
    public void setMfaTrustedDevices(final List<MfaTrustedDevice> devices) {
        mfaTrustedDevices = encode(devices);
    }

    @Override
    public List<ImpersonationAccount> getImpersonationAccounts() {
        return decode(impersonationAccounts, IMPERSONATION_TYPEREF);
    }

    @Override
    public void setImpersonationAccounts(final List<ImpersonationAccount> accounts) {
        impersonationAccounts = encode(accounts);
    }

    @Override
    public List<WebAuthnDeviceCredential> getWebAuthnDeviceCredentials() {
        return decode(webAuthnDeviceCredentials, WEBAUTHN_TYPEREF);
    }

    @Override
    public void setWebAuthnDeviceCredentials(final List<WebAuthnDeviceCredential> credentials) {
        webAuthnDeviceCredentials = encode(credentials);
    }

    @Override
    public List<WAConsentDecision> getConsentDecisions() {
        return decode(waConsentDecisions, WA_CONSENT_DECISION_TYPEREF);
    }

    @Override
    public void setConsentDecisions(final List<WAConsentDecision> consentDecisions) {
        waConsentDecisions = encode(consentDecisions);
    }
}
