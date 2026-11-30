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
 * Registers the reflection hints needed by the JCache provider backed by Caffeine.
 *
 * <p>
 * Caffeine's JCache provider is configured through Typesafe Config: the bundled {@code reference.conf} names the
 * classes to be instantiated for several settings (store-by-value copier, executor, scheduler, listeners, ...), which
 * are then loaded reflectively. The defaults are applied to every cache, so the classes referenced by the default
 * configuration have to be registered for reflection even when the corresponding feature is disabled.
 * </p>
 */
public class NativeCaffeineRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Classes instantiated reflectively from Caffeine's default JCache configuration.
     */
    private static final List<String> REFLECTIVELY_CREATED = List.of(
            "com.github.benmanes.caffeine.jcache.configuration.CaffeineConfiguration",
            "com.github.benmanes.caffeine.jcache.copy.JavaSerializationCopier");

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        REFLECTIVELY_CREATED.forEach(type -> hints.reflection().registerTypeIfPresent(
                classLoader,
                type,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS));
    }
}
