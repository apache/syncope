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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Date;
import java.util.Optional;
import org.apache.syncope.common.lib.form.FormPropertyType;
import org.apache.syncope.common.lib.to.UserRequest;
import org.apache.syncope.core.fluxnova.support.DomainProcessEngine;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.provisioning.api.data.UserDataBinder;
import org.apache.syncope.core.workflow.api.WorkflowException;
import org.finos.fluxnova.bpm.engine.HistoryService;
import org.finos.fluxnova.bpm.engine.ManagementService;
import org.finos.fluxnova.bpm.engine.RuntimeService;
import org.finos.fluxnova.bpm.engine.TaskService;
import org.finos.fluxnova.bpm.engine.form.FormType;
import org.finos.fluxnova.bpm.engine.history.HistoricProcessInstance;
import org.finos.fluxnova.bpm.engine.history.HistoricProcessInstanceQuery;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.HistoricProcessInstanceEntity;
import org.finos.fluxnova.bpm.engine.runtime.ProcessInstance;
import org.finos.fluxnova.bpm.engine.task.Task;
import org.finos.fluxnova.bpm.engine.task.TaskQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FluxnovaUserRequestHandlerTest {

    private DomainProcessEngine engine;

    private RuntimeService runtimeService;

    private FluxnovaUserRequestHandler handler;

    @BeforeEach
    void setup() {
        engine = mock(DomainProcessEngine.class);
        runtimeService = mock(RuntimeService.class);
        when(engine.getRuntimeService()).thenReturn(runtimeService);

        handler = new FluxnovaUserRequestHandler(
                mock(UserDataBinder.class),
                "admin",
                engine,
                mock(UserDAO.class),
                mock(EntityFactory.class));
    }

    @Test
    void createProcessInstanceQuery() {
        ManagementService managementService = mock(ManagementService.class);
        when(engine.getManagementService()).thenReturn(managementService);
        when(managementService.getTableName(ExecutionEntity.class)).thenReturn("ACT_RU_EXECUTION");
        when(managementService.getTableName(HistoricProcessInstanceEntity.class)).thenReturn("ACT_HI_PROCINST");

        String all = handler.createProcessInstanceQuery(null).toString();
        assertTrue(all.contains("FROM ACT_RU_EXECUTION"));
        assertTrue(all.contains("LEFT JOIN ACT_HI_PROCINST"));
        assertTrue(all.contains("BUSINESS_KEY_ NOT LIKE 'userWorkflow:%'"));
        assertTrue(all.contains("PARENT_ID_ IS NULL"));

        String forUser = handler.createProcessInstanceQuery("userKey").toString();
        assertTrue(forUser.contains("AND E.BUSINESS_KEY_ LIKE '%:userKey'"));
    }

    @Test
    void getUserRequest() {
        UserDAO userDAO = mock(UserDAO.class);
        when(userDAO.findUsername("userKey")).thenReturn(Optional.of("username"));

        TaskService taskService = mock(TaskService.class);
        TaskQuery taskQuery = mock(TaskQuery.class);
        Task task = mock(Task.class);
        when(engine.getTaskService()).thenReturn(taskService);
        when(taskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.initializeFormKeys()).thenReturn(taskQuery);
        when(taskQuery.processInstanceId("processInstanceId")).thenReturn(taskQuery);
        when(taskQuery.singleResult()).thenReturn(task);

        when(task.getTaskDefinitionKey()).thenReturn("activity");
        when(task.getId()).thenReturn("taskId");
        when(task.getFormKey()).thenReturn("formKey");

        HistoryService historyService = mock(HistoryService.class);
        when(engine.getHistoryService()).thenReturn(historyService);
        HistoricProcessInstanceQuery historicQuery = mock(HistoricProcessInstanceQuery.class);
        when(historyService.createHistoricProcessInstanceQuery()).thenReturn(historicQuery);
        when(historicQuery.processInstanceId("executionId")).thenReturn(historicQuery);
        HistoricProcessInstance historicInstance = mock(HistoricProcessInstance.class);
        when(historicQuery.singleResult()).thenReturn(historicInstance);
        when(historicInstance.getStartTime()).thenReturn(new Date(1_000L));

        ProcessInstance processInstance = mock(ProcessInstance.class);
        when(processInstance.getBusinessKey()).thenReturn("process:userKey");
        when(processInstance.getId()).thenReturn("executionId");
        when(processInstance.getProcessInstanceId()).thenReturn("processInstanceId");

        FluxnovaUserRequestHandler customHandler = new FluxnovaUserRequestHandler(
                mock(UserDataBinder.class),
                "admin",
                engine,
                userDAO,
                mock(EntityFactory.class));

        UserRequest userRequest = customHandler.getUserRequest(processInstance);

        assertEquals("process", userRequest.getBpmnProcess());
        assertEquals("username", userRequest.getUsername());
        assertEquals("executionId", userRequest.getExecutionId());
        assertEquals("activity", userRequest.getActivityId());
        assertEquals("taskId", userRequest.getTaskId());
        assertTrue(userRequest.getHasForm());
        assertEquals(1_000L, userRequest.getStartTime().getTime());
    }

    @Test
    void getUserRequestWithoutForm() {
        UserDAO userDAO = mock(UserDAO.class);
        when(userDAO.findUsername("userKey")).thenReturn(Optional.empty());

        TaskService taskService = mock(TaskService.class);
        TaskQuery taskQuery = mock(TaskQuery.class);
        Task task = mock(Task.class);
        when(engine.getTaskService()).thenReturn(taskService);
        when(taskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.initializeFormKeys()).thenReturn(taskQuery);
        when(taskQuery.processInstanceId("processInstanceId")).thenReturn(taskQuery);
        when(taskQuery.singleResult()).thenReturn(task);
        when(task.getFormKey()).thenReturn(null);

        HistoryService historyService = mock(HistoryService.class);
        when(engine.getHistoryService()).thenReturn(historyService);
        HistoricProcessInstanceQuery historicQuery = mock(HistoricProcessInstanceQuery.class);
        when(historyService.createHistoricProcessInstanceQuery()).thenReturn(historicQuery);
        when(historicQuery.processInstanceId(null)).thenReturn(historicQuery);
        when(historicQuery.singleResult()).thenReturn(null);

        ProcessInstance processInstance = mock(ProcessInstance.class);
        when(processInstance.getBusinessKey()).thenReturn("process:userKey");
        when(processInstance.getProcessInstanceId()).thenReturn("processInstanceId");

        FluxnovaUserRequestHandler customHandler = new FluxnovaUserRequestHandler(
                mock(UserDataBinder.class),
                "admin",
                engine,
                userDAO,
                mock(EntityFactory.class));

        UserRequest userRequest = customHandler.getUserRequest(processInstance);

        assertNull(userRequest.getUsername());
        assertFalse(userRequest.getHasForm());
    }

    @Test
    void fromFluxnovaFormType() {
        assertEquals(FormPropertyType.String, from("string"));
        assertEquals(FormPropertyType.Long, from("long"));
        assertEquals(FormPropertyType.Enum, from("enum"));
        assertEquals(FormPropertyType.Date, from("date"));
        assertEquals(FormPropertyType.Boolean, from("boolean"));
        assertEquals(FormPropertyType.Dropdown, from("dropdown"));
        assertEquals(FormPropertyType.Password, from("password"));
        assertEquals(FormPropertyType.String, from("unknown"));

        FormType noName = mock(FormType.class);
        when(noName.getName()).thenReturn(null);
        assertEquals(FormPropertyType.String, FluxnovaUserRequestHandler.fromFluxnovaFormType(noName));
    }

    @Test
    void cancelMainProcess() {
        ProcessInstance processInstance = mock(ProcessInstance.class);
        when(processInstance.getProcessDefinitionKey()).thenReturn(FluxnovaRuntimeUtils.WF_PROCESS_ID);

        assertThrows(WorkflowException.class, () -> handler.cancel(processInstance, "reason"));

        verifyNoInteractions(runtimeService);
    }

    private static FormPropertyType from(final String fluxnovaType) {
        FormType formType = mock(FormType.class);
        when(formType.getName()).thenReturn(fluxnovaType);
        return FluxnovaUserRequestHandler.fromFluxnovaFormType(formType);
    }
}
