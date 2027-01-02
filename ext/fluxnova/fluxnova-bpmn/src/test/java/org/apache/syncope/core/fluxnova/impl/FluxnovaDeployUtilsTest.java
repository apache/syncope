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
package org.apache.syncope.core.fluxnova.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.apache.syncope.core.workflow.api.WorkflowException;
import org.junit.jupiter.api.Test;

class FluxnovaDeployUtilsTest {

    private static void validate(final String definition) {
        FluxnovaDeployUtils.validate(definition.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void validDefinition() {
        assertDoesNotThrow(() -> validate("""
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL">
                  <process id="valid" name="valid" isExecutable="true">
                    <startEvent id="theStart" />
                    <userTask id="theTask" name="keep-alive task" />
                    <endEvent id="theEnd" />
                  </process>
                </definitions>"""));
    }

    @Test
    void delegateServiceTaskAllowed() {
        assertDoesNotThrow(() -> validate("""
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                              xmlns:camunda="http://camunda.org/schema/1.0/bpmn">
                  <process id="valid" name="valid" isExecutable="true">
                    <startEvent id="theStart" />
                    <serviceTask id="theService" camunda:delegateExpression="${aDelegate}" />
                  </process>
                </definitions>"""));
    }

    @Test
    void classAttributeRejected() {
        WorkflowException ex = assertThrows(WorkflowException.class, () -> validate("""
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL">
                  <process id="invalid" name="invalid" isExecutable="true">
                    <serviceTask id="theService" class="org.example.Evil" />
                  </process>
                </definitions>"""));
        assertTrue(ex.getMessage().contains("Class-based implementation not allowed"));
    }

    @Test
    void shellTaskDefaultNamespaceRejected() {
        WorkflowException ex = assertThrows(WorkflowException.class, () -> validate("""
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL">
                  <process id="invalid" name="invalid" isExecutable="true">
                    <serviceTask id="shellEcho" type="shell" />
                  </process>
                </definitions>"""));
        assertTrue(ex.getMessage().contains("Shell Service Tasks are not allowed"));
    }

    @Test
    void shellTaskLegacyNamespaceRejected() {
        WorkflowException ex = assertThrows(WorkflowException.class, () -> validate("""
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:activiti="http://activiti.org/bpmn">
                  <process id="invalid" name="invalid" isExecutable="true">
                    <serviceTask id="shellEcho" activiti:type="shell" />
                  </process>
                </definitions>"""));
        assertTrue(ex.getMessage().contains("Shell Service Tasks are not allowed"));
    }

    @Test
    void shellTaskCamundaNamespaceRejected() {
        WorkflowException ex = assertThrows(WorkflowException.class, () -> validate("""
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:camunda="http://camunda.org/schema/1.0/bpmn">
                  <process id="invalid" name="invalid" isExecutable="true">
                    <serviceTask id="shellEcho" camunda:type="shell" />
                  </process>
                </definitions>"""));
        assertTrue(ex.getMessage().contains("Shell Service Tasks are not allowed"));
    }

    @Test
    void shellTaskCaseInsensitiveRejected() {
        WorkflowException ex = assertThrows(WorkflowException.class, () -> validate("""
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL">
                  <process id="invalid" name="invalid" isExecutable="true">
                    <serviceTask id="shellEcho" type="SHELL" />
                  </process>
                </definitions>"""));
        assertTrue(ex.getMessage().contains("Shell Service Tasks are not allowed"));
    }

    @Test
    void shellTaskRejectedOnOtherElements() {
        for (String element : new String[] { "sendTask", "businessRuleTask", "messageThrowEvent", "messageEndEvent" }) {
            WorkflowException ex = assertThrows(WorkflowException.class, () -> validate("""
                    <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                                 xmlns:camunda="http://camunda.org/schema/1.0/bpmn">
                      <process id="invalid" name="invalid" isExecutable="true">
                        <%s id="shellEcho" camunda:type="shell" />
                      </process>
                    </definitions>""".formatted(element)), element);
            assertTrue(ex.getMessage().contains("Shell Service Tasks are not allowed"));
        }
    }
}
