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
package org.apache.syncope.core.persistence.neo4j.converters;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.apache.syncope.common.lib.types.CipherAlgorithm;
import org.apache.syncope.core.persistence.api.ApplicationContextProvider;
import org.apache.syncope.core.persistence.api.Encryptor;
import org.apache.syncope.core.persistence.api.EncryptorManager;
import org.apache.syncope.core.provisioning.api.serialization.POJOHelper;
import org.neo4j.driver.Value;
import org.neo4j.driver.Values;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

abstract class EncryptedSerializableListConverter<T extends Serializable> extends SerializableListConverter<T> {

    protected static final Logger LOG = LoggerFactory.getLogger(EncryptedSerializableListConverter.class);

    protected Encryptor encryptor() {
        return ApplicationContextProvider.getApplicationContext().getBean(EncryptorManager.class).getInstance();
    }

    @Override
    public Value write(final List<T> source) {
        if (source == null) {
            return Values.value(List.of());
        }

        try {
            return Values.value(encryptor().encode(POJOHelper.serialize(source), CipherAlgorithm.AES));
        } catch (Exception e) {
            LOG.error("Could not encrypt AuthProfile data", e);
            throw new IllegalStateException("Could not encrypt AuthProfile data", e);
        }
    }

    @Override
    public List<T> read(final Value source) {
        if (source == null || source.isNull()) {
            return new ArrayList<>(0);
        }

        try {
            String value = source.asString();
            String json = value.trim().startsWith("[")
                    ? value
                    : encryptor().decode(value, CipherAlgorithm.AES);
            return Optional.ofNullable(json).
                    map(data -> POJOHelper.deserialize(data, typeRef())).
                    orElseGet(() -> new ArrayList<>(0));
        } catch (Exception e) {
            LOG.error("Could not decrypt AuthProfile data", e);
            return new ArrayList<>(0);
        }
    }
}
