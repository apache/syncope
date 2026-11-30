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

import jakarta.validation.ConstraintValidator;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;

/**
 * Registers the reflection hints needed by Bean Validation to validate the JPA entities.
 *
 * <p>
 * Entity validation is triggered by the {@code EntityValidationListener} declared in {@code META-INF/spring-orm.xml},
 * which asks the {@code Validator} to check the entity being persisted: the {@code ConstraintValidator}s are then
 * instantiated by Hibernate Validator through Spring's {@code SpringConstraintValidatorFactory}, that is by
 * {@code BeanFactory#createBean(Class)} - which needs the no-arg constructor to be available via reflection. The
 * listener itself is loaded, instantiated and invoked reflectively by Hibernate as an entity listener, so it is
 * registered as well.
 * </p>
 *
 * <p>
 * Spring AOT does not know about these classes: they are plain implementation classes, not Spring beans, so they are
 * discovered here by scanning the base package where the validators live.
 * </p>
 */
public class NativeValidationRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Base package holding the {@code ConstraintValidator}s used by the JPA entities.
     */
    private static final String BASE_PACKAGE = "org.apache.syncope.core.persistence.common";

    /**
     * Entity listener declared by {@code META-INF/spring-orm.xml}.
     */
    private static final String ENTITY_LISTENER =
            "org.apache.syncope.core.persistence.jpa.entity.EntityValidationListener";

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        hints.reflection().registerTypeIfPresent(
                classLoader,
                ENTITY_LISTENER,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);

        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(ConstraintValidator.class));
        for (BeanDefinition bd : scanner.findCandidateComponents(BASE_PACKAGE)) {
            hints.reflection().registerTypeIfPresent(
                    classLoader,
                    bd.getBeanClassName(),
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS);
        }
    }
}
