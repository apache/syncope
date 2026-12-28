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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import javax.sql.DataSource;
import org.apache.syncope.core.fluxnova.impl.FluxnovaWorkflowUtils;
import org.apache.syncope.core.fluxnova.support.AllowedBeansMap;
import org.apache.syncope.core.fluxnova.support.DomainProcessEngine;
import org.apache.syncope.core.fluxnova.support.SandboxedJuelExpressionManager;
import org.apache.syncope.core.fluxnova.support.SyncopeIdentityService;
import org.finos.fluxnova.bpm.engine.ProcessEngineException;
import org.finos.fluxnova.bpm.engine.delegate.JavaDelegate;
import org.finos.fluxnova.bpm.engine.delegate.VariableScope;
import org.finos.fluxnova.bpm.engine.impl.cfg.IdGenerator;
import org.finos.fluxnova.bpm.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.finos.fluxnova.bpm.engine.impl.context.Context;
import org.finos.fluxnova.bpm.engine.impl.delegate.DelegateInvocation;
import org.finos.fluxnova.bpm.engine.impl.el.ExpressionManager;
import org.finos.fluxnova.bpm.engine.impl.interceptor.DelegateInterceptor;
import org.finos.fluxnova.bpm.engine.spring.SpringProcessEngineConfiguration;
import org.jenkinsci.plugins.scriptsecurity.sandbox.Whitelist;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;

class FluxnovaWorkflowContextTest {

    @BeforeEach
    void setUp() throws Exception {
        ProcessEngineConfigurationImpl conf = mock(ProcessEngineConfigurationImpl.class);
        DelegateInterceptor interceptor = mock(DelegateInterceptor.class);
        doAnswer(inv -> {
            ((DelegateInvocation) inv.getArgument(0)).proceed();
            return null;
        }).when(interceptor).handleInvocation(any());
        when(conf.getDelegateInterceptor()).thenReturn(interceptor);
        Context.setProcessEngineConfiguration(conf);
    }

    @AfterEach
    void tearDown() {
        Context.removeProcessEngineConfiguration();
    }

    public static class CustomWorkflowUtils extends FluxnovaWorkflowUtils {

        CustomWorkflowUtils(final DomainProcessEngine engine) {
            super(engine);
        }

        public String custom() {
            return "custom";
        }
    }

    private final FluxnovaWorkflowContext workflowContext = new FluxnovaWorkflowContext();

    private final ConfigurableApplicationContext ctx = mock(ConfigurableApplicationContext.class);

    private SpringProcessEngineConfiguration build() {
        WorkflowFluxnovaProperties props = new WorkflowFluxnovaProperties();
        props.setHistoryLevel(WorkflowFluxnovaProperties.HISTORY_LEVEL_AUDIT);

        SyncopeIdentityService identityService = mock(SyncopeIdentityService.class);
        IdGenerator idGenerator = mock(IdGenerator.class);
        Whitelist groovyWhitelist = mock(Whitelist.class);

        return workflowContext.processEngineConfiguration(props, identityService, idGenerator, ctx, groovyWhitelist);
    }

    @Test
    void processEngineConfigurationSetsSandboxedExpressionManager() {
        SpringProcessEngineConfiguration conf = build();

        ExpressionManager expressionManager = conf.getExpressionManager();
        assertInstanceOf(SandboxedJuelExpressionManager.class, expressionManager);
        assertInstanceOf(AllowedBeansMap.class, conf.getBeans());

        ProcessEngineException ex = assertThrows(ProcessEngineException.class, () -> expressionManager.
                createExpression("${''['getClass']()['forName']('java.lang.Runtime')"
                        + "['getMethod']('getRuntime')['invoke'](null)['exec']('touch /tmp/sandbox') != null}").
                getValue(mock(VariableScope.class)));
        assertTrue(ex.getMessage().contains("Unknown method used in expression"), ex.getMessage());
    }

    @Test
    void processEngineConfigurationDoesNotInstantiateFluxnovaUtils() {
        build();

        verify(ctx, never()).getBeansOfType(FluxnovaWorkflowUtils.class);
    }

    @Test
    void processEngineConfigurationExposesAllowedBeans() {
        JavaDelegate bean = mock(JavaDelegate.class);
        when(ctx.containsBean("myJavaDelegate")).thenReturn(true);
        doReturn(JavaDelegate.class).when(ctx).getType("myJavaDelegate");
        when(ctx.getBean("myJavaDelegate")).thenReturn(bean);

        SpringProcessEngineConfiguration conf = build();

        assertTrue(conf.getBeans().containsKey("myJavaDelegate"));
    }

    @Test
    void processEngineConfigurationDoesNotExposeOtherBeans() {
        when(ctx.containsBean("dataSource")).thenReturn(true);
        doReturn(DataSource.class).when(ctx).getType("dataSource");

        SpringProcessEngineConfiguration conf = build();

        assertFalse(conf.getBeans().containsKey("dataSource"));
    }

    @Test
    void processEngineConfigurationResolvesFluxnovaUtilsLazily() {
        FluxnovaWorkflowUtils fluxnovaUtils = new FluxnovaWorkflowUtils(mock(DomainProcessEngine.class));
        when(ctx.containsBean("fluxnovaUtils")).thenReturn(true);
        doReturn(FluxnovaWorkflowUtils.class).when(ctx).getType("fluxnovaUtils");
        when(ctx.getBean("fluxnovaUtils")).thenReturn(fluxnovaUtils);

        SpringProcessEngineConfiguration conf = build();

        assertSame(fluxnovaUtils, conf.getBeans().get("fluxnovaUtils"));
    }

    @Test
    void processEngineConfigurationAllowsCustomFluxnovaUtilsSubclassMethods() {
        CustomWorkflowUtils customUtils = new CustomWorkflowUtils(mock(DomainProcessEngine.class));
        when(ctx.containsBean("customUtils")).thenReturn(true);
        doReturn(CustomWorkflowUtils.class).when(ctx).getType("customUtils");
        when(ctx.getBean("customUtils")).thenReturn(customUtils);
        when(ctx.getBeansOfType(FluxnovaWorkflowUtils.class)).thenReturn(Map.of("customUtils", customUtils));

        SpringProcessEngineConfiguration conf = build();
        VariableScope scope = mock(VariableScope.class);
        when(scope.hasVariable(anyString())).thenReturn(false);

        assertEquals("custom", conf.getExpressionManager().createExpression("${customUtils.custom()}").
                getValue(scope));
    }
}
