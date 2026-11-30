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

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.apache.syncope.core.rest.cxf.NativeOpenApiScanner;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;

/**
 * Registers the reflection hints needed by the Swagger / OpenAPI integration.
 *
 * <p>
 * CXF's {@code OpenApiFeature} builds the OpenAPI document (and therefore publishes the {@code /openapi.json} and
 * {@code /openapi.yaml} endpoints) from instances of {@code io.swagger.v3.oas.integration.SwaggerConfiguration} and
 * {@code io.swagger.v3.oas.models.OpenAPI}; to configure the OpenAPI context it deep-copies the configuration through
 * {@code io.swagger.v3.core.util.Json} (Jackson), which requires constructors, fields and accessors of those classes to
 * be available reflectively. The {@code io.swagger.v3.oas.annotations} package is included as well, as the OpenAPI
 * feature looks those annotations up on the JAX-RS resource classes.
 * </p>
 */
public class NativeSwaggerRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Packages registered with constructors, fields and public methods (Jackson beans and OpenAPI models).
     */
    private static final List<String> BEAN_PACKAGES = List.of(
            "io.swagger.v3.core.jackson",
            "io.swagger.v3.core.util",
            "io.swagger.v3.jaxrs2",
            "io.swagger.v3.oas.integration",
            "io.swagger.v3.oas.models",
            "org.apache.cxf.jaxrs.openapi");

    /**
     * Packages holding the annotations looked up on the JAX-RS resource classes.
     */
    private static final List<String> ANNOTATION_PACKAGES = List.of(
            "io.swagger.v3.oas.annotations");

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        for (String packageName : BEAN_PACKAGES) {
            for (String className : classNames(packageName, classLoader)) {
                hints.reflection().registerTypeIfPresent(
                        classLoader,
                        className,
                        MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                        MemberCategory.ACCESS_DECLARED_FIELDS,
                        MemberCategory.INVOKE_PUBLIC_METHODS);
            }
        }

        for (String packageName : ANNOTATION_PACKAGES) {
            for (String className : classNames(packageName, classLoader)) {
                hints.reflection().registerTypeIfPresent(
                        classLoader, className, MemberCategory.INVOKE_PUBLIC_METHODS);
            }
        }

        // Swagger instantiates the configured scanner class reflectively.
        hints.reflection().registerType(
                NativeOpenApiScanner.class,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);
    }

    private static Set<String> classNames(final String packageName, final ClassLoader classLoader) {
        Set<String> classNames = new LinkedHashSet<>();

        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(classLoader);
        SimpleMetadataReaderFactory metadataReaderFactory = new SimpleMetadataReaderFactory(classLoader);
        try {
            for (Resource resource : resolver.
                    getResources("classpath*:" + packageName.replace('.', '/') + "/**/*.class")) {

                classNames.add(metadataReaderFactory.getMetadataReader(resource).getClassMetadata().getClassName());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not scan " + packageName, e);
        }

        return classNames;
    }
}
