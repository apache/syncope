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
package org.apache.syncope.core.fluxnova.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.common.lib.to.UserTO;
import org.apache.syncope.core.fluxnova.impl.FluxnovaWorkflowUtils;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.finos.fluxnova.bpm.engine.ProcessEngineException;
import org.finos.fluxnova.bpm.engine.delegate.VariableScope;
import org.finos.fluxnova.bpm.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.finos.fluxnova.bpm.engine.impl.context.Context;
import org.finos.fluxnova.bpm.engine.impl.delegate.DelegateInvocation;
import org.finos.fluxnova.bpm.engine.impl.interceptor.DelegateInterceptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationContext;

class SandboxedJuelExpressionManagerTest {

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

    private static VariableScope variableScope(final Map<String, Object> variables) {
        VariableScope scope = mock(VariableScope.class);
        when(scope.hasVariable(anyString())).thenAnswer(inv -> variables.containsKey(inv.getArgument(0)));
        when(scope.getVariable(anyString())).thenAnswer(inv -> variables.get(inv.getArgument(0)));
        return scope;
    }

    private static VariableScope emptyVariableScope() {
        return mock(VariableScope.class);
    }

    /**
     * JUEL treats backslashes inside string literals as escape characters, so Windows paths must be
     * normalised before being embedded in an expression.
     */
    private static String juelPath(final Path path) {
        return path.toString().replace('\\', '/');
    }

    @TempDir
    private Path tempDir;

    private final SandboxedJuelExpressionManager expressionManager = new SandboxedJuelExpressionManager(
            new HashMap<>(), new SandboxingBeanELResolver(mock(ApplicationContext.class)));

    private Object evaluate(final String expression, final VariableScope variableScope) {
        return expressionManager.createExpression(expression).getValue(variableScope);
    }

    @Test
    void blocksBracketNotationPayload() {
        Path target = tempDir.resolve("bracket-notation");
        String expression = "${''['getClass']()['forName']('java.lang.Runtime')"
                + "['getMethod']('getRuntime')['invoke'](null)['exec']('touch " + juelPath(target) + "') != null}";

        ProcessEngineException ex = assertThrows(ProcessEngineException.class,
                () -> evaluate(expression, emptyVariableScope()));
        assertTrue(ex.getMessage().contains("Unknown method used in expression"), ex.getMessage());
        assertFalse(Files.exists(target));
    }

    @Test
    void blocksDotNotationPayload() {
        Path target = tempDir.resolve("dot-notation");
        String expression = "${''.getClass().forName('java.lang.Runtime')"
                + ".getMethod('getRuntime').invoke(null).exec('touch " + juelPath(target) + "') != null}";

        ProcessEngineException ex = assertThrows(ProcessEngineException.class,
                () -> evaluate(expression, emptyVariableScope()));
        assertTrue(ex.getMessage().contains("Unknown method used in expression"), ex.getMessage());
        assertFalse(Files.exists(target));
    }

    @Test
    void blocksHashNotationPayload() {
        Path target = tempDir.resolve("hash-notation");
        String expression = "#{\"\".getClass().forName(\"java.lang.Runtime\")"
                + ".getMethod(\"getRuntime\").invoke(null).exec(\"touch " + juelPath(target) + "\").toString()}";

        ProcessEngineException ex = assertThrows(ProcessEngineException.class,
                () -> evaluate(expression, emptyVariableScope()));
        assertTrue(ex.getMessage().contains("Unknown method used in expression"), ex.getMessage());
        assertFalse(Files.exists(target));
    }

    @Test
    void blocksPayloadWithClosingBraceInStringLiteral() {
        Path target = tempDir.resolve("closing-brace");
        String expression = "${'}'.concat(\"\".getClass().forName(\"java.lang.Runtime\")"
                + ".getMethod(\"getRuntime\").invoke(null).exec(\"touch " + juelPath(target) + "\").toString())}";

        ProcessEngineException ex = assertThrows(ProcessEngineException.class,
                () -> evaluate(expression, emptyVariableScope()));
        assertTrue(ex.getMessage().contains("Unknown method used in expression"), ex.getMessage());
        assertFalse(Files.exists(target));
    }

