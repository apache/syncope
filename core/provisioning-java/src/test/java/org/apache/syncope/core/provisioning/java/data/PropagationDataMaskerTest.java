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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.syncope.core.persistence.api.entity.task.PropagationData;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.serialization.POJOHelper;
import org.identityconnectors.common.security.SecurityUtil;
import org.identityconnectors.framework.common.objects.AttributeUtil;
import org.identityconnectors.framework.common.objects.OperationalAttributes;
import org.junit.jupiter.api.Test;

class PropagationDataMaskerTest {

    private static final String PROPAGATION_DATA = """
            {"attributes":[
              {"name":"__PASSWORD__","value":[
                {"readOnly":false,"disposed":false,"encryptedBytes":"m9nh2US0Sa6m+cXccCq0Xw==",
                 "base64SHA1Hash":"GFJ69qfjxEOdrmt+9q+0Cw2uz60="}]},
              {"name":"fullname","value":["fullname"]}],
             "attributeDeltas":[
              {"name":"__PASSWORD__","valuesToAdd":["Old-Secret-1!"],"valuesToRemove":null,
               "valuesToReplace":["New-Secret-2!"]}]}
            """;

    @Test
    void maskPropagationData() {
        String masked = PropagationDataMasker.mask(PROPAGATION_DATA);

        assertFalse(masked.contains("encryptedBytes"));
        assertFalse(masked.contains("base64SHA1Hash"));
        assertFalse(masked.contains("m9nh2US0Sa6m+cXccCq0Xw=="));
        assertFalse(masked.contains("Old-Secret-1!"));
        assertFalse(masked.contains("New-Secret-2!"));
        assertTrue(masked.contains("\"name\":\"__PASSWORD__\""));
        assertTrue(masked.contains("\"name\":\"fullname\""));
        assertTrue(masked.contains("\"valuesToRemove\":null"));
        assertTrue(masked.contains(AuditManager.MASKED_VALUE));

        assertEquals(masked, PropagationDataMasker.mask(masked));
    }

    @Test
    void maskedPropagationDataIsDeserializable() {
        PropagationData data = POJOHelper.deserialize(
                PropagationDataMasker.mask(PROPAGATION_DATA), PropagationData.class);

        assertNotNull(data);
        assertNotNull(data.getAttributeDeltas());
        assertNotNull(AttributeUtil.find(OperationalAttributes.PASSWORD_NAME, data.getAttributes()));
        assertEquals(AuditManager.MASKED_VALUE,
                SecurityUtil.decrypt(AttributeUtil.getPasswordValue(data.getAttributes())));
    }

    @Test
    void maskNonPasswordGuardedString() {
        String masked = PropagationDataMasker.mask("""
                {"attributes":[{"name":"customSecret","value":[
                  {"readOnly":false,"disposed":false,"encryptedBytes":"c2VjcmV0",
                   "base64SHA1Hash":"aGFzaA=="}]}]}
                """);

        assertFalse(masked.contains("encryptedBytes"));
        assertFalse(masked.contains("c2VjcmV0"));
        assertFalse(masked.contains("aGFzaA=="));
        assertTrue(masked.contains(AuditManager.MASKED_VALUE));
    }

    @Test
    void keepNullOrBlankPropagationData() {
        assertNull(PropagationDataMasker.mask(null));
        assertEquals(" ", PropagationDataMasker.mask(" "));
    }

    @Test
    void maskInvalidPropagationData() {
        assertNull(PropagationDataMasker.mask("not-json"));
    }
}
