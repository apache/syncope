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

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.SecureRandomSpi;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.NamedParameterSpec;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.DecapsulateException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KEM;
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

    protected static final String ML_KEM_PREFIX = "{SYNCOPE-ML-KEM-768}";

    protected final SecurityProperties.DigesterProperties digesterProperties;

    protected final Map<CipherAlgorithm, StandardStringDigester> digesters = new ConcurrentHashMap<>();

    protected final Map<CipherAlgorithm, KeyPair> mlKemKeyPairs = new ConcurrentHashMap<>();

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
                // Assembling the payload with a stream avoids computing its size via arithmetic on
                // array lengths, which could otherwise overflow.
                ByteArrayOutputStream payload = new ByteArrayOutputStream();
                payload.writeBytes(salt);
                payload.writeBytes(iv);
                payload.writeBytes(ciphertext);
                encoded = GCM_PREFIX + Base64.getEncoder().encodeToString(payload.toByteArray());
            } else if (cipherAlgorithm == CipherAlgorithm.MLKEM) {
                encoded = encodeMlKem(value);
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
                if (cipherAlgorithm == CipherAlgorithm.MLKEM) {
                    String decoded = decode(encoded, CipherAlgorithm.MLKEM);
                    verified = decoded != null && MessageDigest.isEqual(
                            decoded.getBytes(StandardCharsets.UTF_8),
                            value.getBytes(StandardCharsets.UTF_8));
                } else if (cipherAlgorithm == null || cipherAlgorithm == CipherAlgorithm.AES) {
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

        if (encoded != null) {
            if (cipherAlgorithm == CipherAlgorithm.MLKEM) {
                decoded = decodeMlKem(encoded);
            } else if (cipherAlgorithm == null || cipherAlgorithm == CipherAlgorithm.AES) {
                decoded = encoded.startsWith(GCM_PREFIX) ? decodeGCM(encoded) : decodeLegacy(encoded);
            }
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

    protected String encodeMlKem(final String value)
            throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException,
            IllegalBlockSizeException, BadPaddingException {

        KEM kem = KEM.getInstance(CipherAlgorithm.MLKEM.getAlgorithm());
        KEM.Encapsulated encapsulated = kem.newEncapsulator(mlKemKeyPair().getPublic()).encapsulate();

        byte[] salt = SecureRandomUtils.generateRandomBytes(GCM_SALT_LENGTH);
        byte[] iv = SecureRandomUtils.generateRandomBytes(GCM_IV_LENGTH);

        Cipher cipher = Cipher.getInstance(GCM_ALGORITHM);
        try {
            cipher.init(Cipher.ENCRYPT_MODE, deriveAesKeyFromSharedSecret(encapsulated.key().getEncoded(), salt),
                    new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        } catch (InvalidAlgorithmParameterException e) {
            throw new InvalidKeyException("Invalid ML-KEM/AES/GCM parameters", e);
        }

        byte[] ciphertext = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        byte[] encapsulation = encapsulated.encapsulation();
        // Build the payload with a stream: no size needs to be computed from array lengths, so the
        // payload cannot be affected by an integer overflow.
        ByteArrayOutputStream payload = new ByteArrayOutputStream();
        payload.writeBytes(ByteBuffer.allocate(Integer.BYTES).putInt(encapsulation.length).array());
        payload.writeBytes(encapsulation);
        payload.writeBytes(salt);
        payload.writeBytes(iv);
        payload.writeBytes(ciphertext);

        return ML_KEM_PREFIX + Base64.getEncoder().encodeToString(payload.toByteArray());
    }

    protected String decodeMlKem(final String encoded)
            throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException,
            IllegalBlockSizeException, BadPaddingException {

        if (!encoded.startsWith(ML_KEM_PREFIX)) {
            throw new BadPaddingException("Invalid ML-KEM payload");
        }

        byte[] payload = Base64.getDecoder().decode(encoded.substring(ML_KEM_PREFIX.length()));
        ByteBuffer buffer = ByteBuffer.wrap(payload);
        int minimum = GCM_SALT_LENGTH + GCM_IV_LENGTH + GCM_TAG_LENGTH / Byte.SIZE;
        if (buffer.remaining() < Integer.BYTES + minimum) {
            throw new BadPaddingException("Invalid ML-KEM payload");
        }

        int encapsulationLength = buffer.getInt();
        if (encapsulationLength <= 0 || encapsulationLength > buffer.remaining() - minimum) {
            throw new BadPaddingException("Invalid ML-KEM payload");
        }
        byte[] encapsulation = new byte[encapsulationLength];
        buffer.get(encapsulation);

        byte[] salt = new byte[GCM_SALT_LENGTH];
        buffer.get(salt);
        byte[] iv = new byte[GCM_IV_LENGTH];
        buffer.get(iv);
        byte[] ciphertext = new byte[buffer.remaining()];
        buffer.get(ciphertext);

        SecretKey sharedSecret;
        try {
            sharedSecret = KEM.getInstance(CipherAlgorithm.MLKEM.getAlgorithm()).
                    newDecapsulator(mlKemKeyPair().getPrivate()).decapsulate(encapsulation);
        } catch (DecapsulateException e) {
            throw new InvalidKeyException("Could not decapsulate ML-KEM payload", e);
        }

        Cipher cipher = Cipher.getInstance(GCM_ALGORITHM);
        try {
            cipher.init(Cipher.DECRYPT_MODE, deriveAesKeyFromSharedSecret(sharedSecret.getEncoded(), salt),
                    new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        } catch (InvalidAlgorithmParameterException e) {
            throw new InvalidKeyException("Invalid ML-KEM/AES/GCM parameters", e);
        }

        return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
    }

    protected KeyPair mlKemKeyPair() throws NoSuchAlgorithmException, InvalidKeyException {
        KeyPair keyPair = mlKemKeyPairs.get(CipherAlgorithm.MLKEM);
        if (keyPair == null) {
            synchronized (mlKemKeyPairs) {
                keyPair = mlKemKeyPairs.get(CipherAlgorithm.MLKEM);
                if (keyPair == null) {
                    KeyPairGenerator generator = KeyPairGenerator.getInstance(CipherAlgorithm.MLKEM.getAlgorithm());
                    try {
                        generator.initialize(
                                new NamedParameterSpec(CipherAlgorithm.MLKEM.getAlgorithm()),
                                new DeterministicSecureRandom(aesKey().getEncoded()));
                    } catch (InvalidAlgorithmParameterException e) {
                        throw new InvalidKeyException("Invalid ML-KEM parameters", e);
                    }
                    keyPair = generator.generateKeyPair();
                    mlKemKeyPairs.put(CipherAlgorithm.MLKEM, keyPair);
                }
            }
        }

        return keyPair;
    }

    protected SecretKeySpec aesKey() throws InvalidKeyException {
        SecretKeySpec keySpec = aesKeySpec.orElseThrow(() -> new IllegalArgumentException("AES not configured"));
        int keyLength = keySpec.getEncoded().length;
        if (keyLength != 16 && keyLength != 24 && keyLength != 32) {
            throw new InvalidKeyException("Invalid AES key length: " + keyLength);
        }

        return keySpec;
    }

    protected SecretKey deriveAesKeyFromSharedSecret(final byte[] sharedSecret, final byte[] salt) {
        // KEM shared secrets are arbitrary bytes: Base64-encoding them preserves all the entropy when
        // feeding PBKDF2, which otherwise operates on char[] and would corrupt non-UTF-8 sequences.
        return deriveAesKey(Base64.getEncoder().encode(sharedSecret), salt);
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

    private static final class DeterministicSecureRandom extends SecureRandom {

        private static final long serialVersionUID = 1L;

        private DeterministicSecureRandom(final byte[] seed) {
            super(new DeterministicRandomSpi(seed), null);
        }
    }

    private static final class DeterministicRandomSpi extends SecureRandomSpi {

        private static final long serialVersionUID = 1L;

        private static final int BLOCK_SIZE = 32;

        private final byte[] seed;

        private long counter;

        private byte[] block = new byte[BLOCK_SIZE];

        private int offset = BLOCK_SIZE;

        private DeterministicRandomSpi(final byte[] seed) {
            this.seed = seed.clone();
        }

        @Override
        protected void engineSetSeed(final byte[] seed) {
            // The seed is immutable: it is derived from the configured AES secret key.
        }

        @Override
        protected void engineNextBytes(final byte[] bytes) {
            int written = 0;
            while (written < bytes.length) {
                if (offset == block.length) {
                    block = block(counter++);
                    offset = 0;
                }

                int toCopy = Math.min(bytes.length - written, block.length - offset);
                System.arraycopy(block, offset, bytes, written, toCopy);
                offset += toCopy;
                written += toCopy;
            }
        }

        @Override
        protected byte[] engineGenerateSeed(final int numBytes) {
            byte[] generated = new byte[numBytes];
            engineNextBytes(generated);
            return generated;
        }

        private byte[] block(final long index) {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                digest.update(seed);
                digest.update(ByteBuffer.allocate(Long.BYTES).putLong(index).array());
                return digest.digest();
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("SHA-256 not available", e);
            }
        }
    }
}
