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

import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.MappedSuperclass;
import java.io.IOException;
import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Stream;
import org.apache.syncope.core.persistence.jpa.spring.SyncopeJPARepository;
import org.springframework.aop.SpringProxy;
import org.springframework.aop.framework.Advised;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.core.DecoratingProxy;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.interceptor.TransactionalProxy;
import org.springframework.util.ClassUtils;

/**
 * Registers the native hints that Spring Data normally contributes via {@code RepositoryRegistrationAotProcessor}.
 *
 * <p>
 * Spring Data repositories are not created through {@code @EnableJpaRepositories} but directly via
 * {@code JpaRepositoryFactory#getRepository(...)} in
 * {@code org.apache.syncope.core.persistence.jpa.PersistenceContext}.
 * As a consequence, that AOT processor never sees them and, unless the hints below are registered,
 * <ul>
 * <li>repository proxies are not known as JDK proxies,</li>
 * <li>custom fragments ({@code *RepoExt} interfaces and implementations) are not registered for reflection,</li>
 * <li>the repository base class is not registered for reflection,</li>
 * <li>JPA entities are not registered for reflection.</li>
 * </ul>
 * During image execution, that causes Spring Data to attempt query derivation for methods which are actually
 * implemented by custom fragments, ending up in {@code PropertyReferenceException}s such as
 * {@code No property 'findAll' found for type 'JPARemediation'}.
 */
public class NativeRepositoryRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Package holding the Spring Data repositories and their custom fragments.
     */
    private static final String REPOSITORIES_PACKAGE = "org.apache.syncope.core.persistence.jpa.dao.repo";

    /**
     * Package holding the JPA entities (and their mapped superclasses).
     */
    private static final String ENTITIES_PACKAGE = "org.apache.syncope.core.persistence.jpa.entity";

    private static final Set<Class<?>> SPRING_PROXY_INTERFACES =
            Set.of(SpringProxy.class, Advised.class, DecoratingProxy.class);

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        registerRepositoryHints(hints, classLoader);
        registerEntityHints(hints, classLoader);
    }

    private static void registerRepositoryHints(final RuntimeHints hints, final ClassLoader classLoader) {
        hints.reflection().registerType(
                SyncopeJPARepository.class,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);

        for (String className : classNames(REPOSITORIES_PACKAGE, classLoader)) {
            Class<?> type = loadClass(className, classLoader);
            hints.reflection().registerType(type, MemberCategory.INVOKE_PUBLIC_METHODS);

            if (type.isInterface()) {
                if (Repository.class.isAssignableFrom(type)) {
                    registerRepositoryProxyHints(hints, type);
                } else {
                    registerSpringProxyHints(hints, Set.of(type));
                }
            } else {
                hints.reflection().registerType(type, MemberCategory.INVOKE_DECLARED_CONSTRUCTORS);
                // custom fragments are AOP-proxied at runtime because of @Transactional methods
                registerSpringProxyHints(hints, ClassUtils.getAllInterfacesForClassAsSet(type));
            }
        }
    }

    /**
     * Spring Data derives query properties from the entity class hierarchy: declared fields and public getters must be
     * available via reflection, otherwise no property at all is detected (see {@code TypeDiscoverer}).
     */
    private static void registerEntityHints(final RuntimeHints hints, final ClassLoader classLoader) {
        for (String className : classNames(ENTITIES_PACKAGE, classLoader)) {
            Class<?> type = loadClass(className, classLoader);
            if (AnnotatedElementUtils.hasAnnotation(type, Entity.class)
                    || AnnotatedElementUtils.hasAnnotation(type, MappedSuperclass.class)
                    || AnnotatedElementUtils.hasAnnotation(type, Embeddable.class)) {

                for (Class<?> current = type; current != null && current != Object.class;
                        current = current.getSuperclass()) {

                    hints.reflection().registerTypeIfPresent(classLoader, current.getName(),
                            MemberCategory.ACCESS_DECLARED_FIELDS,
                            MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                            MemberCategory.INVOKE_PUBLIC_METHODS);
                }
            }
        }
    }

    private static Class<?> loadClass(final String className, final ClassLoader classLoader) {
        try {
            return ClassUtils.forName(className, classLoader);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Could not load " + className, e);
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

    /**
     * Repository proxies are created by {@code RepositoryFactorySupport} with the repository interface,
     * {@link Repository} and {@link TransactionalProxy} as proxied interfaces; all variants used by Spring Data are
     * registered here, as done
     * by {@code AotTypeConfiguration#repositoryProxy()}.
     */
    private static void registerRepositoryProxyHints(final RuntimeHints hints, final Class<?> repository) {
        hints.proxies().registerJdkProxy(
                repository, SpringProxy.class, Advised.class, DecoratingProxy.class);
        hints.proxies().registerJdkProxy(
                repository, Repository.class, TransactionalProxy.class, SpringProxy.class,
                Advised.class, DecoratingProxy.class);
        hints.proxies().registerJdkProxy(
                repository, Repository.class, TransactionalProxy.class,
                Advised.class, DecoratingProxy.class);
        hints.proxies().registerJdkProxy(
                repository, Repository.class, TransactionalProxy.class,
                Advised.class, DecoratingProxy.class, Serializable.class);
    }

    private static void registerSpringProxyHints(final RuntimeHints hints, final Set<Class<?>> interfaces) {
        Set<Class<?>> proxied = new LinkedHashSet<>(interfaces);
        proxied.removeAll(SPRING_PROXY_INTERFACES);

        hints.proxies().registerJdkProxy(Stream.concat(
                proxied.stream(),
                Stream.of(SpringProxy.class, Advised.class, DecoratingProxy.class)).
                toArray(Class<?>[]::new));
    }
}
