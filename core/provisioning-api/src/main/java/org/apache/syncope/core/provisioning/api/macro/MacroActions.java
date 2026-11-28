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
package org.apache.syncope.core.provisioning.api.macro;

import jakarta.validation.ValidationException;
import java.io.Serializable;
import java.util.Map;
import java.util.Optional;
import org.apache.syncope.common.lib.command.CommandArgs;
import org.apache.syncope.common.lib.form.SyncopeForm;
import org.apache.syncope.core.provisioning.api.macro.Command.Result;

/**
 * Interface for actions to be performed during macro execution.
 */
public interface MacroActions {

    default Optional<String> getDefaultValue(final String formProperty) {
        return Optional.empty();
    }

    default Map<String, String> getDropdownValues(final String formProperty) {
        return Map.of();
    }

    default void validate(final SyncopeForm form, final Map<String, Object> vars) throws ValidationException {
        // does nothing by default
    }

    default void beforeAll(final Map<String, Serializable> ctx) {
        // does nothing by default
    }

    default void beforeCommand(final Command<CommandArgs> command, final CommandArgs args) {
        // does nothing by default
    }

    default void afterCommand(final Command<CommandArgs> command, final CommandArgs args, final Result result) {
        // does nothing by default
    }

    default StringBuilder afterAll(final Map<String, Serializable> ctx, final StringBuilder output) {
        return output;
    }
}
