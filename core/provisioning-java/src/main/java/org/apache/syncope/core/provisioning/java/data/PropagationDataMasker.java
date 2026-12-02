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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.syncope.common.lib.jackson.SyncopeJsonMapper;
import org.apache.syncope.common.lib.to.PropagationTaskTO;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.identityconnectors.framework.common.objects.OperationalAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Masks sensitive values in the JSON serialization of a {@code PropagationData} instance, so that the encrypted
 * password payload is never returned through {@link PropagationTaskTO#getPropagationData()}.
 */
final class PropagationDataMasker {

    private static final Logger LOG = LoggerFactory.getLogger(PropagationDataMasker.class);

    private static final String ENCRYPTED_BYTES = "encryptedBytes";

    private static final String BASE64_SHA1_HASH = "base64SHA1Hash";

    private static final JsonMapper MAPPER = new SyncopeJsonMapper();

    static String mask(final String propagationData) {
        if (propagationData == null || propagationData.isBlank()) {
            return propagationData;
        }

        try {
            JsonNode root = MAPPER.readTree(propagationData);
            if (root == null) {
                return null;
            }

            maskSensitive(root);
            return MAPPER.writeValueAsString(root);
        } catch (Exception e) {
            LOG.error("Could not mask propagation data", e);
            return null;
        }
    }

    private static void maskSensitive(final JsonNode node) {
        if (node.isObject()) {
            ObjectNode object = (ObjectNode) node;
            List<String> maskedFields = new ArrayList<>();
            boolean passwordAttribute = OperationalAttributes.PASSWORD_NAME.equals(object.path("name").asText(null));

            for (Map.Entry<String, JsonNode> field : object.properties()) {
                if (isGuarded(field.getValue())) {
                    maskedFields.add(field.getKey());
                } else if (passwordAttribute && isValueField(field.getKey())) {
                    maskValues(object, field.getKey(), field.getValue());
                } else {
                    maskSensitive(field.getValue());
                }
            }

            maskedFields.forEach(name -> object.put(name, AuditManager.MASKED_VALUE));
        } else if (node.isArray()) {
            ArrayNode array = (ArrayNode) node;
            for (int i = 0; i < array.size(); i++) {
                if (isGuarded(array.get(i))) {
                    array.set(i, JsonNodeFactory.instance.textNode(AuditManager.MASKED_VALUE));
                } else {
                    maskSensitive(array.get(i));
                }
            }
        }
    }

    private static boolean isGuarded(final JsonNode node) {
        return node.isObject() && (node.has(ENCRYPTED_BYTES) || node.has(BASE64_SHA1_HASH));
    }

    private static boolean isValueField(final String name) {
        return "value".equals(name) || name.startsWith("valuesTo");
    }

    private static void maskValues(final ObjectNode object, final String name, final JsonNode value) {
        if (value == null || value.isNull()) {
            return;
        }

        if (value.isArray()) {
            ArrayNode masked = object.putArray(name);
            value.forEach(child -> masked.add(
                    child.isNull() ? child : JsonNodeFactory.instance.textNode(AuditManager.MASKED_VALUE)));
        } else {
            object.put(name, AuditManager.MASKED_VALUE);
        }
    }

    private PropagationDataMasker() {
    }
}
