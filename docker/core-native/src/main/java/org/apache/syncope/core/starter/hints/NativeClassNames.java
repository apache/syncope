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
import java.util.Set;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;

/**
 * Scans the classpath for the classes of a package, so that the
 * {@link org.springframework.aot.hint.RuntimeHintsRegistrar}s can register hints for third-party classes without
 * listing them one by one.
 *
 * <p>
 * Nested classes are skipped by default: they are never instantiated on their own by the frameworks needing the hints
 * (Jackson, ConnId), and registering them would only bloat the image. Package descriptors are always skipped, as they
 * are not classes and Spring's AOT cannot turn their names into hints.
 * </p>
 */
final class NativeClassNames {

    private NativeClassNames() {
    }

    static Set<String> of(final String packageName, final ClassLoader classLoader) {
        return of(packageName, classLoader, false);
    }

    static Set<String> of(final String packageName, final ClassLoader classLoader, final boolean includeNested) {
        Set<String> classNames = new LinkedHashSet<>();

        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(classLoader);
        SimpleMetadataReaderFactory metadataReaderFactory = new SimpleMetadataReaderFactory(classLoader);
        try {
            for (Resource resource : resolver.
                    getResources("classpath*:" + packageName.replace('.', '/') + "/**/*.class")) {

                String className = metadataReaderFactory.getMetadataReader(resource).getClassMetadata().getClassName();
                if (isClass(className, includeNested)) {
                    classNames.add(className);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not scan " + packageName, e);
        }

        return classNames;
    }

    private static boolean isClass(final String className, final boolean includeNested) {
        return !className.endsWith("package-info")
                && !className.endsWith("module-info")
                && (includeNested || className.indexOf('$') == -1);
    }
}
