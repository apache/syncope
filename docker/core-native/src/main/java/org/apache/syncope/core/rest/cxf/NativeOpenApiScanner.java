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
package org.apache.syncope.core.rest.cxf;

import io.swagger.v3.jaxrs2.integration.api.JaxrsOpenApiScanner;
import io.swagger.v3.oas.integration.api.OpenAPIConfiguration;
import jakarta.ws.rs.core.Application;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.apache.syncope.core.starter.NativeCXFContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Swagger scanner used by the native image.
 *
 * <p>
 * Swagger's {@code JaxrsAnnotationScanner} always instantiates ClassGraph (even when the resource classes are provided
 * explicitly) and ClassGraph relies on classpath scanning and JDK-internal reflection that are not available in a
 * native image. This scanner simply returns the resource classes already configured on the
 * {@link OpenAPIConfiguration} (see {@link NativeCXFContext}).
 * </p>
 */
public class NativeOpenApiScanner implements JaxrsOpenApiScanner {

    private static final Logger LOG = LoggerFactory.getLogger(NativeOpenApiScanner.class);

    private OpenAPIConfiguration configuration;

    @Override
    public void setConfiguration(final OpenAPIConfiguration configuration) {
        this.configuration = configuration;
    }

    @Override
    public void setApplication(final Application application) {
        // not needed: the resource classes are configured explicitly
    }

    @Override
    public Set<Class<?>> classes() {
        Set<Class<?>> classes = new LinkedHashSet<>();
        if (configuration != null && configuration.getResourceClasses() != null) {
            for (String className : configuration.getResourceClasses()) {
                try {
                    classes.add(Class.forName(className, false, getClass().getClassLoader()));
                } catch (ClassNotFoundException e) {
                    LOG.warn("Could not load OpenAPI resource class {}", className, e);
                }
            }
        }
        return classes;
    }

    @Override
    public Map<String, Object> resources() {
        return Map.of();
    }
}
