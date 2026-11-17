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

import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.aot.hint.TypeReference;

/**
 * Registers the reflection and resource hints needed by ConnId.
 *
 * <p>
 * ConnId's {@code Log} looks its SPI implementation up by class name and instantiates it reflectively (see
 * {@link NativeConnIdContext}); both the SLF4J-based implementation and the {@code StdOutLogger} fallback are
 * registered, so switching between them does not require a rebuild of the native image.
 */
public class NativeConnIdRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * ConnId exposes the connector operations as JDK dynamic proxies implementing the {@code *ApiOp} interfaces.
     */
    private static final String OPERATIONS_PACKAGE = "org.identityconnectors.framework.api.operations";

    /**
     * The {@code *ApiOp} implementations are instantiated reflectively, by constructor, when a facade is created.
     */
    private static final String OPERATIONS_IMPLEMENTATIONS_PACKAGE =
            "org.identityconnectors.framework.impl.api.local.operations";

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        hints.reflection().registerTypeIfPresent(
                classLoader,
                "org.identityconnectors.common.logging.slf4j.SLF4JLog",
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);

        hints.reflection().registerTypeIfPresent(
                classLoader,
                "org.identityconnectors.common.logging.StdOutLogger",
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);

        /*
         * Shared by the scripted connectors (REST and ScriptedSQL), which extend them: these classes are provided at
         * image build time (see the antrun execution in pom.xml) and must therefore be reachable as ordinary image
         * classes, otherwise ConnId's BundleClassLoader would try to define them at runtime and fail while resolving
         * their ConnId framework supertypes.
         */
        hints.reflection().registerType(
                TypeReference.of("net.tirasa.connid.commons.scripted.AbstractScriptedConfiguration"),
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);
        hints.reflection().registerType(
                TypeReference.of("net.tirasa.connid.commons.scripted.AbstractScriptedConnector"),
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);

        NativeClassNames.of(OPERATIONS_PACKAGE, classLoader).
                forEach(className -> hints.proxies().registerJdkProxy(TypeReference.of(className)));

        NativeClassNames.of(OPERATIONS_IMPLEMENTATIONS_PACKAGE, classLoader).
                forEach(className -> hints.reflection().registerTypeIfPresent(
                classLoader, className, MemberCategory.INVOKE_DECLARED_CONSTRUCTORS));

        hints.resources().registerPattern("META-INF/services/org.identityconnectors.common.logging");

        // read by FrameworkUtil#getFrameworkVersion() while parsing the bundle manifests
        hints.resources().registerPattern("connectors-framework.properties");

        /*
         * HSQLDB, embedded by the CSV directory bundle: it loads its schema and messages from the classpath when the
         * in-memory database is created.
         */
        hints.resources().registerPattern("org/hsqldb/**");
    }
}
