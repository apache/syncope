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

import java.util.List;
import org.apache.syncope.core.logic.NativeAuditLogic;
import org.apache.syncope.core.provisioning.java.NativeAuditManager;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;

/**
 * Registers the FIT-only implementations resolved by name from the database at run time.
 */
public class NativeFitRuntimeHints implements RuntimeHintsRegistrar {

    private static final String PREFIX = "org.apache.syncope.fit.core.reference.";

    private static final List<String> IMPLEMENTATIONS = List.of(
            PREFIX + "AddResourcePullActions",
            PREFIX + "BashMacroActions",
            PREFIX + "CustomAuditLogicActions",
            PREFIX + "DoubleValueLogicActions",
            PREFIX + "GroovyCommand",
            PREFIX + "NativeGenerateRandomPasswordPropagationActions",
            PREFIX + "NativeSampleReportJobDelegate",
            PREFIX + "PrefixItemTransformer",
            PREFIX + "ProcessBuilderMacroActions",
            PREFIX + "TestDropdownValueProvider",
            PREFIX + "TestPullRule",
            PREFIX + "TestPushRule",
            PREFIX + "TestReconFilterBuilder");

    private static final List<String> CONFIGURATIONS = List.of(
            PREFIX + "SampleReportConf",
            PREFIX + "TestPullRuleConf",
            PREFIX + "TestPushRuleConf");

    @Override
    public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
        IMPLEMENTATIONS.forEach(className -> hints.reflection().registerTypeIfPresent(
                classLoader,
                className,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_DECLARED_METHODS));

        CONFIGURATIONS.forEach(className -> hints.reflection().registerTypeIfPresent(
                classLoader,
                className,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.ACCESS_DECLARED_FIELDS,
                MemberCategory.INVOKE_PUBLIC_METHODS));

        // CXF invokes the REST resource methods reflectively on the concrete service bean.
        hints.reflection().registerType(
                NativeImplementationServiceImpl.class,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);
        hints.reflection().registerType(
                NativeAuditLogic.class,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);
        hints.reflection().registerType(
                NativeAuditManager.class,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_PUBLIC_METHODS);

        // NativeAuditLogic enumerates the declared methods of the shared logic classes instead of
        // scanning the classpath, which is not possible for classes bundled in a native image.
        NativeAuditLogic.LOGIC_CLASS_NAMES.forEach(className -> hints.reflection().registerTypeIfPresent(
                classLoader,
                className,
                MemberCategory.INVOKE_DECLARED_METHODS));
    }
}
