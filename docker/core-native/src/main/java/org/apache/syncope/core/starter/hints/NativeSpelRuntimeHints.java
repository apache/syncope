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

import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.core.env.AbstractEnvironment;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.web.context.support.StandardServletEnvironment;

/**
 * Registers reflection hints for the methods invoked by Spring Security through SpEL.
 *
 * <p>
 * Syncope guards several services with expressions such as
 * {@code @PreAuthorize("@environment.getProperty('keymaster.username') == authentication.name")}: SpEL evaluates the
 * {@code @environment} bean method reference through {@code ReflectiveMethodExecutor}, which needs the target methods
 * to be registered for reflection in a native image.
 * </p>
 */
public class NativeSpelRuntimeHints implements RuntimeHintsRegistrar {

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        // @environment.getProperty(...) is invoked on the runtime Environment implementation, but SpEL resolves the
        // method on the declaring class: register all of them, inherited methods included.
        hints.reflection().registerType(
                AbstractEnvironment.class,
                MemberCategory.INVOKE_PUBLIC_METHODS);
        hints.reflection().registerType(
                StandardEnvironment.class,
                MemberCategory.INVOKE_PUBLIC_METHODS);
        hints.reflection().registerType(
                StandardServletEnvironment.class,
                MemberCategory.INVOKE_PUBLIC_METHODS);
    }
}
