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
package org.apache.syncope.core.fluxnova;

import org.apache.syncope.common.keymaster.client.api.ConfParamOps;
import org.apache.syncope.core.fluxnova.api.UserRequestHandler;
import org.apache.syncope.core.fluxnova.impl.FluxnovaBpmnProcessManager;
import org.apache.syncope.core.fluxnova.impl.FluxnovaUserRequestHandler;
import org.apache.syncope.core.fluxnova.impl.FluxnovaUserWorkflowAdapter;
import org.apache.syncope.core.fluxnova.impl.FluxnovaWorkflowUtils;
import org.apache.syncope.core.fluxnova.support.AllowedBeansMap;
import org.apache.syncope.core.fluxnova.support.DomainProcessEngine;
import org.apache.syncope.core.fluxnova.support.DomainProcessEngineFactoryBean;
import org.apache.syncope.core.fluxnova.support.SandboxedJuelExpressionManager;
import org.apache.syncope.core.fluxnova.support.SandboxedScriptEngineResolver;
import org.apache.syncope.core.fluxnova.support.SandboxingBeanELResolver;
import org.apache.syncope.core.fluxnova.support.SyncopeFormTypes;
import org.apache.syncope.core.fluxnova.support.SyncopeIdentityProviderFactory;
import org.apache.syncope.core.fluxnova.support.SyncopeIdentityService;
import org.apache.syncope.core.fluxnova.task.AutoActivate;
import org.apache.syncope.core.fluxnova.task.Create;
import org.apache.syncope.core.fluxnova.task.Delete;
import org.apache.syncope.core.fluxnova.task.GenerateToken;
import org.apache.syncope.core.fluxnova.task.Notify;
import org.apache.syncope.core.fluxnova.task.PasswordReset;
import org.apache.syncope.core.fluxnova.task.Reactivate;
import org.apache.syncope.core.fluxnova.task.Suspend;
import org.apache.syncope.core.fluxnova.task.Update;
import org.apache.syncope.core.persistence.api.EncryptorManager;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.RealmDAO;
import org.apache.syncope.core.persistence.api.dao.RoleDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.provisioning.api.data.UserDataBinder;
import org.apache.syncope.core.provisioning.api.notification.NotificationManager;
import org.apache.syncope.core.provisioning.api.rules.RuleProvider;
import org.apache.syncope.core.spring.security.SecurityProperties;
import org.apache.syncope.core.workflow.api.UserWorkflowAdapter;
import org.finos.fluxnova.bpm.engine.ProcessEngineConfiguration;
import org.finos.fluxnova.bpm.engine.impl.cfg.IdGenerator;
import org.finos.fluxnova.bpm.engine.impl.persistence.StrongUuidGenerator;
import org.finos.fluxnova.bpm.engine.impl.scripting.engine.FluxnovaScriptEngineManager;
import org.finos.fluxnova.bpm.engine.spring.SpringProcessEngineConfiguration;
import org.jenkinsci.plugins.scriptsecurity.sandbox.Whitelist;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

@EnableConfigurationProperties(WorkflowFluxnovaProperties.class)
@Configuration(proxyBeanMethods = false)
public class FluxnovaWorkflowContext {

    @ConditionalOnMissingBean
    @Bean
    public FluxnovaBpmnProcessManager bpmnProcessManager(final DomainProcessEngine engine) {
        return new FluxnovaBpmnProcessManager(engine);
    }

    @ConditionalOnMissingBean
    @Bean
    public FluxnovaUserRequestHandler userRequestHandler(
            final SecurityProperties securityProperties,
            final UserDataBinder userDataBinder,
            final DomainProcessEngine engine,
            final UserDAO userDAO,
            final EntityFactory entityFactory) {

        return new FluxnovaUserRequestHandler(
                userDataBinder,
                securityProperties.getAdminUser(),
                engine,
                userDAO,
                entityFactory);
    }

    @ConditionalOnMissingBean
    @Bean
    public FluxnovaWorkflowUtils fluxnovaUtils(final DomainProcessEngine engine) {
        return new FluxnovaWorkflowUtils(engine);
    }

    @ConditionalOnMissingBean
    @Bean
    public IdGenerator idGenerator() {
        return new StrongUuidGenerator();
    }

    @ConditionalOnMissingBean
    @Bean
    @Scope("prototype")
    public SyncopeIdentityService syncopeIdentityService(final ConfigurableApplicationContext ctx) {
        return new SyncopeIdentityService(ctx);
    }

