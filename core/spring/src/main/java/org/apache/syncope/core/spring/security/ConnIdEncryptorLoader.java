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
package org.apache.syncope.core.spring.security;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.apache.commons.lang3.StringUtils;
import org.apache.syncope.core.persistence.api.SyncopeCoreLoader;
import org.identityconnectors.common.security.EncryptorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;

/**
 * Configures the ConnId {@link org.identityconnectors.common.security.EncryptorFactory#getConfiguredEncryptor()}
 * with the key provided by {@code security.connIdEncKey}, before any domain is loaded.
 */
public class ConnIdEncryptorLoader implements SyncopeCoreLoader {

    private static final Logger LOG = LoggerFactory.getLogger(ConnIdEncryptorLoader.class);

    private static final int KEY_LENGTH = 32;

    /**
     * The ConnId configured encryptor is cached by {@link EncryptorFactory} and cannot be reset: as the JVM can host
     * more than one application context (e.g. during tests), keep track of the key actually applied to detect
     * mismatching configurations.
     */
    private static String APPLIED_KEY;

    protected final SecurityProperties securityProperties;

    protected final DefaultCredentialChecker credentialChecker;

    public ConnIdEncryptorLoader(
            final SecurityProperties securityProperties, final DefaultCredentialChecker credentialChecker) {

        this.securityProperties = securityProperties;
        this.credentialChecker = credentialChecker;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    protected String resolveKey() {
        String key = securityProperties.getConnIdEncKey();
        if (StringUtils.isBlank(key)) {
            if (securityProperties.isProductionMode()) {
                throw new IllegalStateException("security.connIdEncKey must be configured");
            }
        }

        byte[] rawKey = key.getBytes(StandardCharsets.UTF_8);
        if (rawKey.length != KEY_LENGTH) {
            throw new IllegalStateException("The ConnId encryption key must be exactly " + KEY_LENGTH + " characters");
        }

        return Base64.getEncoder().encodeToString(rawKey);
    }

    @Override
    public void load() {
        credentialChecker.checkIsDefaultConnIdEncKeyInUse();

        String encodedKey = resolveKey();

        synchronized (ConnIdEncryptorLoader.class) {
            if (APPLIED_KEY != null && !encodedKey.equals(APPLIED_KEY)) {
                throw new IllegalStateException(
                        "The ConnId encryptor was already initialized with a different key in this JVM");
            }

            try {
                System.setProperty(EncryptorFactory.CONFIGURED_KEY_PROPERTY, encodedKey);
                // fail fast in case the key is not valid, and make ConnId cache the configured encryptor
                EncryptorFactory.getInstance().getConfiguredEncryptor();
            } finally {
                // once cached by ConnId, the key is no longer needed in the system properties
                System.clearProperty(EncryptorFactory.CONFIGURED_KEY_PROPERTY);
            }

            APPLIED_KEY = encodedKey;
        }

        LOG.info("ConnId configured encryptor initialized");
    }
}
