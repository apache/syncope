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

import jakarta.persistence.EntityManager;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.syncope.core.persistence.jpa.spring.SyncopeJPARepository;
import org.springframework.aop.SpringProxy;
import org.springframework.aop.framework.Advised;
import org.springframework.core.DecoratingProxy;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.core.RepositoryMetadata;
import org.springframework.data.repository.core.support.RepositoryComposition.RepositoryFragments;
import org.springframework.data.repository.core.support.RepositoryFragment;
import org.springframework.data.repository.query.QueryMethod;
import org.springframework.util.ClassUtils;

/**
 * JPA repository factory used by the native image.
 *
 * <p>
 * In addition to skipping query derivation for methods declared on
 * {@link NoRepositoryBean @NoRepositoryBean}-annotated interfaces, this factory builds custom fragments from the
 * interfaces implemented by the custom implementation, rather than letting Spring Data use the implementation class as
 * signature contributor (see {@link #getRepository(Class, Object)}).
 */
public class NativeJpaRepositoryFactory extends JpaRepositoryFactory {

    private static Method getMethod(final QueryMethod qm) {
        try {
            Method getMethod = QueryMethod.class.getDeclaredMethod("getMethod");
            getMethod.setAccessible(true);
            return (Method) getMethod.invoke(qm);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot access QueryMethod.getMethod()", e);
        }
    }

    private static boolean isDeclaredOnNoRepositoryBeanInterface(final Class<?> clazz) {
        if (clazz == null || clazz == Object.class) {
            return false;
        }
        if (clazz.isAnnotationPresent(NoRepositoryBean.class)) {
            return true;
        }
        for (Class<?> parent : clazz.getInterfaces()) {
            if (isDeclaredOnNoRepositoryBeanInterface(parent)) {
                return true;
            }
        }
        return false;
    }

    public NativeJpaRepositoryFactory(final EntityManager entityManager) {
        super(entityManager);
    }

    @Override
    protected List<QueryMethod> getQueryMethods() {
        return super.getQueryMethods().stream().
                filter(qm -> !isDeclaredOnNoRepositoryBeanInterface(getMethod(qm).getDeclaringClass())).
                collect(Collectors.toList());
    }

    @Override
    protected Class<?> getRepositoryBaseClass(final RepositoryMetadata metadata) {
        return SyncopeJPARepository.class;
    }

    /**
     * Custom implementations are passed as generic {@link Object}s, so that Spring Data uses the implementation class
     * as
     * signature contributor; in a native image, {@code Class#getMethods()} does not return any method for such classes
     * unless they are registered for reflection. More importantly, when the custom implementation is an AOP proxy (as
     * it
     * happens for {@code *RepoExt} beans with {@code @Transactional} methods), no interface method at all is visible.
     *
     * <p>
     * The fragments are therefore built from the interfaces implemented by the given custom implementation, so that
     * Spring Data can resolve custom methods via their (registered) interface declarations.
     */
    @Override
    public <T> T getRepository(final Class<T> repositoryInterface, final Object customImplementation) {
        List<RepositoryFragment<?>> fragments = new ArrayList<>();

        for (Class<?> iface : ClassUtils.getAllInterfacesForClassAsSet(customImplementation.getClass())) {
            if (iface != SpringProxy.class && iface != Advised.class && iface != DecoratingProxy.class) {
                fragments.add(fragment(iface, customImplementation));
            }
        }

        return getRepository(repositoryInterface, RepositoryFragments.from(fragments));
    }

    private static <T> RepositoryFragment<T> fragment(final Class<T> iface, final Object implementation) {
        return RepositoryFragment.implemented(iface, iface.cast(implementation));
    }
}
