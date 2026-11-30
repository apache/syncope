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

import org.apache.syncope.core.starter.hints.NativeJaxbRuntimeHints;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;

/**
 * JAXB customizations needed by the native image.
 */
@Configuration(proxyBeanMethods = false)
@ImportRuntimeHints(NativeJaxbRuntimeHints.class)
public class NativeJaxbContext {

    /**
     * System property queried by {@code jakarta.xml.bind.ContextFinder} to look the context factory up.
     */
    private static final String CONTEXT_FACTORY_PROPERTY = "jakarta.xml.bind.context.factory";

    /**
     * Context factory implementation provided by {@code org.glassfish.jaxb:jaxb-runtime}, see
     * {@code META-INF/services/jakarta.xml.bind.JAXBContextFactory} in that artifact.
     */
    private static final String CONTEXT_FACTORY = "org.glassfish.jaxb.runtime.v2.JAXBContextFactory";

    /**
     * Selects the JAXB context factory explicitly.
     *
     * <p>
     * Without this property {@code ContextFinder} looks the factory up through {@code ServiceLoader}, which in a native
     * image requires the service to be registered at build time; pinning the property makes {@code ContextFinder} load
     * the very same implementation that would be selected on the JVM, by class name, and fail early and clearly if it
     * is not available.
     * </p>
     * @return BeanFactoryPostProcessor
     */
    @Bean
    public static BeanFactoryPostProcessor jaxbContextFactoryInitializer() {
        return beanFactory -> {
            if (System.getProperty(CONTEXT_FACTORY_PROPERTY) == null) {
                System.setProperty(CONTEXT_FACTORY_PROPERTY, CONTEXT_FACTORY);
            }
        };
    }
}
