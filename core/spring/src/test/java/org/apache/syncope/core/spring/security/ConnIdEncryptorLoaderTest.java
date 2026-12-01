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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

public class ConnIdEncryptorLoaderTest {

    private static final String KEY = "0123456789abcdef0123456789abcdef";

    private static String encoded(final String key) {
        return Base64.getEncoder().encodeToString(key.getBytes(StandardCharsets.UTF_8));
    }

    private static ConnIdEncryptorLoader loader(
            final String connIdEncKey, final String aesSecretKey, final boolean productionMode) throws IOException {

        SecurityProperties props = new SecurityProperties();
        props.setConnIdEncKey(connIdEncKey);
        props.setAesSecretKey(aesSecretKey);
        props.setProductionMode(productionMode);

        return new ConnIdEncryptorLoader(props, new DefaultCredentialChecker("", "", "", "", "", false));
    }

    @Test
    public void blankInProductionMode() throws IOException {
        assertThrows(IllegalStateException.class, () -> loader(null, KEY, true).resolveKey());
    }

    @Test
    public void wrongLength() throws IOException {
        assertThrows(IllegalStateException.class, () -> loader("short", KEY, false).resolveKey());
    }

    @Test
    public void valid() throws IOException {
        assertEquals(encoded(KEY), loader(KEY, null, true).resolveKey());
    }
}