    @ConditionalOnMissingBean
    @Bean
    @Scope("prototype")
    public SpringProcessEngineConfiguration processEngineConfiguration(
            final WorkflowFluxnovaProperties props,
            final SyncopeIdentityService syncopeIdentityService,
            final IdGenerator idGenerator,
            final ConfigurableApplicationContext ctx,
            final Whitelist groovyWhitelist) {

        SpringProcessEngineConfiguration conf = new SpringProcessEngineConfiguration();
        conf.setDatabaseSchemaUpdate(ProcessEngineConfiguration.DB_SCHEMA_UPDATE_TRUE);
        conf.setIdentityService(syncopeIdentityService);
        conf.setIdentityProviderSessionFactory(new SyncopeIdentityProviderFactory(ctx));
        conf.setHistoryLevel(props.historyLevel());
        conf.setIdGenerator(idGenerator);
        // Syncope process definitions do not carry a historyTimeToLive element: disable the
        // engine-level enforcement, which would reject them at deploy time (ENGINE-12018)
        conf.setEnforceHistoryTimeToLive(false);
        conf.setFormTypes(new SyncopeFormTypes());

        AllowedBeansMap beans = new AllowedBeansMap(ctx);
        conf.setBeans(beans);
        // Public methods of any FluxnovaWorkflowUtils subclass registered as a Spring bean are allowed
        // in UEL expressions, so extensions can add custom workflow utilities without modifying
        // Syncope sources; they are resolved lazily to avoid creating beans while the engine is built.
        conf.setExpressionManager(
                new SandboxedJuelExpressionManager(beans, new SandboxingBeanELResolver(ctx)));
        conf.setScriptEngineResolver(new SandboxedScriptEngineResolver(
                new FluxnovaScriptEngineManager(), groovyWhitelist));

        return conf;
    }

    @ConditionalOnMissingBean
    @Bean
    public DomainProcessEngineFactoryBean domainProcessEngineFactoryBean(final ConfigurableApplicationContext ctx) {
        return new DomainProcessEngineFactoryBean(ctx);
    }

    @Bean
    public Resource userWorkflowDef(final WorkflowFluxnovaProperties props,
            final ResourceLoader resourceLoader) {
        return resourceLoader.getResource(props.getUserWorkflowDef());
    }

    @ConditionalOnMissingBean(name = "fluxnovaUWFAdapter")
    @Bean
    public UserWorkflowAdapter uwfAdapter(
            final UserDataBinder userDataBinder,
            final UserDAO userDAO,
            final RealmDAO realmDAO,
            final GroupDAO groupDAO,
            final RoleDAO roleDAO,
            final EntityFactory entityFactory,
            final SecurityProperties securityProperties,
            final RuleProvider ruleProvider,
            final DomainProcessEngine engine,
            final UserRequestHandler userRequestHandler,
            final ApplicationEventPublisher publisher,
            final EncryptorManager encryptorManager) {

        return new FluxnovaUserWorkflowAdapter(
                userDataBinder,
                userDAO,
                realmDAO,
                groupDAO,
                roleDAO,
                entityFactory,
                securityProperties,
                ruleProvider,
                engine,
                userRequestHandler,
                publisher,
                encryptorManager);
    }

    @ConditionalOnMissingBean
    @Bean
    public AutoActivate autoActivate(final UserDataBinder userDataBinder, final UserDAO userDAO) {
        return new AutoActivate(userDataBinder, userDAO);
    }

    @ConditionalOnMissingBean
    @Bean
    public Create create(final UserDataBinder userDataBinder, final EntityFactory entityFactory) {
        return new Create(userDataBinder, entityFactory);
    }

    @ConditionalOnMissingBean
    @Bean
    public Delete delete() {
        return new Delete();
    }

    @ConditionalOnMissingBean
    @Bean
    public GenerateToken generateToken(final ConfParamOps confParamOps) {
        return new GenerateToken(confParamOps);
    }

    @ConditionalOnMissingBean
    @Bean
    public Notify notify(final NotificationManager notificationManager) {
        return new Notify(notificationManager);
    }

    @ConditionalOnMissingBean
    @Bean
    public PasswordReset passwordReset(final UserDataBinder userDataBinder, final UserDAO userDAO) {
        return new PasswordReset(userDataBinder, userDAO);
    }

    @ConditionalOnMissingBean
    @Bean
    public Reactivate reactivate() {
        return new Reactivate();
    }

    @ConditionalOnMissingBean
    @Bean
    public Suspend suspend() {
        return new Suspend();
    }

    @ConditionalOnMissingBean
    @Bean
    public Update update(final UserDataBinder userDataBinder) {
        return new Update(userDataBinder);
    }
}
