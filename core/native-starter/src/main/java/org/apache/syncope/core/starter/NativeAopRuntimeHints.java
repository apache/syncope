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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.aop.SpringProxy;
import org.springframework.aop.framework.Advised;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.core.DecoratingProxy;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;
import org.springframework.util.ClassUtils;

/**
 * Registers JDK proxy hints for the beans that Spring AOP proxies at runtime.
 *
 * <p>
 * Syncope defines almost all of its beans with {@code @Bean} methods returning interfaces, while annotations driving
 * AOP
 * proxying ({@code @Transactional}, {@code @Async}, {@code @Validated}) are on the implementation classes. AOT
 * processing only sees the declared bean type (the interface), so it does not register the JDK proxies that will be
 * created at runtime for such beans. In a native image this makes bean creation fail with
 * {@code Cannot reflectively access the proxy class inheriting [...]}.
 *
 * <p>
 * The annotations are therefore looked up on the implementation classes (and on their subclasses, as abstract base
 * classes carry them), and the JDK proxy hints are registered accordingly, mirroring what
 * {@code AbstractAutoProxyCreator} does: all interfaces of the target class, plus {@link SpringProxy}, {@link Advised}
 * and {@link DecoratingProxy}.
 */
public class NativeAopRuntimeHints implements RuntimeHintsRegistrar {

    private static final String PACKAGES = "org.apache.syncope.core";

    private static final String TRANSACTIONAL = "org.springframework.transaction.annotation.Transactional";

    private static final String JAKARTA_TRANSACTIONAL = "jakarta.transaction.Transactional";

    private static final String ASYNC = "org.springframework.scheduling.annotation.Async";

    private static final String VALIDATED = "org.springframework.validation.annotation.Validated";

    private static final Set<String> PROXY_TRIGGERING_ANNOTATIONS =
            Set.of(TRANSACTIONAL, JAKARTA_TRANSACTIONAL, ASYNC, VALIDATED);

    private static final List<Class<?>> SPRING_PROXY_INTERFACES =
            List.of(SpringProxy.class, Advised.class, DecoratingProxy.class);

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        Map<String, String> superClasses = new HashMap<>();
        Set<String> proxyTriggering = new LinkedHashSet<>();

        SimpleMetadataReaderFactory metadataReaderFactory = new SimpleMetadataReaderFactory(classLoader);
        try {
            for (Resource resource : new PathMatchingResourcePatternResolver(classLoader).
                    getResources("classpath*:" + PACKAGES.replace('.', '/') + "/**/*.class")) {

                AnnotationMetadata metadata =
                        metadataReaderFactory.getMetadataReader(resource).getAnnotationMetadata();
                if (metadata.getClassName().indexOf('$') == -1) {
                    superClasses.put(metadata.getClassName(), metadata.getSuperClassName());
                    if (isProxyTriggering(metadata)) {
                        proxyTriggering.add(metadata.getClassName());
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not scan " + PACKAGES, e);
        }

        // abstract base classes carry the annotations, but the proxied beans are their concrete subclasses
        for (Map.Entry<String, String> entry : superClasses.entrySet()) {
            String current = entry.getValue();
            while (current != null) {
                if (proxyTriggering.contains(current)) {
                    proxyTriggering.add(entry.getKey());
                    break;
                }
                current = superClasses.get(current);
            }
        }

        for (String className : proxyTriggering) {
            registerProxyHints(hints, loadClass(className, classLoader));
        }
    }

    private static boolean isProxyTriggering(final AnnotationMetadata metadata) {
        return PROXY_TRIGGERING_ANNOTATIONS.stream().anyMatch(annotation ->
                metadata.hasAnnotation(annotation) || !metadata.getAnnotatedMethods(annotation).isEmpty());
    }

    private static void registerProxyHints(final RuntimeHints hints, final Class<?> type) {
        Set<Class<?>> interfaces = ClassUtils.getAllInterfacesForClassAsSet(type);
        if (interfaces.isEmpty()) {
            return;
        }

        hints.reflection().registerType(type, MemberCategory.INVOKE_PUBLIC_METHODS);
        interfaces.forEach(iface -> hints.reflection().
                registerType(iface, MemberCategory.INVOKE_DECLARED_METHODS));

        List<Class<?>> proxied = new ArrayList<>(interfaces);
        proxied.addAll(SPRING_PROXY_INTERFACES);
        hints.proxies().registerJdkProxy(proxied.toArray(Class<?>[]::new));
    }

    private static Class<?> loadClass(final String className, final ClassLoader classLoader) {
        try {
            return ClassUtils.forName(className, classLoader);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Could not load " + className, e);
        }
    }
}
