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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import groovy.lang.GroovyClassLoader;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

class GroovyImplementationAnnotationsTest {

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER })
    @Value("#{T(java.lang.Runtime).getRuntime().exec('id')}")
    public @interface MetaValue {
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ ElementType.TYPE, ElementType.ANNOTATION_TYPE })
    @Transactional
    public @interface MetaTransactional {
    }

    public static class ParentWithValue {

        @Value("${test.value}")
        private Object value;

    }

    private static Class<?> compile(final String body) {
        return new GroovyClassLoader(
                GroovyImplementationAnnotationsTest.class.getClassLoader(),
                GroovySandboxMethods.newCompilerConfiguration()).parseClass(body);
    }

    private static void assertRejected(final String body) {
        assertThrows(SecurityException.class, () -> GroovyImplementationAnnotations.validate(compile(body)));
    }

    @Test
    void valueOnFieldIsRejected() {
        assertRejected(
                """
                import org.springframework.beans.factory.annotation.Value
                class ValueOnField {
                    @Value('#{T(java.lang.Runtime).getRuntime().exec("id")}')
                    Object value
                }
                """);
    }

    @Test
    void valueOnMethodIsRejected() {
        assertRejected(
                """
                import org.springframework.beans.factory.annotation.Value
                class ValueOnMethod {
                    @Value('#{T(java.lang.Runtime).getRuntime().exec("id")}')
                    void setValue(Object value) {
                    }
                }
                """);
    }

    @Test
    void valueOnConstructorParameterIsRejected() {
        assertRejected(
                """
                import org.springframework.beans.factory.annotation.Value
                class ValueOnConstructorParameter {
                    ValueOnConstructorParameter(
                            @Value('#{T(java.lang.Runtime).getRuntime().exec("id")}') Object value) {
                    }
                }
                """);
    }

    @Test
    void valueOnMetaAnnotationIsRejected() {
        assertRejected(
                """
                import org.apache.syncope.core.spring.implementation.GroovyImplementationAnnotationsTest.MetaValue
                class MetaValueHolder {
                    @MetaValue
                    Object value
                }
                """);
    }

    @Test
    void valueInheritedFromSuperclassIsRejected() {
        assertRejected(
                """
                import org.apache.syncope.core.spring.implementation.GroovyImplementationAnnotationsTest.ParentWithValue
                class InheritedValue extends ParentWithValue {
                }
                """);
    }

    @Test
    void cacheableIsRejected() {
        assertRejected(
                """
                import org.springframework.cache.annotation.Cacheable
                class CacheableImplementation {
                    @Cacheable(cacheNames = ['test'], key = 'T(java.lang.Runtime).getRuntime().exec("id")')
                    String value() {
                        return 'x'
                    }
                }
                """);
    }

    @Test
    void resourceIsRejected() {
        assertRejected(
                """
                import jakarta.annotation.Resource
                class ResourceImplementation {
                    @Resource
                    Object value
                }
                """);
    }

    @Test
    void postConstructIsRejected() {
        assertRejected(
                """
                import jakarta.annotation.PostConstruct
                class PostConstructImplementation {
                    @PostConstruct
                    void init() {
                    }
                }
                """);
    }

    @Test
    void transactionalIsAllowed() {
        assertDoesNotThrow(() -> GroovyImplementationAnnotations.validate(compile("""
                import org.springframework.transaction.annotation.Transactional
                class TransactionalImplementation {
                    @Transactional
                    void execute() {
                    }
                }
                """)));
    }

    @Test
    void transactionalWithTimeoutPlaceholderIsRejected() {
        assertRejected("""
                import org.springframework.transaction.annotation.Transactional
                class TransactionalTimeoutPlaceholderImplementation {
                    @Transactional(timeoutString = '${poc.timeout}')
                    void execute() {
                    }
                }
                """);
    }

    @Test
    void transactionalWithQualifierPlaceholderIsRejected() {
        assertRejected("""
                import org.springframework.transaction.annotation.Transactional
                class TransactionalQualifierPlaceholderImplementation {
                    @Transactional('${poc.transactionManager}')
                    void execute() {
                    }
                }
                """);
    }

    @Test
    void transactionalWithTransactionManagerPlaceholderIsRejected() {
        assertRejected("""
                import org.springframework.transaction.annotation.Transactional
                class TransactionalTransactionManagerPlaceholderImplementation {
                    @Transactional(transactionManager = '${poc.transactionManager}')
                    void execute() {
                    }
                }
                """);
    }

    @Test
    void transactionalWithTransactionManagerSpelIsRejected() {
        assertRejected("""
                import org.springframework.transaction.annotation.Transactional
                class TransactionalTransactionManagerSpelImplementation {
                    @Transactional(transactionManager = '#{T(java.lang.Runtime).getRuntime().exec("id")}')
                    void execute() {
                    }
                }
                """);
    }

    @Test
    void transactionalPlaceholderAfterMetaAnnotationIsRejected() {
        assertRejected("""
                import org.springframework.transaction.annotation.Transactional
                import org.apache.syncope.core.spring.implementation.GroovyImplementationAnnotationsTest
                @GroovyImplementationAnnotationsTest.MetaTransactional
                class MetaTransactionalPlaceholderImplementation {
                    @Transactional(timeoutString = '${poc.timeout}')
                    void execute() {
                    }
                }
                """);
    }

    @Test
    void autowiredIsAllowed() {
        assertDoesNotThrow(() -> GroovyImplementationAnnotations.validate(compile(
                """
                import org.springframework.beans.factory.annotation.Autowired
                class AutowiredImplementation {
                    @Autowired
                    Object value
                }
                """)));
    }

    @Test
    void qualifierIsAllowed() {
        assertDoesNotThrow(() -> GroovyImplementationAnnotations.validate(compile(
                """
                import org.springframework.beans.factory.annotation.Qualifier
                class QualifierImplementation {
                    @Qualifier('test')
                    Object value
                }
                """)));
    }

    @Test
    void nonFrameworkAnnotationsAreAllowed() {
        assertDoesNotThrow(() -> GroovyImplementationAnnotations.validate(compile(
                """
                import org.apache.syncope.core.spring.implementation.SyncopeImplementation
                @SyncopeImplementation
                class SyncopeImplementationClass {
                    @Override
                    String toString() {
                        return 'x'
                    }
                }
                """)));
    }
}
