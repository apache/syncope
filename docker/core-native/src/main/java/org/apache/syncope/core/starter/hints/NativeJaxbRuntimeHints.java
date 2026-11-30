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
 * Registers the reflection hints needed to parse the JPA mapping file with Jakarta XML Binding.
 *
 * <p>
 * The {@code META-INF/spring-orm.xml} mapping file declares the {@code plainAttrs} columns of {@code Realm},
 * {@code SyncopeUser}, {@code SyncopeGroup} and {@code AnyObject} as {@code jsonb} and registers the
 * {@code EntityValidationListener}; without it Hibernate maps {@code plainAttrs} as {@code varchar(255)}, the JSON
 * queries over those columns - and the GIN indexes over them - fail, and Bean Validation is not applied to entities.
 * </p>
 *
 * <p>
 * Hibernate parses that file through {@code org.hibernate.boot.jaxb.internal.MappingBinder}, which builds a
 * {@code JAXBContext} over {@code JaxbEntityMappings} and unmarshals the document: the JAXB implementation reflects on
 * the fields (and the no-arg constructors) of every {@code org.hibernate.boot.jaxb.mapping} class, on the adapter
 * classes and on the JAXB annotations, none of which is reachable in a native image unless registered. Hibernate's own
 * reachability metadata only covers the {@code persistence.xml} classes
 * ({@code org.hibernate.boot.jaxb.configuration}), not the mapping ones.
 * </p>
 *
 * <p>
 * The JAXB context factory is registered as well: {@link NativeJaxbContext} selects it through the
 * {@code jakarta.xml.bind.context.factory} system property, so that it is not looked up through {@code ServiceLoader}.
 * </p>
 */
public class NativeJaxbRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Classes JAXB introspects: Hibernate's own mapping beans (including the nested and adapter ones) and the
     * annotations used to describe them.
     */
    private static final List<String> PACKAGES = List.of(
            "org.hibernate.boot.jaxb.mapping",
            "jakarta.xml.bind.annotation");

    /**
     * JAXB context factory instantiated reflectively by {@code jakarta.xml.bind.ContextFinder}; see
     * {@link NativeJaxbContext} for why it is selected by name.
     */
    private static final String CONTEXT_FACTORY = "org.glassfish.jaxb.runtime.v2.JAXBContextFactory";

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        for (String packageName : PACKAGES) {
            for (String className : NativeClassNames.of(packageName, classLoader, true)) {
                hints.reflection().registerTypeIfPresent(
                        classLoader,
                        className,
                        MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                        MemberCategory.ACCESS_DECLARED_FIELDS,
                        MemberCategory.INVOKE_PUBLIC_METHODS);
            }
        }

        hints.reflection().registerTypeIfPresent(
                classLoader,
                CONTEXT_FACTORY,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);
    }
}
