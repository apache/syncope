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
package org.apache.syncope.fit.core.reference;

import java.util.List;
import javax.cache.Cache;
import org.apache.syncope.core.logic.ImplementationLogic;
import org.apache.syncope.core.logic.NativeAuditLogic;
import org.apache.syncope.core.persistence.api.DomainHolder;
import org.apache.syncope.core.persistence.api.dao.AnySearchDAO;
import org.apache.syncope.core.persistence.api.dao.AuditConfDAO;
import org.apache.syncope.core.persistence.api.dao.AuditEventDAO;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.provisioning.api.AuditEventProcessor;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.ImplementationLookup;
import org.apache.syncope.core.provisioning.api.data.AuditDataBinder;
import org.apache.syncope.core.provisioning.java.NativeAuditManager;
import org.apache.syncope.core.starter.NativeCustomJWTSSOProvider;
import org.apache.syncope.core.starter.NativeFitBeanFactoryPostProcessor;
import org.apache.syncope.core.starter.NativeFitContentLoader;
import org.apache.syncope.core.starter.NativeFitImplementationLookup;
import org.apache.syncope.core.starter.NativeFitRuntimeHints;
import org.apache.syncope.core.starter.NativeImplementationServiceImpl;
import org.apache.syncope.core.workflow.api.UserWorkflowAdapter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.core.task.AsyncTaskExecutor;

/**
 * FIT-only auto-configuration for the native Core image: it supplies the static factories used by
 * {@link NativeFitBeanFactoryPostProcessor} to replace the shared FIT definitions before Spring AOT processes
 * the context, so the generated native code matches the classes actually instantiated at run time.
 */
@Configuration(proxyBeanMethods = false)
@ImportRuntimeHints(NativeFitRuntimeHints.class)
public class NativeFitContext {

    @Bean
    public static BeanFactoryPostProcessor nativeFitBeanFactoryPostProcessor() {
        return new NativeFitBeanFactoryPostProcessor();
    }

    public static NativeCustomJWTSSOProvider nativeCustomJWTSSOProvider(final AnySearchDAO anySearchDAO) {
        return new NativeCustomJWTSSOProvider(anySearchDAO);
    }

    public static NativeImplementationServiceImpl nativeImplementationService(
            final ImplementationLogic implementationLogic) {

        return new NativeImplementationServiceImpl(implementationLogic);
    }

    public static ImplementationLookup nativeFitImplementationLookup(
            final DomainHolder<?> domainHolder,
            final UserWorkflowAdapter uwf,
            final ObjectProvider<EnableFlowableForTestUsers> enableFlowableForTestUsers) {

        return new NativeFitImplementationLookup(
                new ITImplementationLookup(domainHolder, uwf, enableFlowableForTestUsers));
    }

    public static NativeFitContentLoader nativeFitContentLoader(final DomainHolder<?> domainHolder) {
        return new NativeFitContentLoader(domainHolder);
    }

    public static NativeAuditManager nativeAuditManager(
            final AuditConfDAO auditConfDAO,
            final AuditEventDAO auditEventDAO,
            final EntityFactory entityFactory,
            final List<AuditEventProcessor> auditEventProcessors,
            @Qualifier("auditManagerThreadExecutor") final AsyncTaskExecutor taskExecutor,
            @Qualifier(AuditManager.CACHE) final Cache<String, Boolean> availabilityCache) {

        return new NativeAuditManager(
                auditConfDAO, auditEventDAO, entityFactory, auditEventProcessors, taskExecutor, availabilityCache);
    }

    public static NativeAuditLogic nativeAuditLogic(
            final AuditConfDAO auditConfDAO,
            final AuditEventDAO auditEventDAO,
            final ExternalResourceDAO resourceDAO,
            final EntityFactory entityFactory,
            final ImplementationLookup implementationLookup,
            final AuditDataBinder binder,
            final AuditManager auditManager) {

        return new NativeAuditLogic(
                auditConfDAO,
                auditEventDAO,
                resourceDAO,
                entityFactory,
                implementationLookup,
                binder,
                auditManager);
    }
}
