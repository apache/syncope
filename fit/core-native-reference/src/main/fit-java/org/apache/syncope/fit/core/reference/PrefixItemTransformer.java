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
package org.apache.syncope.fit.core.reference;

import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.apache.syncope.common.lib.to.EntityTO;
import org.apache.syncope.common.lib.to.Item;
import org.apache.syncope.common.lib.types.AttrSchemaType;
import org.apache.syncope.core.persistence.api.entity.Attributable;
import org.apache.syncope.core.persistence.api.entity.PlainAttrValue;
import org.apache.syncope.core.provisioning.api.MappingManager;
import org.apache.syncope.core.provisioning.api.data.ItemTransformer;

public class PrefixItemTransformer implements ItemTransformer {

    public static final String PREFIX = "PREFIX_";

    @Override
    public MappingManager.IntValues beforePropagation(
            final Item item,
            final Attributable attributable,
            final AttrSchemaType schemaType,
            final List<PlainAttrValue> values) {

        if (values == null || values.isEmpty() || values.getFirst().getStringValue() == null) {
            return new MappingManager.IntValues(schemaType, values);
        }

        values.getFirst().setStringValue(PREFIX + values.getFirst().getStringValue());

        return new MappingManager.IntValues(schemaType, values);
    }

    @Override
    public List<Object> beforePull(final Item item, final EntityTO entityTO, final List<Object> values) {
        if (values == null || values.isEmpty() || values.getFirst() == null) {
            return values;
        }

        List<Object> newValues = new ArrayList<>(values);
        newValues.set(0, StringUtils.substringAfter(values.getFirst().toString(), PREFIX));

        return newValues;
    }
}
