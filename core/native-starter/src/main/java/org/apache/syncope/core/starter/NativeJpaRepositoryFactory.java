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
import java.util.List;
import java.util.stream.Collectors;
import org.apache.syncope.core.persistence.jpa.spring.SyncopeJPARepository;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.core.RepositoryMetadata;
import org.springframework.data.repository.query.QueryMethod;

/**
 * JPA repository factory that skips query derivation for methods declared on
 * {@link NoRepositoryBean @NoRepositoryBean}-annotated interfaces.
 *
 * When a {@code *Repo} interface extends a {@code *DAO} interface annotated with
 * {@code @NoRepositoryBean}, Spring Data would otherwise try to derive queries from the
 * {@code *DAO} methods (e.g. {@code deleteAll(Entity)}), failing with
 * {@code PropertyReferenceException}. This factory filters those methods out so they are
 * treated as custom implementations instead.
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
}