    @Test
    void blocksDoubleQuotedPayloadWithMultilineArgument() {
        Path target = tempDir.resolve("multiline");
        String expression = "${\"\".getClass().forName(\"java.lang.Runtime\")"
                + ".getMethod(\"getRuntime\").invoke(null).exec(\"touch\n" + juelPath(target) + "\") != null}";

        ProcessEngineException ex = assertThrows(ProcessEngineException.class,
                () -> evaluate(expression, emptyVariableScope()));
        assertTrue(ex.getMessage().contains("Unknown method used in expression"), ex.getMessage());
        assertFalse(Files.exists(target));
    }

    @Test
    void blocksClassProperty() {
        ProcessEngineException ex = assertThrows(ProcessEngineException.class,
                () -> evaluate("${''.class}", emptyVariableScope()));
        assertTrue(ex.getMessage().contains("Unknown property used in expression"), ex.getMessage());
    }

    @Test
    void blocksGetClassOnWhitelistedType() {
        UserTO userTO = new UserTO();

        ProcessEngineException ex = assertThrows(ProcessEngineException.class, () -> evaluate(
                "${userTO.getClass()}", variableScope(Map.of("userTO", userTO))));
        assertTrue(ex.getMessage().contains("Unknown method used in expression"), ex.getMessage());
    }

    @Test
    void blocksClassPropertyOnWhitelistedType() {
        UserTO userTO = new UserTO();

        assertThrows(ProcessEngineException.class,
                () -> evaluate("${userTO.class}", variableScope(Map.of("userTO", userTO))));
    }

    @Test
    void blocksNonWhitelistedMethod() {
        VariableScope variables = variableScope(Map.of("obj", new Object()));

        assertThrows(ProcessEngineException.class, () -> evaluate("${obj.toString()}", variables));
    }

    @Test
    void allowsStringAndCollectionMethods() {
        UserTO userTO = new UserTO();
        userTO.setUsername("admin");

        VariableScope variables = variableScope(Map.of(
                "userTO", userTO,
                "list", new ArrayList<>(List.of("a", "b")),
                "map", new HashMap<>(Map.of("k", "v"))));

        assertEquals(5, ((Number) evaluate("${userTO.username.length()}", variables)).intValue());
        assertEquals("ADMIN", evaluate("${userTO.username.toUpperCase()}", variables));
        assertEquals(0, ((Number) evaluate("${userTO.plainAttrs.size()}", variables)).intValue());
        assertEquals(2, ((Number) evaluate("${list.size()}", variables)).intValue());
        assertEquals("a", evaluate("${list.get(0)}", variables));
        assertEquals(1, ((Number) evaluate("${map.size()}", variables)).intValue());
        assertEquals("v", evaluate("${map.get('k')}", variables));
        assertEquals(Boolean.TRUE, evaluate("${map.containsKey('k')}", variables));
    }

    @Test
    void blocksReflectionOnStringAndCollectionTypes() {
        VariableScope variables = variableScope(Map.of(
                "list", new ArrayList<>(List.of("a")),
                "map", new HashMap<>(Map.of("k", "v"))));

        for (String expression : List.of(
                "${'abc'.getClass()}",
                "${list.getClass()}",
                "${map.getClass()}",
                "${list.getClass().forName('java.lang.Runtime')}")) {

            ProcessEngineException ex = assertThrows(ProcessEngineException.class,
                    () -> evaluate(expression, variables), expression);
            assertTrue(ex.getMessage().contains("Unknown method used in expression"), ex.getMessage());
        }
    }

    @Test
    void allowsPropertyAndMapKeyAccess() {
        UserTO userTO = new UserTO();
        userTO.setUsername("admin");

        VariableScope variables = variableScope(Map.of(
                "userTO", userTO,
                "map", new HashMap<>(Map.of("k", "v"))));

        assertEquals("admin", evaluate("${userTO.username}", variables));
        assertTrue(evaluate("${userTO.plainAttrs}", variables) instanceof Set);
        assertEquals("v", evaluate("${map['k']}", variables));
    }

