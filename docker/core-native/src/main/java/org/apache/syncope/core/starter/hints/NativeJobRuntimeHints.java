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

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.util.ClassUtils;

/**
 * Registers reflection hints for the components which are not Spring beans but are instantiated at runtime through
 * {@code BeanFactory#createBean(Class)}: jobs, batch processes and push result handlers.
 *
 * <p>
 * Spring AOT only generates reflection metadata for bean definitions, so for such classes a native image has no
 * constructor metadata ({@code getDeclaredConstructors()} returns nothing, hence {@code No default constructor found})
 * and no field metadata ({@code getDeclaredFields()} returns nothing, so {@code @Autowired} field injection is silently
 * skipped). Superclasses are registered as well because the constructors and the {@code @Autowired} fields are declared
 * there (e.g. {@code Job#jobStatusDAO}, {@code TaskJob#domainHolder}).
 * </p>
 */
public class NativeJobRuntimeHints implements RuntimeHintsRegistrar {

    /**
     * Classes instantiated via {@code BeanFactory#createBean(Class)}.
     */
    private static final List<String> REFLECTIVELY_CREATED = List.of(
            "org.apache.syncope.core.provisioning.java.job.Job",
            "org.apache.syncope.core.provisioning.java.job.TaskJob",
            "org.apache.syncope.core.provisioning.java.job.AfterHandlingJob",
            "org.apache.syncope.core.provisioning.java.job.SystemLoadReporterJob",
            "org.apache.syncope.core.provisioning.java.job.notification.NotificationJob",
            "org.apache.syncope.core.provisioning.java.job.report.ReportJob",
            "org.apache.syncope.core.provisioning.java.pushpull.DefaultRealmPushResultHandler",
            "org.apache.syncope.core.rest.cxf.batch.BatchProcess");

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        Set<Class<?>> types = new LinkedHashSet<>();
        for (String className : REFLECTIVELY_CREATED) {
            for (Class<?> current = loadClass(className, classLoader);
                    current != null && current != Object.class;
                    current = current.getSuperclass()) {

                types.add(current);
            }
        }

        types.forEach(type -> hints.reflection().registerType(
                type,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.ACCESS_DECLARED_FIELDS,
                MemberCategory.INVOKE_PUBLIC_METHODS));
    }

    private static Class<?> loadClass(final String className, final ClassLoader classLoader) {
        try {
            return ClassUtils.forName(className, classLoader);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Could not load " + className, e);
        }
    }
}
