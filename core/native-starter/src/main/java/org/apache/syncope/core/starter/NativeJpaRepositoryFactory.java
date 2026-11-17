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
import java.util.ArrayList;
import java.util.List;
import org.apache.syncope.core.persistence.jpa.spring.SyncopeJPARepository;
import org.springframework.aop.SpringProxy;
import org.springframework.aop.framework.Advised;
import org.springframework.core.DecoratingProxy;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.data.repository.core.RepositoryMetadata;
import org.springframework.data.repository.core.support.RepositoryComposition.RepositoryFragments;
import org.springframework.data.repository.core.support.RepositoryFragment;
import org.springframework.util.ClassUtils;

/**
 * JPA repository factory used by the native image.
 */
public class NativeJpaRepositoryFactory extends JpaRepositoryFactory {

    public NativeJpaRepositoryFactory(final EntityManager entityManager) {
        super(entityManager);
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
     * </p>
     *
     * @param <T> the implemented repository interface.
     * @return the implemented repository interface.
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

    private static <T> RepositoryFragment<T> fragment(final Class<T> iface, final Object customImplementation) {
        return RepositoryFragment.implemented(iface, iface.cast(customImplementation));
    }
}
