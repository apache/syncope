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

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.jca.JCAContext;
import com.nimbusds.jose.util.Base64URL;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public class MLDSASigner implements JWSSigner {

    private final JWSAlgorithm jwsAlgorithm;

    private final PrivateKey privateKey;

    private final JCAContext jcaContext = new JCAContext();

    public MLDSASigner(final JWSAlgorithm jwsAlgorithm, final String jwsKey)
            throws NoSuchAlgorithmException, InvalidKeySpecException {

        this.jwsAlgorithm = jwsAlgorithm;

        if (jwsKey.indexOf(':') == -1) {
            throw new IllegalArgumentException("A key pair is required, in the 'private:public' format");
        }

        KeyFactory kf = KeyFactory.getInstance(jwsAlgorithm.getName());
        privateKey = kf.generatePrivate(new PKCS8EncodedKeySpec(
                Base64.getDecoder().decode(StringUtils.substringBefore(jwsKey, ":").getBytes())));
    }

    @Override
    public Set<JWSAlgorithm> supportedJWSAlgorithms() {
        return Set.of(jwsAlgorithm);
    }

    @Override
    public JCAContext getJCAContext() {
        return jcaContext;
    }

    @Override
    public Base64URL sign(final JWSHeader header, final byte[] signingInput) throws JOSEException {
        try {
            Signature signature = jcaContext.getProvider() == null
                    ? Signature.getInstance(jwsAlgorithm.getName())
                    : Signature.getInstance(jwsAlgorithm.getName(), jcaContext.getProvider());
            signature.initSign(privateKey);
            signature.update(signingInput);
            return Base64URL.encode(signature.sign());
        } catch (GeneralSecurityException e) {
            throw new JOSEException("Could not sign JWS object", e);
        }
    }
}
