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
package org.apache.syncope.core.fluxnova.support;

import java.util.Objects;
import org.apache.syncope.core.fluxnova.api.DropdownValueProvider;
import org.finos.fluxnova.bpm.engine.impl.bpmn.parser.BpmnParse;
import org.finos.fluxnova.bpm.engine.impl.form.type.AbstractFormFieldType;
import org.finos.fluxnova.bpm.engine.impl.form.type.BooleanFormType;
import org.finos.fluxnova.bpm.engine.impl.form.type.FormTypes;
import org.finos.fluxnova.bpm.engine.impl.form.type.LongFormType;
import org.finos.fluxnova.bpm.engine.impl.form.type.StringFormType;
import org.finos.fluxnova.bpm.engine.impl.util.xml.Element;

/**
 * {@link FormTypes} registering the engine's built-in {@code string}, {@code boolean} and {@code long}
 * form field types - the {@link FormTypes} default constructor does not register any type, so they
 * would be rejected as unknown - plus the Syncope-specific {@code dropdown} and {@code password} types.
 * <p>
 * The {@code dropdown} type expects a single {@code value} child element, carrying the name of the
 * {@link DropdownValueProvider} bean to be used to populate the available values:
 * <pre>
 * &lt;camunda:formData&gt;
 *   &lt;camunda:formField id="group" label="Group" type="dropdown"&gt;
 *     &lt;camunda:value id="dropdownValueProvider" name="groupDropdownValueProvider"/&gt;
 *   &lt;/camunda:formField&gt;
 * &lt;/camunda:formData&gt;
 * </pre>
 */
public class SyncopeFormTypes extends FormTypes {

    public SyncopeFormTypes() {
        addFormType(new StringFormType());
        addFormType(new BooleanFormType());
        addFormType(new LongFormType());
    }

    @Override
    public AbstractFormFieldType parseFormPropertyType(final Element element, final BpmnParse bpmnParse) {
        String type = element.attribute("type");

        if (DropdownFormType.NAME.equals(type)) {
            String dropdownValueProvider = element.
                    elementsNS(BpmnParse.CAMUNDA_BPMN_EXTENSIONS_NS, "value").stream().
                    map(value -> value.attribute("name")).
                    filter(Objects::nonNull).
                    findFirst().
                    orElse(null);
            if (dropdownValueProvider == null) {
                bpmnParse.addError("A value with attribute 'name' is expected for form property type '"
                        + DropdownFormType.NAME + "'", element);
            }

            return new DropdownFormType(dropdownValueProvider);
        }

        if (PasswordFormType.NAME.equals(type)) {
            return new PasswordFormType();
        }

        return super.parseFormPropertyType(element, bpmnParse);
    }
}
