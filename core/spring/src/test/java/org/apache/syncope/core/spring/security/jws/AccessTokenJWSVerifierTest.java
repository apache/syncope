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
package org.apache.syncope.core.spring.security.jws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.util.Base64URL;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.NamedParameterSpec;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class AccessTokenJWSVerifierTest {

    private static final String HMAC_KEY =
            "0123456789012345678901234567890123456789012345678901234567890123456789";

    private static final byte[] PAYLOAD = "payload".getBytes(StandardCharsets.UTF_8);

    private static String keyPair() throws Exception {
        return keyPair("RSA");
    }

    private static String keyPair(final String algorithm) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance(algorithm);
        if ("RSA".equals(algorithm)) {
            generator.initialize(2048);
        } else {
            generator.initialize(new NamedParameterSpec(algorithm));
        }
        KeyPair keyPair = generator.generateKeyPair();

        return Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded())
                + ':' + Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
    }

    @Test
    void verifyHmacSignature() throws Exception {
        AccessTokenJWSSigner signer = new AccessTokenJWSSigner(JWSAlgorithm.HS512, HMAC_KEY);
        AccessTokenJWSVerifier verifier = new AccessTokenJWSVerifier(JWSAlgorithm.HS512, HMAC_KEY);

        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);
        Base64URL signature = signer.sign(header, PAYLOAD);

        assertTrue(verifier.supportedJWSAlgorithms().contains(JWSAlgorithm.HS512));
        assertNotNull(verifier.getJCAContext());
        assertTrue(verifier.verify(header, PAYLOAD, signature));
        assertFalse(verifier.verify(header, "other".getBytes(StandardCharsets.UTF_8), signature));
    }

    @Test
    void rejectSignatureFromDifferentKey() throws Exception {
        AccessTokenJWSSigner signer = new AccessTokenJWSSigner(
                JWSAlgorithm.HS512, HMAC_KEY + "different");
        AccessTokenJWSVerifier verifier = new AccessTokenJWSVerifier(JWSAlgorithm.HS512, HMAC_KEY);

        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);
        Base64URL signature = signer.sign(header, PAYLOAD);

        assertFalse(verifier.verify(header, PAYLOAD, signature));
    }

    @Test
    void verifyRsaSignature() throws Exception {
        String keys = keyPair();
        AccessTokenJWSSigner signer = new AccessTokenJWSSigner(JWSAlgorithm.RS256, keys);
        AccessTokenJWSVerifier verifier = new AccessTokenJWSVerifier(JWSAlgorithm.RS256, keys);

        JWSHeader header = new JWSHeader(JWSAlgorithm.RS256);
        Base64URL signature = signer.sign(header, PAYLOAD);

        assertTrue(verifier.verify(header, PAYLOAD, signature));
    }

    @Test
    void verifyMlDsaSignature() throws Exception {
        JWSAlgorithm algorithm = new JWSAlgorithm("ML-DSA-65");
        String keys = keyPair(algorithm.getName());
        AccessTokenJWSSigner signer = new AccessTokenJWSSigner(algorithm, keys);
        AccessTokenJWSVerifier verifier = new AccessTokenJWSVerifier(algorithm, keys);

        JWSHeader header = new JWSHeader(algorithm);
        Base64URL signature = signer.sign(header, PAYLOAD);

        assertTrue(verifier.supportedJWSAlgorithms().contains(algorithm));
        assertNotNull(verifier.getJCAContext());
        assertTrue(verifier.verify(header, PAYLOAD, signature));
        assertFalse(verifier.verify(header, "other".getBytes(StandardCharsets.UTF_8), signature));
    }

    @Test
    void verifyMlDsaSignedJwt() throws Exception {
        JWSAlgorithm algorithm = new JWSAlgorithm("ML-DSA-65");
        String keys = keyPair(algorithm.getName());

        SignedJWT jwt = new SignedJWT(
                new JWSHeader(algorithm),
                new JWTClaimsSet.Builder().subject("subject").build());
        jwt.sign(new AccessTokenJWSSigner(algorithm, keys));

        SignedJWT parsed = SignedJWT.parse(jwt.serialize());
        assertTrue(parsed.verify(new AccessTokenJWSVerifier(algorithm, keys)));
    }

    @Test
    void mlDsaRequiresKeyPair() {
        JWSAlgorithm algorithm = new JWSAlgorithm("ML-DSA-65");
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> new AccessTokenJWSVerifier(algorithm, HMAC_KEY));
        assertEquals("A key pair is required, in the 'private:public' format", ex.getMessage());
    }

    @Test
    void rsaRequiresKeyPair() throws Exception {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> new AccessTokenJWSVerifier(JWSAlgorithm.RS256, HMAC_KEY));
        assertEquals("A key pair is required, in the 'private:public' format", ex.getMessage());
    }

    @Test
    void unsupportedAlgorithm() throws Exception {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> new AccessTokenJWSVerifier(JWSAlgorithm.ES256, HMAC_KEY));
        assertEquals("Unsupported JWS algorithm: ES256", ex.getMessage());
    }
}
