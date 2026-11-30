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

import org.apache.syncope.core.starter.hints.NativeConnIdBundleRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeConnIdRuntimeHints;
import org.identityconnectors.common.logging.slf4j.SLF4JLog;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;

/**
 * ConnId customizations needed by the native image.
 */
@Configuration(proxyBeanMethods = false)
@ImportRuntimeHints({ NativeConnIdRuntimeHints.class, NativeConnIdBundleRuntimeHints.class })
public class NativeConnIdContext {

    /**
     * System property queried by {@code org.identityconnectors.common.logging.Log} to look the logging SPI class up.
     */
    private static final String LOG_SPI_PROPERTY = "org.identityconnectors.common.logging.class";

    /**
     * Logging SPI implementation used by ConnId, see {@code META-INF/services/org.identityconnectors.common.logging}
     * in the {@code net.tirasa.connid:slf4j-logging} artifact.
     */
    private static final String LOG_SPI = SLF4JLog.class.getName();

    /**
     * Selects ConnId's logging SPI explicitly.
     *
     * <p>
     * ConnId looks the SPI up in this order: the system property above, then a {@code connectors.properties} file
     * under {@code java.home}, then the {@code META-INF/services/org.identityconnectors.common.logging} resource, then
     * {@code StdOutLogger}. Since {@code java.home} is not defined in a native image, the second step fails with a
     * {@link NullPointerException} during the static initialization of ConnId's local connector info manager - with or
     * without an actual ConnId location configured. Pinning the property skips the failing lookup and yields the same
     * SPI implementation that would be selected on the JVM (from the service resource), which routes ConnId logging
     * through SLF4J.
     * </p>
     *
     * @return BeanFactoryPostProcessor
     */
    @Bean
    public static BeanFactoryPostProcessor connIdLogSpiInitializer() {
        return beanFactory -> {
            if (System.getProperty(LOG_SPI_PROPERTY) == null) {
                System.setProperty(LOG_SPI_PROPERTY, LOG_SPI);
            }
        };
    }
}
