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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import org.apache.syncope.common.lib.to.BpmnProcess;
import org.apache.syncope.core.fluxnova.api.BpmnProcessManager;
import org.apache.syncope.core.fluxnova.support.DomainProcessEngine;
import org.apache.syncope.core.fluxnova.support.FluxnovaDiagramRenderer;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.workflow.api.WorkflowException;
import org.finos.fluxnova.bpm.engine.ProcessEngineException;
import org.finos.fluxnova.bpm.engine.repository.Deployment;
import org.finos.fluxnova.bpm.engine.repository.ProcessDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = { Throwable.class })
public class FluxnovaBpmnProcessManager implements BpmnProcessManager {

    protected static final Logger LOG = LoggerFactory.getLogger(BpmnProcessManager.class);

    protected final DomainProcessEngine engine;

    public FluxnovaBpmnProcessManager(final DomainProcessEngine engine) {
        this.engine = engine;
    }

    @Override
    public List<BpmnProcess> getProcesses() {
        try {
            return engine.getRepositoryService().createProcessDefinitionQuery().latestVersion().list().stream().
                    map(procDef -> {
                        BpmnProcess defTO = new BpmnProcess();
                        defTO.setKey(procDef.getKey());
                        defTO.setName(procDef.getName());
                        defTO.setUserWorkflow(FluxnovaRuntimeUtils.WF_PROCESS_ID.equals(procDef.getKey()));
                        return defTO;
                    }).toList();
        } catch (ProcessEngineException e) {
            throw new WorkflowException("While listing available process definitions", e);
        }
    }

    protected ProcessDefinition getLatestProcDef(final String key) {
        ProcessDefinition procDef = FluxnovaRuntimeUtils.getLatestProcDefByKey(engine, key);
        if (procDef == null) {
            throw new NotFoundException("Workflow process definition for " + key);
        }
        return procDef;
    }

    protected void exportProcessResource(final String deploymentId, final String resourceName, final OutputStream os) {
        try (InputStream procDefIS = engine.getRepositoryService().getResourceAsStream(deploymentId, resourceName)) {
            procDefIS.transferTo(os);
        } catch (IOException e) {
            LOG.error("While exporting {}", resourceName, e);
        }
    }

    @Override
    public void exportProcess(final String key, final OutputStream os) {
        ProcessDefinition procDef = getLatestProcDef(key);
        exportProcessResource(procDef.getDeploymentId(), procDef.getResourceName(), os);
    }

    @Override
    public void exportDiagram(final String key, final OutputStream os) {
        ProcessDefinition procDef = getLatestProcDef(key);
        try (InputStream diagramIS = engine.getRepositoryService().getProcessDiagram(procDef.getId())) {
            if (diagramIS != null) {
                diagramIS.transferTo(os);
                return;
            }
        } catch (IOException e) {
            LOG.error("While exporting diagram of process definition {}", procDef.getId(), e);
            return;
        }

        // Fluxnova does not generate diagram resources on deployment: render from the BPMN DI information
        try (InputStream procDefIS = engine.getRepositoryService().
                getResourceAsStream(procDef.getDeploymentId(), procDef.getResourceName())) {
            if (procDefIS == null) {
                throw new NotFoundException("Process definition resource for " + key);
            }
            FluxnovaDiagramRenderer.render(procDefIS, os);
        } catch (IOException e) {
            throw new WorkflowException("While exporting diagram of process definition " + procDef.getId(), e);
        }
    }

    @Override
    public void importProcess(final String key, final String definition) {
        ProcessDefinition procDef = FluxnovaRuntimeUtils.getLatestProcDefByKey(engine, key);
        String resourceName = procDef == null ? key + ".bpmn20.xml" : procDef.getResourceName();
        Deployment deployment = FluxnovaDeployUtils.deployDefinition(engine, resourceName, definition.getBytes());

        // Fluxnova's latest() can only be combined with key/name conditions (not with deploymentId),
        // so the definition just deployed is looked up by deployment and key instead.
        try {
            procDef = engine.getRepositoryService().createProcessDefinitionQuery().
                    deploymentId(deployment.getId()).processDefinitionKey(key).singleResult();
        } catch (ProcessEngineException e) {
            throw new WorkflowException("While accessing deployment " + deployment.getId(), e);
        }
        if (procDef == null || !key.equals(procDef.getKey())) {
            throw new WorkflowException("Mismatching key: expected " + key + ", found "
                    + (procDef == null ? null : procDef.getKey()));
        }
    }

    @Override
    public void deleteProcess(final String key) {
        if (FluxnovaRuntimeUtils.WF_PROCESS_ID.equals(key)) {
            throw new WorkflowException("Cannot delete the main process " + FluxnovaRuntimeUtils.WF_PROCESS_ID);
        }

        try {
            engine.getRepositoryService().createProcessDefinitionQuery().processDefinitionKey(key).list().
                    forEach(procDef -> engine.getRepositoryService().deleteDeployment(procDef.getDeploymentId(), true));
        } catch (Exception e) {
            throw new WorkflowException("While deleting process " + key, e);
        }
    }
}
