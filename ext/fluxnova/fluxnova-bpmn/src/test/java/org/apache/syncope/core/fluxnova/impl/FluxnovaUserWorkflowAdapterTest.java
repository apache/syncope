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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.finos.fluxnova.bpm.model.bpmn.Bpmn;
import org.finos.fluxnova.bpm.model.bpmn.BpmnModelInstance;
import org.finos.fluxnova.bpm.model.bpmn.instance.ExclusiveGateway;
import org.finos.fluxnova.bpm.model.bpmn.instance.Process;
import org.junit.jupiter.api.Test;

class FluxnovaUserWorkflowAdapterTest {

    @Test
    void navigateAvailableTasksWithoutOutgoingElements() {
        String xml = """
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             targetNamespace="http://syncope.apache.org/processdef">
                  <process id="test" isExecutable="true">
                    <startEvent id="start"/>
                    <sequenceFlow id="flow1" sourceRef="start" targetRef="gateway"/>
                    <exclusiveGateway id="gateway"/>
                    <sequenceFlow id="flow2" sourceRef="gateway" targetRef="update"/>
                    <sequenceFlow id="flow3" sourceRef="gateway" targetRef="suspend"/>
                    <userTask id="update"/>
                    <userTask id="suspend"/>
                  </process>
                </definitions>
                """;

        BpmnModelInstance modelInstance = Bpmn.readModelFromStream(
                new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        Process process = modelInstance.getModelElementById("test");
        ExclusiveGateway gateway = modelInstance.getModelElementById("gateway");

        List<String> availableTasks = new ArrayList<>();
        FluxnovaUserWorkflowAdapter.navigateAvailableTasks(process, gateway, availableTasks);

        assertEquals(2, availableTasks.size());
        assertTrue(availableTasks.contains("update"));
        assertTrue(availableTasks.contains("suspend"));
    }
}
