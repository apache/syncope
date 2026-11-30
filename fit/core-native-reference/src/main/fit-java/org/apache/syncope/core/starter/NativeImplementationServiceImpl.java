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

import jakarta.ws.rs.core.Response;
import java.util.Map;
import org.apache.syncope.common.lib.to.ImplementationTO;
import org.apache.syncope.common.lib.types.IdMImplementationType;
import org.apache.syncope.common.lib.types.IdRepoImplementationType;
import org.apache.syncope.common.lib.types.ImplementationEngine;
import org.apache.syncope.core.logic.ImplementationLogic;
import org.apache.syncope.core.rest.cxf.service.ImplementationServiceImpl;

/**
 * Native Image cannot compile Groovy sources at run time. The Core ITs create a handful of Groovy implementations
 * through the REST API: this service stores the equivalent compiled classes that are part of this FIT-only image,
 * leaving every Java implementation untouched.
 */
public class NativeImplementationServiceImpl extends ImplementationServiceImpl {

    private static final String IMPLEMENTATIONS = "org.apache.syncope.fit.core.reference.";

    private static final String INBOUND_CONF = "{\"_class\":\"" + IMPLEMENTATIONS + "TestPullRuleConf\","
            + "\"name\":\"" + IMPLEMENTATIONS + "TestPullRuleConf\"}";

    private static final String PUSH_CONF = "{\"_class\":\"" + IMPLEMENTATIONS + "TestPushRuleConf\","
            + "\"name\":\"" + IMPLEMENTATIONS + "TestPushRuleConf\"}";

    /**
     * Translations keyed by implementation type and key; only the Groovy bodies sent by the Core ITs are listed.
     */
    private static final Map<String, String> TRANSLATIONS = Map.ofEntries(
            Map.entry(IdRepoImplementationType.ITEM_TRANSFORMER + ":PrefixItemTransformer",
                    IMPLEMENTATIONS + "PrefixItemTransformer"),
            Map.entry(IdRepoImplementationType.COMMAND + ":GroovyCommand", IMPLEMENTATIONS + "GroovyCommand"),
            Map.entry(IdRepoImplementationType.MACRO_ACTIONS + ":ProcessBuilderMacroActions",
                    IMPLEMENTATIONS + "ProcessBuilderMacroActions"),
            Map.entry(IdRepoImplementationType.MACRO_ACTIONS + ":BashMacroActions",
                    IMPLEMENTATIONS + "BashMacroActions"),
            Map.entry(IdRepoImplementationType.LOGIC_ACTIONS + ":DoubleValueLogicActions",
                    IMPLEMENTATIONS + "DoubleValueLogicActions"),
            Map.entry(IdRepoImplementationType.LOGIC_ACTIONS + ":CustomAuditLogicActions",
                    IMPLEMENTATIONS + "CustomAuditLogicActions"),
            Map.entry(IdRepoImplementationType.DROPDOWN_VALUE_PROVIDER + ":TestDropdownValueProvider",
                    IMPLEMENTATIONS + "TestDropdownValueProvider"),
            Map.entry(IdMImplementationType.RECON_FILTER_BUILDER + ":TestReconFilterBuilder",
                    IMPLEMENTATIONS + "TestReconFilterBuilder"),
            Map.entry(IdMImplementationType.INBOUND_ACTIONS + ":AddResourcePullActions",
                    IMPLEMENTATIONS + "AddResourcePullActions"),
            Map.entry(IdMImplementationType.INBOUND_CORRELATION_RULE + ":TestPullRule", INBOUND_CONF),
            Map.entry(IdMImplementationType.PUSH_CORRELATION_RULE + ":TestPushRule", PUSH_CONF));

    public NativeImplementationServiceImpl(final ImplementationLogic logic) {
        super(logic);
    }

    protected static void translate(final ImplementationTO implementationTO) {
        if (implementationTO != null && implementationTO.getEngine() == ImplementationEngine.GROOVY) {
            String body = TRANSLATIONS.get(implementationTO.getType() + ":" + implementationTO.getKey());
            if (body != null) {
                implementationTO.setEngine(ImplementationEngine.JAVA);
                implementationTO.setBody(body);
            }
        }
    }

    @Override
    public Response create(final ImplementationTO implementationTO) {
        translate(implementationTO);
        return super.create(implementationTO);
    }

    @Override
    public Response update(final ImplementationTO implementationTO) {
        translate(implementationTO);
        return super.update(implementationTO);
    }
}
