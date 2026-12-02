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

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.lang3.StringUtils;
import org.apache.syncope.common.lib.types.CipherAlgorithm;
import org.apache.syncope.core.persistence.api.Encryptor;
import org.jasypt.commons.CommonUtils;
import org.jasypt.digest.StandardStringDigester;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCrypt;

public class DefaultEncryptor implements Encryptor {

    protected static final Logger LOG = LoggerFactory.getLogger(DefaultEncryptor.class);

    protected static final String GCM_PREFIX = "{SYNCOPE-AES-GCM}";

    protected static final String GCM_ALGORITHM = "AES/GCM/NoPadding";

    protected static final String LEGACY_ALGORITHM = "AES/ECB/PKCS5Padding";

    protected static final int GCM_SALT_LENGTH = 16;

    protected static final int GCM_IV_LENGTH = 12;

    protected static final int GCM_TAG_LENGTH = 128;

    protected static final int GCM_KEY_LENGTH = 256;

    protected static final int GCM_ITERATIONS = 65536;

    protected static final String KEY_FACTORY_ALGORITHM = "PBKDF2WithHmacSHA256";

    protected final SecurityProperties.DigesterProperties digesterProperties;

    protected final Map<CipherAlgorithm, StandardStringDigester> digesters = new ConcurrentHashMap<>();

    protected final Optional<SecretKeySpec> aesKeySpec;

    protected DefaultEncryptor(
            final String aesSecretKey,
            final boolean productionMode,
            final SecurityProperties.DigesterProperties digesterProperties) {

        this.digesterProperties = digesterProperties;

        SecretKeySpec sks = null;

        if (StringUtils.isNotBlank(aesSecretKey)) {
            String actualKey = aesSecretKey;

            if (!productionMode) {
                Integer pad = null;
                boolean truncate = false;
                if (actualKey.length() < 16) {
                    pad = 16 - actualKey.length();
                } else if (actualKey.length() > 16 && actualKey.length() < 24) {
                    pad = 24 - actualKey.length();
                } else if (actualKey.length() > 24 && actualKey.length() < 32) {
                    pad = 32 - actualKey.length();
                } else if (actualKey.length() > 32) {
                    truncate = true;
                }

                if (pad != null) {
                    StringBuilder actualKeyPadding = new StringBuilder(actualKey);
                    String randomChars = SecureRandomUtils.generateRandomPassword(pad);

                    actualKeyPadding.append(randomChars);
                    actualKey = actualKeyPadding.toString();
                    LOG.warn("The configured AES secret key is too short (< {}), padding with random chars",
                            actualKey.length());
                    LOG.debug("Using\nsecurity.aesSecretKey={}", actualKey);
                }
                if (truncate) {
                    actualKey = actualKey.substring(0, 32);
                    LOG.warn("The configured AES secret key is too long (> 32), truncating");
                    LOG.debug("Using\nsecurity.aesSecretKey={}", actualKey);
                }
            }

            try {
                sks = new SecretKeySpec(actualKey.getBytes(StandardCharsets.UTF_8), CipherAlgorithm.AES.getAlgorithm());
                LOG.debug("AES secret key of {} chars successfully configured", actualKey.length());
            } catch (Exception e) {
                LOG.error("Error during key specification", e);
            }
        }

        aesKeySpec = Optional.ofNullable(sks);
    }

    @Override
    public String encode(final String value, final CipherAlgorithm cipherAlgorithm)
            throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException,
            IllegalBlockSizeException, BadPaddingException {

        String encoded = null;

        if (value != null) {
            if (cipherAlgorithm == null || cipherAlgorithm == CipherAlgorithm.AES) {
                byte[] secretKey = aesKey().getEncoded();

                byte[] salt = SecureRandomUtils.generateRandomBytes(GCM_SALT_LENGTH);
                byte[] iv = SecureRandomUtils.generateRandomBytes(GCM_IV_LENGTH);

                Cipher cipher = Cipher.getInstance(GCM_ALGORITHM);
                try {
                    cipher.init(Cipher.ENCRYPT_MODE, deriveAesKey(secretKey, salt),
                            new GCMParameterSpec(GCM_TAG_LENGTH, iv));
                } catch (InvalidAlgorithmParameterException e) {
                    throw new InvalidKeyException("Invalid AES/GCM parameters", e);
                }

                byte[] ciphertext = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
                byte[] payload = ByteBuffer.allocate(salt.length + iv.length + ciphertext.length).
                        put(salt).put(iv).put(ciphertext).array();
                encoded = GCM_PREFIX + Base64.getEncoder().encodeToString(payload);
            } else if (cipherAlgorithm == CipherAlgorithm.BCRYPT) {
                encoded = BCrypt.hashpw(value, BCrypt.gensalt());
            } else {
                encoded = getDigester(cipherAlgorithm).digest(value);
            }
        }

        return encoded;
    }