    @Test
    void blocksRuntimeBaseType() {
        VariableScope variables = variableScope(Map.of("runtime", Runtime.getRuntime()));

        ProcessEngineException ex = assertThrows(ProcessEngineException.class,
                () -> evaluate("${runtime.exec('echo sandbox')}", variables));
        assertTrue(ex.getMessage().contains("Unknown method used in expression"), ex.getMessage());
    }

    @Test
    void allowsUserMethods() {
        User user = mock(User.class);
        when(user.checkToken("token")).thenReturn(true);
        when(user.getUsername()).thenReturn("admin");

        VariableScope variables = variableScope(Map.of("user", user, "token", "token"));
        assertEquals(true, evaluate("${user.checkToken(token)}", variables));
        assertEquals("admin", evaluate("${user.getUsername()}", variables));
    }

    @Test
    void allowsUserTOProperty() {
        UserTO userTO = new UserTO();
        userTO.setUsername("admin");

        assertEquals("admin", evaluate("${userTO.username}",
                variableScope(Map.of("userTO", userTO))));
    }

    @Test
    void allowsUserCRAndUserURApproval() {
        VariableScope variables = variableScope(Map.of(
                "userCR", new UserCR(),
                "userUR", new UserUR()));

        assertEquals(false, evaluate("${userCR.requiresApproval()}", variables));
        assertEquals(false, evaluate("${userUR.requiresApproval()}", variables));
    }

    @Test
    void allowsFluxnovaUtilsMethod() {
        FluxnovaWorkflowUtils fluxnovaUtils = new FluxnovaWorkflowUtils(mock(DomainProcessEngine.class));
        UserTO userTO = new UserTO();

        assertEquals(false, evaluate("${fluxnovaUtils.isUserIngroup(userTO, 'group')}",
                variableScope(Map.of("fluxnovaUtils", fluxnovaUtils, "userTO", userTO))));
    }

    @Test
    void allowsFluxnovaUtilsResolvedLazilyFromApplicationContext() {
        FluxnovaWorkflowUtils fluxnovaUtils = new FluxnovaWorkflowUtils(mock(DomainProcessEngine.class));
        ApplicationContext ctx = mock(ApplicationContext.class);
        when(ctx.containsBean("fluxnovaUtils")).thenReturn(true);
        doReturn(FluxnovaWorkflowUtils.class).when(ctx).getType("fluxnovaUtils");
        when(ctx.getBean("fluxnovaUtils")).thenReturn(fluxnovaUtils);

        SandboxedJuelExpressionManager manager = new SandboxedJuelExpressionManager(
                new AllowedBeansMap(ctx), new SandboxingBeanELResolver(ctx));
        UserTO userTO = new UserTO();

        assertEquals(false,
                manager.createExpression("${fluxnovaUtils.isUserIngroup(userTO, 'groupForWorkflowOptIn')}").
                        getValue(variableScope(Map.of("userTO", userTO))));
    }

    @Test
    void allowsCustomFluxnovaUtilsSubclassMethod() {
        CustomWorkflowUtils customUtils = new CustomWorkflowUtils(mock(DomainProcessEngine.class));
        ApplicationContext ctx = mock(ApplicationContext.class);
        when(ctx.containsBean("customUtils")).thenReturn(true);
        doReturn(CustomWorkflowUtils.class).when(ctx).getType("customUtils");
        when(ctx.getBean("customUtils")).thenReturn(customUtils);
        when(ctx.getBeansOfType(FluxnovaWorkflowUtils.class)).thenReturn(Map.of("customUtils", customUtils));

        SandboxedJuelExpressionManager manager = new SandboxedJuelExpressionManager(
                new AllowedBeansMap(ctx), new SandboxingBeanELResolver(ctx));

        assertEquals("custom", manager.createExpression("${customUtils.custom()}").
                getValue(emptyVariableScope()));
    }

    @Test
    void doesNotResolveFluxnovaUtilsBeansBeforeEvaluation() {
        ApplicationContext ctx = mock(ApplicationContext.class);
        new SandboxingBeanELResolver(ctx);

        verifyNoInteractions(ctx);
    }
}
