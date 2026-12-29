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
package org.apache.syncope.core.spring.implementation;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import org.springframework.transaction.annotation.Transactional;

/**
 * Validates annotations declared by Groovy implementations before they are handed over to Spring for bean creation.
 *
 * <p>
 * Spring processes several annotations with SpEL (for example {@code @Value}) or with lifecycle callbacks
 * outside the Groovy sandbox. Untrusted Groovy classes must therefore only be allowed to use a small set of
 * annotations, currently the ones used for dependency injection and transaction management.
 * </p>
 */
final class GroovyImplementationAnnotations {

    private static final Set<String> SAFE_ANNOTATIONS = Set.of(
            "org.springframework.beans.factory.annotation.Autowired",
            "org.springframework.beans.factory.annotation.Qualifier",
            "org.springframework.transaction.annotation.Transactional",
            "jakarta.inject.Inject",
            "jakarta.inject.Named",
            "javax.inject.Inject",
            "javax.inject.Named");

    private static final Set<String> FRAMEWORK_PREFIXES = Set.of(
            "org.springframework.",
            "jakarta.annotation.",
            "jakarta.inject.",
            "javax.annotation.",
            "javax.inject.");

    private GroovyImplementationAnnotations() {
        // private constructor for static utility class
    }

    /**
     * Verifies that the given Groovy class does not use annotations that Spring would process outside the sandbox.
     *
     * @param clazz Groovy class to validate
     */
    static void validate(final Class<?> clazz) {
        validateClass(clazz, new HashSet<>(), new HashSet<>());
    }

    /**
     * Verifies that none of the given Groovy classes uses annotations that Spring would process outside the sandbox.
     *
     * @param classes Groovy classes to validate
     */
    static void validate(final Collection<Class<?>> classes) {
        Set<Class<?>> visitedClasses = new HashSet<>();
        Set<Class<? extends Annotation>> visitedAnnotations = new HashSet<>();
        classes.forEach(clazz -> validateClass(clazz, visitedClasses, visitedAnnotations));
    }

    private static void validateClass(
            final Class<?> clazz,
            final Set<Class<?>> visitedClasses,
            final Set<Class<? extends Annotation>> visitedAnnotations) {

        if (clazz == null || !visitedClasses.add(clazz)) {
            return;
        }

        validateAnnotations(clazz.getDeclaredAnnotations(), visitedAnnotations);

        for (Field field : clazz.getDeclaredFields()) {
            validateAnnotations(field.getDeclaredAnnotations(), visitedAnnotations);
        }

        for (Method method : clazz.getDeclaredMethods()) {
            validateAnnotations(method.getDeclaredAnnotations(), visitedAnnotations);
            validateParameterAnnotations(method.getParameterAnnotations(), visitedAnnotations);
        }

        for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
            validateAnnotations(constructor.getDeclaredAnnotations(), visitedAnnotations);
            validateParameterAnnotations(constructor.getParameterAnnotations(), visitedAnnotations);
        }

        validateClass(clazz.getSuperclass(), visitedClasses, visitedAnnotations);
        for (Class<?> iface : clazz.getInterfaces()) {
            validateClass(iface, visitedClasses, visitedAnnotations);
        }
    }

    private static void validateParameterAnnotations(
            final Annotation[][] parameterAnnotations,
            final Set<Class<? extends Annotation>> visitedAnnotations) {

        for (Annotation[] annotations : parameterAnnotations) {
            validateAnnotations(annotations, visitedAnnotations);
        }
    }

    private static void validateAnnotations(
            final Annotation[] annotations,
            final Set<Class<? extends Annotation>> visitedAnnotations) {

        for (Annotation annotation : annotations) {
            validateAnnotation(annotation, visitedAnnotations);
        }
    }

    private static void validateAnnotation(
            final Annotation annotation,
            final Set<Class<? extends Annotation>> visitedAnnotations) {

        Class<? extends Annotation> annotationType = annotation.annotationType();
        String annotationName = annotationType.getName();
        if (isFrameworkAnnotation(annotationName)) {
            if (!SAFE_ANNOTATIONS.contains(annotationName)) {
                throw new SecurityException(
                        "Annotation " + annotationName + " is not allowed in Groovy implementations");
            }

            if (annotation instanceof Transactional transactional) {
                validateTransactional(transactional);
            }

            return;
        }

        // memoization must not skip framework annotations above, whose attributes can differ per usage
        if (!visitedAnnotations.add(annotationType)) {
            return;
        }

        for (Annotation metaAnnotation : annotationType.getDeclaredAnnotations()) {
            validateAnnotation(metaAnnotation, visitedAnnotations);
        }
    }

    private static void validateTransactional(final Transactional transactional) {
        rejectPlaceholders(transactional.value(), "value");
        rejectPlaceholders(transactional.transactionManager(), "transactionManager");
        rejectPlaceholders(transactional.timeoutString(), "timeoutString");
        for (String label : transactional.label()) {
            rejectPlaceholders(label, "label");
        }
    }

    private static void rejectPlaceholders(final String value, final String attribute) {
        if (value != null && (value.contains("${") || value.contains("#{"))) {
            throw new SecurityException(
                    "@Transactional " + attribute + " placeholders are not allowed in Groovy implementations");
        }
    }

    private static boolean isFrameworkAnnotation(final String annotationName) {
        return FRAMEWORK_PREFIXES.stream().anyMatch(annotationName::startsWith);
    }
}
