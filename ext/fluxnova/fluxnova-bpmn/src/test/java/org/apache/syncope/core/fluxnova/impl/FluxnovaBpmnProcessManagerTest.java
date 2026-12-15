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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.syncope.common.lib.to.BpmnProcess;
import org.apache.syncope.core.fluxnova.support.DomainProcessEngine;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.workflow.api.WorkflowException;
import org.finos.fluxnova.bpm.engine.RepositoryService;
import org.finos.fluxnova.bpm.engine.repository.Deployment;
import org.finos.fluxnova.bpm.engine.repository.DeploymentBuilder;
import org.finos.fluxnova.bpm.engine.repository.ProcessDefinition;
import org.finos.fluxnova.bpm.engine.repository.ProcessDefinitionQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FluxnovaBpmnProcessManagerTest {

    private DomainProcessEngine engine;

    private RepositoryService repositoryService;

    private ProcessDefinitionQuery processDefinitionQuery;

    private FluxnovaBpmnProcessManager manager;

    @BeforeEach
    void setup() {
        engine = mock(DomainProcessEngine.class);
        repositoryService = mock(RepositoryService.class);
        processDefinitionQuery = mock(ProcessDefinitionQuery.class);

        when(engine.getRepositoryService()).thenReturn(repositoryService);
        when(repositoryService.createProcessDefinitionQuery()).thenReturn(processDefinitionQuery);
        when(processDefinitionQuery.latestVersion()).thenReturn(processDefinitionQuery);
        when(processDefinitionQuery.processDefinitionKey(anyString())).thenReturn(processDefinitionQuery);
        when(processDefinitionQuery.deploymentId(anyString())).thenReturn(processDefinitionQuery);

        manager = new FluxnovaBpmnProcessManager(engine);
    }

    @Test
    void getProcesses() {
        ProcessDefinition procDef = mock(ProcessDefinition.class);
        when(procDef.getKey()).thenReturn(FluxnovaRuntimeUtils.WF_PROCESS_ID);
        when(procDef.getName()).thenReturn("User workflow");

        ProcessDefinition other = mock(ProcessDefinition.class);
        when(other.getKey()).thenReturn("otherProcess");
        when(other.getName()).thenReturn("Other");

        when(processDefinitionQuery.list()).thenReturn(List.of(procDef, other));

        List<BpmnProcess> processes = manager.getProcesses();

        assertEquals(2, processes.size());
        assertEquals(FluxnovaRuntimeUtils.WF_PROCESS_ID, processes.getFirst().getKey());
        assertEquals("User workflow", processes.getFirst().getName());
        assertTrue(processes.getFirst().isUserWorkflow());
        assertEquals("otherProcess", processes.get(1).getKey());
        assertEquals("Other", processes.get(1).getName());
        assertTrue(!processes.get(1).isUserWorkflow());
    }

    @Test
    void exportProcess() throws IOException {
        ProcessDefinition procDef = mock(ProcessDefinition.class);
        when(procDef.getDeploymentId()).thenReturn("deployment");
        when(procDef.getResourceName()).thenReturn("process.bpmn20.xml");
        when(processDefinitionQuery.singleResult()).thenReturn(procDef);
        when(repositoryService.getResourceAsStream("deployment", "process.bpmn20.xml")).
                thenReturn(new ByteArrayInputStream("<bpmn/>".getBytes(StandardCharsets.UTF_8)));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        manager.exportProcess(FluxnovaRuntimeUtils.WF_PROCESS_ID, out);

        assertArrayEquals("<bpmn/>".getBytes(StandardCharsets.UTF_8), out.toByteArray());
    }

    @Test
    void exportProcessNotFound() {
        when(processDefinitionQuery.singleResult()).thenReturn(null);

        assertThrows(
                NotFoundException.class,
                () -> manager.exportProcess("missing", mock(OutputStream.class)));
    }

    @Test
    void exportDiagram() throws IOException {
        ProcessDefinition procDef = mock(ProcessDefinition.class);
        when(procDef.getId()).thenReturn("procDefId");
        when(processDefinitionQuery.singleResult()).thenReturn(procDef);
        when(repositoryService.getProcessDiagram("procDefId")).
                thenReturn(new ByteArrayInputStream("pngdata".getBytes(StandardCharsets.UTF_8)));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        manager.exportDiagram(FluxnovaRuntimeUtils.WF_PROCESS_ID, out);

        assertArrayEquals("pngdata".getBytes(StandardCharsets.UTF_8), out.toByteArray());
    }

    @Test
    void exportDiagramRenderedFromDefinition() throws IOException {
        ProcessDefinition procDef = mock(ProcessDefinition.class);
        when(procDef.getId()).thenReturn("procDefId");
        when(procDef.getDeploymentId()).thenReturn("deployment");
        when(procDef.getResourceName()).thenReturn("process.bpmn20.xml");
        when(processDefinitionQuery.singleResult()).thenReturn(procDef);

        String bpmn = """
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                             xmlns:omgdc="http://www.omg.org/spec/DD/20100524/DC"
                             xmlns:omgdi="http://www.omg.org/spec/DD/20100524/DI"
                             targetNamespace="http://syncope.apache.org/processdef">
                  <process id="p" isExecutable="true">
                    <startEvent id="start" name="Start"/>
                    <sequenceFlow id="flow" sourceRef="start" targetRef="end"/>
                    <endEvent id="end" name="End"/>
                  </process>
                  <bpmndi:BPMNDiagram id="diagram">
                    <bpmndi:BPMNPlane id="plane" bpmnElement="p">
                      <bpmndi:BPMNShape id="start_shape" bpmnElement="start">
                        <omgdc:Bounds x="10" y="10" width="36" height="36"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNShape id="end_shape" bpmnElement="end">
                        <omgdc:Bounds x="150" y="10" width="36" height="36"/>
                      </bpmndi:BPMNShape>
                      <bpmndi:BPMNEdge id="flow_edge" bpmnElement="flow">
                        <omgdi:waypoint x="46" y="28"/>
                        <omgdi:waypoint x="150" y="28"/>
                      </bpmndi:BPMNEdge>
                    </bpmndi:BPMNPlane>
                  </bpmndi:BPMNDiagram>
                </definitions>
                """;
        when(repositoryService.getResourceAsStream("deployment", "process.bpmn20.xml")).
                thenReturn(new ByteArrayInputStream(bpmn.getBytes(StandardCharsets.UTF_8)));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        manager.exportDiagram(FluxnovaRuntimeUtils.WF_PROCESS_ID, out);

        byte[] png = out.toByteArray();
        assertTrue(png.length > 8);
        assertEquals((byte) 0x89, png[0]);
        assertEquals('P', png[1]);
        assertEquals('N', png[2]);
        assertEquals('G', png[3]);
    }

    @Test
    void importProcess() {
        ProcessDefinition procDef = mock(ProcessDefinition.class);
        when(procDef.getKey()).thenReturn("process");
        when(processDefinitionQuery.singleResult()).thenReturn(null).thenReturn(procDef);

        Deployment deployment = mock(Deployment.class);
        when(deployment.getId()).thenReturn("newDeployment");
        DeploymentBuilder deploymentBuilder = mock(DeploymentBuilder.class);
        when(repositoryService.createDeployment()).thenReturn(deploymentBuilder);
        when(deploymentBuilder.addInputStream(anyString(), any(InputStream.class))).thenReturn(deploymentBuilder);
        when(deploymentBuilder.deploy()).thenReturn(deployment);

        manager.importProcess("process", "<bpmn/>");

        verify(repositoryService).createDeployment();
        verify(deploymentBuilder).deploy();
    }

    @Test
    void importProcessWithMismatchingKey() {
        ProcessDefinition procDef = mock(ProcessDefinition.class);
        when(procDef.getKey()).thenReturn("anotherProcess");
        when(processDefinitionQuery.singleResult()).thenReturn(null).thenReturn(procDef);

        Deployment deployment = mock(Deployment.class);
        when(deployment.getId()).thenReturn("newDeployment");
        DeploymentBuilder deploymentBuilder = mock(DeploymentBuilder.class);
        when(repositoryService.createDeployment()).thenReturn(deploymentBuilder);
        when(deploymentBuilder.addInputStream(anyString(), any(InputStream.class))).thenReturn(deploymentBuilder);
        when(deploymentBuilder.deploy()).thenReturn(deployment);

        assertThrows(
                WorkflowException.class,
                () -> manager.importProcess("process", "<bpmn/>"));
    }

    @Test
    void deleteMainProcess() {
        assertThrows(WorkflowException.class, () -> manager.deleteProcess(FluxnovaRuntimeUtils.WF_PROCESS_ID));

        verifyNoInteractions(repositoryService);
    }

    @Test
    void deleteProcess() {
        ProcessDefinition procDef = mock(ProcessDefinition.class);
        when(procDef.getDeploymentId()).thenReturn("deployment");
        when(processDefinitionQuery.list()).thenReturn(List.of(procDef));

        manager.deleteProcess("process");

        verify(repositoryService).deleteDeployment("deployment", true);
    }
}
