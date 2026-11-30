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
package org.apache.syncope.core.starter.hints;

import java.util.List;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;

/**
 * Registers the reflection hints needed to invoke the methods of the enums exchanged over REST.
 *
 * <p>
 * The JAX-RS layer converts the {@code @PathParam}/{@code @QueryParam} values of enum type (e.g.
 * {@code NetworkService.Type} in {@code /keymaster/networkServices/{type}}) by invoking the
 * {@code valueOf(String)} and {@code values()} methods of the enum reflectively; in a native image such
 * invocations fail unless the methods have been registered. Jackson may also need {@code valueOf} to
 * deserialize enums received in the payload.
 * </p>
 */
public class NativeEnumRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Packages holding the beans (and the enums nested in them) exchanged over REST.
     */
    private static final List<String> PACKAGES = List.of(
            "org.apache.syncope.common.lib",
            "org.apache.syncope.common.rest.api",
            "org.apache.syncope.common.keymaster",
            "org.apache.syncope.core.persistence.api.entity");

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        for (String packageName : PACKAGES) {
            // nested classes are included as well: model enums are usually nested in their parent bean
            // (e.g. {@code NetworkService.Type})
            for (String className : NativeClassNames.of(packageName, classLoader, true)) {
                try {
                    Class<?> type = Class.forName(className, false, classLoader);
                    if (type.isEnum()) {
                        hints.reflection().registerType(type, MemberCategory.INVOKE_DECLARED_METHODS);
                    }
                } catch (ClassNotFoundException e) {
                    throw new IllegalStateException("Could not load " + className, e);
                }
            }
        }
    }
}
