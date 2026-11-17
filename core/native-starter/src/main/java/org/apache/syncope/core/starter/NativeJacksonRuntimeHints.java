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
package org.apache.syncope.core.starter;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;

/**
 * Registers the reflection hints needed by Jackson to (de)serialize the beans exchanged over REST.
 *
 * <p>
 * Spring AOT does not know about the Syncope beans (TOs, CRs, URs, search conditions, configuration types, command
 * arguments, ...): in a native image they have no fields, methods or constructors available via reflection, so Jackson
 * cannot introspect their properties (payloads are serialized as empty objects and received payloads cannot be
 * populated) and cannot instantiate them.
 *
 * <p>
 * The classes are registered with constructors, fields and public methods, which is what Jackson needs to build its
 * {@code BeanDeserializer}/{@code BeanSerializer} for each of them; the {@code @JsonTypeInfo} hierarchies used by
 * {@code SyncopeJsonMapper} are covered as well, as all classes of the scanned packages are registered.
 */
public class NativeJacksonRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Packages holding the beans shared with clients and the REST API beans.
     */
    private static final List<String> PACKAGES = List.of(
            "org.apache.syncope.common.lib",
            "org.apache.syncope.common.rest.api",
            "org.apache.syncope.common.keymaster");

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        for (String packageName : PACKAGES) {
            for (String className : classNames(packageName, classLoader)) {
                hints.reflection().registerTypeIfPresent(
                        classLoader,
                        className,
                        MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                        MemberCategory.ACCESS_DECLARED_FIELDS,
                        MemberCategory.INVOKE_PUBLIC_METHODS);
            }
        }
    }

    private static Set<String> classNames(final String packageName, final ClassLoader classLoader) {
        Set<String> classNames = new LinkedHashSet<>();

        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(classLoader);
        SimpleMetadataReaderFactory metadataReaderFactory = new SimpleMetadataReaderFactory(classLoader);
        try {
            for (Resource resource : resolver.
                    getResources("classpath*:" + packageName.replace('.', '/') + "/**/*.class")) {

                String className = metadataReaderFactory.getMetadataReader(resource).getClassMetadata().getClassName();
                if (className.indexOf('$') == -1) {
                    classNames.add(className);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not scan " + packageName, e);
        }

        return classNames;
    }
}
