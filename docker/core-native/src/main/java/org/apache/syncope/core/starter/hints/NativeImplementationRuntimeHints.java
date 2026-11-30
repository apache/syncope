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

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Stream;
import org.apache.syncope.common.lib.types.IdMImplementationType;
import org.apache.syncope.common.lib.types.IdRepoImplementationType;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.util.ClassUtils;

/**
 * Registers the implementation type interfaces and their implementations for reflection.
 *
 * <p>
 * Syncope resolves the interfaces implemented by the configured implementations by name, through
 * {@code ClassUtils.resolveClassName(...)} on the class names stored in {@link IdRepoImplementationType} and
 * {@link IdMImplementationType}; the concrete implementations are discovered by
 * {@code ClassPathScanImplementationLookup} and instantiated via {@code Class#getDeclaredConstructor()}. In a native
 * image, those classes are not reachable unless explicitly registered, making the lookup fail with
 * {@code ClassNotFoundException} while loading the default content and the instantiation fail with
 * {@code MissingReflectionRegistrationError}.
 * </p>
 * <p>
 * The very same classpath scan performed at runtime is run here, at image build time, to register the constructors of
 * every discovered implementation.
 * </p>
 */
public class NativeImplementationRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Same base package scanned by {@code ClassPathScanImplementationLookup}.
     */
    private static final String BASE_PACKAGE = "org.apache.syncope.core";

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        Set<String> types = new LinkedHashSet<>();
        Stream.concat(
                IdRepoImplementationType.values().values().stream(),
                IdMImplementationType.values().values().stream()).
                forEach(types::add);

        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        types.forEach(type -> {
            hints.reflection().registerTypeIfPresent(classLoader, type, MemberCategory.INVOKE_PUBLIC_METHODS);
            try {
                scanner.addIncludeFilter(new AssignableTypeFilter(ClassUtils.resolveClassName(type, classLoader)));
            } catch (IllegalArgumentException e) {
                // not on the classpath: nothing to scan for this type
            }
        });

        for (BeanDefinition bd : scanner.findCandidateComponents(BASE_PACKAGE)) {
            hints.reflection().registerTypeIfPresent(
                    classLoader,
                    bd.getBeanClassName(),
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS);
        }
    }
}