    @Override
    public boolean verify(final String value, final CipherAlgorithm cipherAlgorithm, final String encoded) {
        boolean verified = false;

        try {
            if (value != null) {
                if (cipherAlgorithm == null || cipherAlgorithm == CipherAlgorithm.AES) {
                    String decoded = decode(encoded, CipherAlgorithm.AES);
                    verified = decoded != null && MessageDigest.isEqual(
                            decoded.getBytes(StandardCharsets.UTF_8),
                            value.getBytes(StandardCharsets.UTF_8));
                } else if (cipherAlgorithm == CipherAlgorithm.BCRYPT) {
                    verified = BCrypt.checkpw(value, encoded);
                } else {
                    verified = getDigester(cipherAlgorithm).matches(value, encoded);
                }
            }
        } catch (Exception e) {
            LOG.debug("Could not verify encoded value", e);
        }

        return verified;
    }

    @Override
    public String decode(final String encoded, final CipherAlgorithm cipherAlgorithm)
            throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException,
            IllegalBlockSizeException, BadPaddingException {

        String decoded = null;

        if (encoded != null && (cipherAlgorithm == null || cipherAlgorithm == CipherAlgorithm.AES)) {
            decoded = encoded.startsWith(GCM_PREFIX) ? decodeGCM(encoded) : decodeLegacy(encoded);
        }

        return decoded;
    }

    protected String decodeGCM(final String encoded)
            throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException,
            IllegalBlockSizeException, BadPaddingException {

        byte[] payload = Base64.getDecoder().decode(encoded.substring(GCM_PREFIX.length()));
        ByteBuffer buffer = ByteBuffer.wrap(payload);
        if (buffer.remaining() < GCM_SALT_LENGTH + GCM_IV_LENGTH + GCM_TAG_LENGTH / Byte.SIZE) {
            throw new BadPaddingException("Invalid AES/GCM payload");
        }

        byte[] salt = new byte[GCM_SALT_LENGTH];
        buffer.get(salt);
        byte[] iv = new byte[GCM_IV_LENGTH];
        buffer.get(iv);
        byte[] ciphertext = new byte[buffer.remaining()];
        buffer.get(ciphertext);

        Cipher cipher = Cipher.getInstance(GCM_ALGORITHM);
        try {
            cipher.init(Cipher.DECRYPT_MODE, deriveAesKey(aesKey().getEncoded(), salt),
                    new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        } catch (InvalidAlgorithmParameterException e) {
            throw new InvalidKeyException("Invalid AES/GCM parameters", e);
        }

        return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
    }

    protected String decodeLegacy(final String encoded)
            throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException,
            IllegalBlockSizeException, BadPaddingException {

        Cipher cipher = Cipher.getInstance(LEGACY_ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, aesKey());

        return new String(cipher.doFinal(Base64.getDecoder().decode(encoded)), StandardCharsets.UTF_8);
    }

    protected SecretKeySpec aesKey() throws InvalidKeyException {
        SecretKeySpec keySpec = aesKeySpec.orElseThrow(() -> new IllegalArgumentException("AES not configured"));
        int keyLength = keySpec.getEncoded().length;
        if (keyLength != 16 && keyLength != 24 && keyLength != 32) {
            throw new InvalidKeyException("Invalid AES key length: " + keyLength);
        }

        return keySpec;
    }

    protected SecretKey deriveAesKey(final byte[] secretKey, final byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(
                new String(secretKey, StandardCharsets.UTF_8).toCharArray(),
                salt,
                GCM_ITERATIONS,
                GCM_KEY_LENGTH);
        try {
            SecretKeyFactory keyFactory = SecretKeyFactory.getInstance(KEY_FACTORY_ALGORITHM);
            return new SecretKeySpec(keyFactory.generateSecret(spec).getEncoded(), CipherAlgorithm.AES.getAlgorithm());
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalArgumentException("Could not derive AES key", e);
        } finally {
            spec.clearPassword();
        }
    }

    protected StandardStringDigester getDigester(final CipherAlgorithm cipherAlgorithm) {
        return digesters.computeIfAbsent(cipherAlgorithm, k -> {
            StandardStringDigester digester = new StandardStringDigester();

            if (cipherAlgorithm.getAlgorithm().startsWith("S-")) {
                // Salted ...
                digester.setAlgorithm(cipherAlgorithm.getAlgorithm().replaceFirst("S\\-", ""));
                digester.setIterations(digesterProperties.getSaltIterations());
                digester.setSaltSizeBytes(digesterProperties.getSaltSizeBytes());
                digester.setInvertPositionOfPlainSaltInEncryptionResults(
                        digesterProperties.isInvertPositionOfPlainSaltInEncryptionResults());
                digester.setInvertPositionOfSaltInMessageBeforeDigesting(
                        digesterProperties.isInvertPositionOfSaltInMessageBeforeDigesting());
                digester.setUseLenientSaltSizeCheck(digesterProperties.isUseLenientSaltSizeCheck());
            } else {
                // Not salted ...
                digester.setAlgorithm(cipherAlgorithm.getAlgorithm());
                digester.setIterations(1);
                digester.setSaltSizeBytes(0);
            }

            digester.setStringOutputType(CommonUtils.STRING_OUTPUT_TYPE_HEXADECIMAL);
            return digester;
        });
    }
}
