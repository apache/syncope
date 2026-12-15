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

import java.util.Optional;
import org.apache.syncope.core.fluxnova.api.DropdownValueProvider;
import org.finos.fluxnova.bpm.engine.impl.form.type.AbstractFormFieldType;
import org.finos.fluxnova.bpm.engine.variable.value.TypedValue;

/**
 * Extension to predefined Fluxnova form types relying on the provided
 * {@link DropdownValueProvider} bean to populate values.
 */
public class DropdownFormType extends AbstractFormFieldType {

    public static final String NAME = "dropdown";

    private static final long serialVersionUID = -3549337216346168946L;

    protected final String dropdownValueProvider;

    public DropdownFormType(final String dropdownValueProvider) {
        this.dropdownValueProvider = dropdownValueProvider;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public Object getInformation(final String key) {
        if (DropdownValueProvider.NAME.equals(key)) {
            return dropdownValueProvider;
        }
        return null;
    }

    @Override
    public TypedValue convertToFormValue(final TypedValue propertyValue) {
        return propertyValue;
    }

    @Override
    public TypedValue convertToModelValue(final TypedValue propertyValue) {
        return propertyValue;
    }

    /**
     * Converts a form value to the corresponding model value.
     *
     * @param propertyValue the form value
     * @return the model value
     * @deprecated the Fluxnova engine keeps this legacy method as an abstract API; use the
     *     {@code TypedValue} based {@link #convertToModelValue(TypedValue)} instead.
     */
    @Deprecated
    @Override
    public Object convertFormValueToModelValue(final Object propertyValue) {
        return propertyValue;
    }

    /**
     * Converts a model value to the corresponding form value.
     *
     * @param modelValue the model value
     * @return the form value
     * @deprecated the Fluxnova engine keeps this legacy method as an abstract API; use the
     *     {@code TypedValue} based {@link #convertToFormValue(TypedValue)} instead.
     */
    @Deprecated
    @Override
    public String convertModelValueToFormValue(final Object modelValue) {
        return Optional.ofNullable(modelValue).map(Object::toString).orElse(null);
    }
}
