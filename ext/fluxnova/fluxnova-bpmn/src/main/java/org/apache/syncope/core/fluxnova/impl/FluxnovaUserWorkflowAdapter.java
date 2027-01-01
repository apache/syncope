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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.common.lib.to.WorkflowTask;
import org.apache.syncope.common.lib.to.WorkflowTaskExecInput;
import org.apache.syncope.common.lib.types.ResourceOperation;
import org.apache.syncope.core.fluxnova.api.UserRequestHandler;
import org.apache.syncope.core.fluxnova.api.WorkflowTaskManager;
import org.apache.syncope.core.fluxnova.support.DomainProcessEngine;
import org.apache.syncope.core.persistence.api.EncryptorManager;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.RealmDAO;
import org.apache.syncope.core.persistence.api.dao.RoleDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.PropagationByResource;
import org.apache.syncope.core.provisioning.api.UserWorkflowResult;
import org.apache.syncope.core.provisioning.api.data.UserDataBinder;
import org.apache.syncope.core.provisioning.api.event.EntityLifecycleEvent;
import org.apache.syncope.core.provisioning.api.rules.RuleProvider;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.SecurityProperties;
import org.apache.syncope.core.workflow.api.WorkflowException;
import org.apache.syncope.core.workflow.java.AbstractUserWorkflowAdapter;
import org.finos.fluxnova.bpm.engine.ProcessEngineException;
import org.finos.fluxnova.bpm.engine.runtime.ProcessInstance;
import org.finos.fluxnova.bpm.engine.task.Task;
import org.finos.fluxnova.bpm.model.bpmn.BpmnModelInstance;
import org.finos.fluxnova.bpm.model.bpmn.instance.FlowElement;
import org.finos.fluxnova.bpm.model.bpmn.instance.Gateway;
import org.finos.fluxnova.bpm.model.bpmn.instance.Process;
import org.finos.fluxnova.bpm.model.bpmn.instance.SequenceFlow;
import org.identityconnectors.framework.common.objects.SyncDeltaType;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class FluxnovaUserWorkflowAdapter extends AbstractUserWorkflowAdapter implements WorkflowTaskManager {

    protected final DomainProcessEngine engine;

    protected final UserRequestHandler userRequestHandler;

    public FluxnovaUserWorkflowAdapter(
            final UserDataBinder dataBinder,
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

        super(
                dataBinder,
                userDAO,
                realmDAO,
                groupDAO,
                roleDAO,
                entityFactory,
                securityProperties,
                ruleProvider,
                publisher,
                encryptorManager);
        this.engine = engine;
        this.userRequestHandler = userRequestHandler;
    }

    @Override
    public String getPrefix() {
        return "ACT_";
    }

    @Override
    public <T> T getVariable(final String executionId, final String variableName, final Class<T> variableClass) {
        return FluxnovaRuntimeUtils.getVariable(engine, executionId, variableName, variableClass);
    }

    @Override
    public void setVariable(final String executionId, final String variableName, final Object value) {
        engine.getRuntimeService().setVariable(executionId, variableName, value);
    }

    protected User lazyLoad(final User user) {
        // using BeanUtils to access all user's properties and trigger lazy loading - we are about to
        // serialize a User instance for availability within workflow tasks, and this breaks transactions
        BeanUtils.copyProperties(user, entityFactory.newEntity(User.class));
        return user;
    }

    @Override
    protected UserWorkflowResult<Pair<String, Boolean>> doCreate(
            final UserCR userCR,
            final boolean disablePwdPolicyCheck,
            final Boolean enabled,
            final String creator,
            final String context) {

        Map<String, Object> variables = new HashMap<>();
        variables.put(FluxnovaRuntimeUtils.WF_EXECUTOR, AuthContextUtils.getUsername());
        variables.put(FluxnovaRuntimeUtils.USER_CR, userCR);
        variables.put(FluxnovaRuntimeUtils.ENABLED, enabled);

        ProcessInstance procInst = null;
        try {
            procInst = engine.getRuntimeService().
                    startProcessInstanceByKey(FluxnovaRuntimeUtils.WF_PROCESS_ID, variables);
        } catch (ProcessEngineException e) {
            FluxnovaRuntimeUtils.throwException(
                    e, "While starting " + FluxnovaRuntimeUtils.WF_PROCESS_ID + " instance");
        }

        engine.getRuntimeService().removeVariable(
                Objects.requireNonNull(procInst).getProcessInstanceId(), FluxnovaRuntimeUtils.WF_EXECUTOR);
        engine.getRuntimeService().removeVariable(
                procInst.getProcessInstanceId(), FluxnovaRuntimeUtils.USER_CR);
        engine.getRuntimeService().removeVariable(
                procInst.getProcessInstanceId(), FluxnovaRuntimeUtils.USER_TO);

        User user = FluxnovaRuntimeUtils.getVariable(engine,
                procInst.getProcessInstanceId(), FluxnovaRuntimeUtils.USER, User.class);
        engine.getRuntimeService().removeVariable(
                procInst.getProcessInstanceId(), FluxnovaRuntimeUtils.USER);

        Boolean updatedEnabled = FluxnovaRuntimeUtils.getVariable(engine,
                procInst.getProcessInstanceId(), FluxnovaRuntimeUtils.ENABLED, Boolean.class);
        engine.getRuntimeService().removeVariable(
                procInst.getProcessInstanceId(), FluxnovaRuntimeUtils.ENABLED);
        Optional.ofNullable(updatedEnabled).ifPresent(ue -> user.setSuspended(!ue));

        metadata(user, creator, context);
        FluxnovaRuntimeUtils.updateStatus(engine, procInst.getProcessInstanceId(), user);
        User created = userDAO.save(user);

        publisher.publishEvent(
                new EntityLifecycleEvent<>(this, SyncDeltaType.CREATE, created, AuthContextUtils.getDomain()));

        FluxnovaRuntimeUtils.updateBusinessKey(
                engine, procInst.getProcessInstanceId(), FluxnovaRuntimeUtils.getWFProcBusinessKey(created.getKey()));

        Boolean propagateEnable = FluxnovaRuntimeUtils.getVariable(engine,
                procInst.getProcessInstanceId(), FluxnovaRuntimeUtils.PROPAGATE_ENABLE, Boolean.class);
        engine.getRuntimeService().removeVariable(
                procInst.getProcessInstanceId(), FluxnovaRuntimeUtils.PROPAGATE_ENABLE);
        if (propagateEnable == null) {
            propagateEnable = enabled;
        }

        PropagationByResource<String> propByRes = new PropagationByResource<>();
        propByRes.set(ResourceOperation.CREATE, userDAO.findAllResourceKeys(created.getKey()));

        PropagationByResource<Pair<String, String>> propByLinkedAccount = new PropagationByResource<>();
        user.getLinkedAccounts().forEach(account -> propByLinkedAccount.add(
                ResourceOperation.CREATE,
                Pair.of(account.getResource().getKey(), account.getConnObjectKeyValue())));

        FluxnovaRuntimeUtils.saveForFormSubmit(
                engine,
                procInst.getProcessInstanceId(),
                dataBinder.getUserTO(created, true),
                userCR.getPassword(),
                enabled,
                propByRes,
                propByLinkedAccount);

        Set<String> tasks = FluxnovaRuntimeUtils.getPerformedTasks(engine, procInst.getProcessInstanceId());

        return new UserWorkflowResult<>(
                Pair.of(created.getKey(), propagateEnable),
                new UserWorkflowResult.PropagationInfo(propByRes, propByLinkedAccount),
                tasks);
    }

    protected Set<String> doExecuteNextTask(
            final String procInstID,
            final User user,
            final Map<String, Object> moreVariables) {

        Set<String> preTasks = FluxnovaRuntimeUtils.getPerformedTasks(engine, procInstID);

        Map<String, Object> variables = new HashMap<>();
        variables.put(FluxnovaRuntimeUtils.WF_EXECUTOR, AuthContextUtils.getUsername());
        variables.put(FluxnovaRuntimeUtils.USER, lazyLoad(user));

        if (moreVariables != null && !moreVariables.isEmpty()) {
            variables.putAll(moreVariables);
        }

        List<Task> tasks = engine.getTaskService().createTaskQuery().processInstanceId(procInstID).list();
        if (tasks.isEmpty()) {
            LOG.warn("No tasks found for process instance id {}", procInstID);
            return Set.of();
        }

        tasks.sort(Comparator.comparing(Task::getCreateTime).reversed());

        Task task = tasks.removeFirst();
        try {
            if (!tasks.isEmpty()) {
                new NamedParameterJdbcTemplate(engine.getDataSource()).update(
                        "DELETE FROM ACT_RU_TASK WHERE id_ IN (:tasks)",
                        Map.of("tasks", tasks.stream().map(Task::getId).toList()));
            }

            engine.getTaskService().complete(task.getId(), variables);
        } catch (ProcessEngineException e) {
            FluxnovaRuntimeUtils.throwException(
                    e, "While completing task '" + task.getName() + "' for " + user);
        }

        Set<String> postTasks = FluxnovaRuntimeUtils.getPerformedTasks(engine, procInstID);
        postTasks.removeAll(preTasks);
        postTasks.add(task.getTaskDefinitionKey());
        return postTasks;
    }

    @Override
    protected UserWorkflowResult<String> doActivate(
            final User user, final String token, final String updater, final String context) {

        String procInstID = FluxnovaRuntimeUtils.getWFProcInstID(engine, user.getKey());

        Map<String, Object> variables = new HashMap<>(2);
        variables.put(FluxnovaRuntimeUtils.TOKEN, token);
        variables.put(FluxnovaRuntimeUtils.TASK, "activate");

        Set<String> tasks = doExecuteNextTask(procInstID, user, variables);

        metadata(user, updater, context);
        FluxnovaRuntimeUtils.updateStatus(engine, procInstID, user);
        User updated = userDAO.save(user);

        publisher.publishEvent(
                new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, updated, AuthContextUtils.getDomain()));

        variables.keySet().forEach(key -> engine.getRuntimeService().removeVariable(procInstID, key));
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.WF_EXECUTOR);

        return new UserWorkflowResult<>(updated.getKey(), null, tasks);
    }

    @Override
    protected UserWorkflowResult<Pair<UserUR, Boolean>> doUpdate(
            final User user, final UserUR userUR, final String updater, final String context) {

        String procInstID = FluxnovaRuntimeUtils.getWFProcInstID(engine, user.getKey());

        // save some existing variable values for later processing, after actual update is made 
        UserUR beforeUpdate = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.USER_UR, UserUR.class);
        @SuppressWarnings("unchecked")
        PropagationByResource<String> propByResBeforeUpdate = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE, PropagationByResource.class);
        @SuppressWarnings("unchecked")
        PropagationByResource<Pair<String, String>> propByLinkedAccountBeforeUpdate =
                FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT, PropagationByResource.class);

        // whether the initial status is a form task
        boolean inFormTask = FluxnovaRuntimeUtils.getFormTask(engine, procInstID) != null;

        Map<String, Object> variables = new HashMap<>(2);
        variables.put(FluxnovaRuntimeUtils.USER_UR, userUR);
        variables.put(FluxnovaRuntimeUtils.TASK, "update");

        Set<String> tasks = doExecuteNextTask(procInstID, user, variables);

        metadata(user, updater, context);
        FluxnovaRuntimeUtils.updateStatus(engine, procInstID, user);
        User updated = userDAO.save(user);

        publisher.publishEvent(
                new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, updated, AuthContextUtils.getDomain()));

        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.WF_EXECUTOR);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.TASK);

        // if the original status was a form task, restore the patch as before the process started
        if (inFormTask) {
            if (beforeUpdate == null) {
                engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER_UR);
            } else {
                engine.getRuntimeService().setVariable(procInstID, FluxnovaRuntimeUtils.USER_UR, beforeUpdate);
            }
        }

        // whether the after status is a form task
        inFormTask = FluxnovaRuntimeUtils.getFormTask(engine, procInstID) != null;
        if (!inFormTask) {
            engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER_UR);
        }

        @SuppressWarnings("unchecked")
        PropagationByResource<String> propByRes = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE, PropagationByResource.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE);

        @SuppressWarnings("unchecked")
        PropagationByResource<Pair<String, String>> propByLinkedAccount = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT, PropagationByResource.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT);

        FluxnovaRuntimeUtils.saveForFormSubmit(
                engine,
                procInstID,
                dataBinder.getUserTO(updated, true),
                userUR.getPassword() == null ? null : userUR.getPassword().getValue(),
                null,
                Optional.ofNullable(propByResBeforeUpdate).orElse(propByRes),
                Optional.ofNullable(propByLinkedAccountBeforeUpdate).orElse(propByLinkedAccount));

        if (inFormTask) {
            @SuppressWarnings("unchecked")
            PropagationByResource<String> propByResAfterForm = FluxnovaRuntimeUtils.getVariable(engine,
                    procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE, PropagationByResource.class);
            propByRes = propByResAfterForm;
        }

        Boolean propagateEnable = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROPAGATE_ENABLE, Boolean.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROPAGATE_ENABLE);

        return new UserWorkflowResult<>(
                Pair.of(userUR, propagateEnable),
                new UserWorkflowResult.PropagationInfo(propByRes, propByLinkedAccount),
                tasks);
    }

    @Override
    protected UserWorkflowResult<String> doSuspend(final User user, final String updater, final String context) {
        String procInstID = FluxnovaRuntimeUtils.getWFProcInstID(engine, user.getKey());

        Set<String> performedTasks =
                doExecuteNextTask(procInstID, user, Map.of(FluxnovaRuntimeUtils.TASK, "suspend"));

        metadata(user, updater, context);
        FluxnovaRuntimeUtils.updateStatus(engine, procInstID, user);
        User updated = userDAO.save(user);

        publisher.publishEvent(
                new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, updated, AuthContextUtils.getDomain()));

        @SuppressWarnings("unchecked")
        PropagationByResource<String> propByRes = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE, PropagationByResource.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE);

        @SuppressWarnings("unchecked")
        PropagationByResource<Pair<String, String>> propByLinkedAccount = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT, PropagationByResource.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT);

        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.TASK);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.WF_EXECUTOR);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT);

        return new UserWorkflowResult<>(
                updated.getKey(),
                new UserWorkflowResult.PropagationInfo(propByRes, propByLinkedAccount),
                performedTasks);
    }

    @Override
    protected UserWorkflowResult<String> doReactivate(final User user, final String updater, final String context) {
        String procInstID = FluxnovaRuntimeUtils.getWFProcInstID(engine, user.getKey());

        Set<String> performedTasks =
                doExecuteNextTask(procInstID, user, Map.of(FluxnovaRuntimeUtils.TASK, "reactivate"));

        metadata(user, updater, context);
        FluxnovaRuntimeUtils.updateStatus(engine, procInstID, user);
        User updated = userDAO.save(user);

        publisher.publishEvent(
                new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, updated, AuthContextUtils.getDomain()));

        @SuppressWarnings("unchecked")
        PropagationByResource<String> propByRes = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE, PropagationByResource.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE);

        @SuppressWarnings("unchecked")
        PropagationByResource<Pair<String, String>> propByLinkedAccount = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT, PropagationByResource.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT);

        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.TASK);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.WF_EXECUTOR);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT);

        return new UserWorkflowResult<>(
                updated.getKey(),
                new UserWorkflowResult.PropagationInfo(propByRes, propByLinkedAccount),
                performedTasks);
    }

    @Override
    protected void doRequestPasswordReset(final User user, final String updater, final String context) {
        Map<String, Object> variables = new HashMap<>(3);
        variables.put(FluxnovaRuntimeUtils.USER_TO, dataBinder.getUserTO(user, true));
        variables.put(FluxnovaRuntimeUtils.TASK, REQUEST_PASSWORD_RESET);
        variables.put(FluxnovaRuntimeUtils.EVENT, REQUEST_PASSWORD_RESET);

        String procInstID = FluxnovaRuntimeUtils.getWFProcInstID(engine, user.getKey());

        doExecuteNextTask(procInstID, user, variables);

        metadata(user, updater, context);
        User updated = userDAO.save(user);

        publisher.publishEvent(
                new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, updated, AuthContextUtils.getDomain()));

        variables.keySet().forEach(key -> engine.getRuntimeService().removeVariable(procInstID, key));
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.WF_EXECUTOR);
    }

    @Override
    protected UserWorkflowResult<Pair<UserUR, Boolean>> doConfirmPasswordReset(
            final User user, final String token, final String password, final String updater, final String context) {

        Map<String, Object> variables = new HashMap<>(5);
        variables.put(FluxnovaRuntimeUtils.TOKEN, token);
        variables.put(FluxnovaRuntimeUtils.PASSWORD, password);
        variables.put(FluxnovaRuntimeUtils.USER_TO, dataBinder.getUserTO(user, true));
        variables.put(FluxnovaRuntimeUtils.TASK, CONFIRM_PASSWORD_RESET);
        variables.put(FluxnovaRuntimeUtils.EVENT, CONFIRM_PASSWORD_RESET);

        String procInstID = FluxnovaRuntimeUtils.getWFProcInstID(engine, user.getKey());

        Set<String> tasks = doExecuteNextTask(procInstID, user, variables);

        metadata(user, updater, context);
        User updated = userDAO.save(user);

        publisher.publishEvent(
                new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, updated, AuthContextUtils.getDomain()));

        variables.keySet().forEach(key -> engine.getRuntimeService().removeVariable(procInstID, key));
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.WF_EXECUTOR);

        @SuppressWarnings("unchecked")
        PropagationByResource<String> propByRes = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE, PropagationByResource.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE);
        @SuppressWarnings("unchecked")
        PropagationByResource<Pair<String, String>> propByLinkedAccount = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT, PropagationByResource.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT);
        UserUR updatedReq = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.USER_UR, UserUR.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER_UR);
        Boolean propagateEnable = FluxnovaRuntimeUtils.getVariable(engine,
                procInstID, FluxnovaRuntimeUtils.PROPAGATE_ENABLE, Boolean.class);
        engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.PROPAGATE_ENABLE);

        return new UserWorkflowResult<>(
                Pair.of(updatedReq, propagateEnable),
                new UserWorkflowResult.PropagationInfo(propByRes, propByLinkedAccount),
                tasks);
    }

    @Override
    protected void doDelete(final User user, final String eraser, final String context) {
        String procInstID = FluxnovaRuntimeUtils.getWFProcInstID(engine, user.getKey());

        doExecuteNextTask(procInstID, user, Map.of(FluxnovaRuntimeUtils.TASK, "delete"));

        PropagationByResource<String> propByRes = new PropagationByResource<>();
        propByRes.set(ResourceOperation.DELETE, userDAO.findAllResourceKeys(user.getKey()));

        PropagationByResource<Pair<String, String>> propByLinkedAccount = new PropagationByResource<>();
        user.getLinkedAccounts().forEach(account -> propByLinkedAccount.add(
                ResourceOperation.DELETE,
                Pair.of(account.getResource().getKey(), account.getConnObjectKeyValue())));

        if (engine.getRuntimeService().createProcessInstanceQuery().
                processInstanceId(procInstID).active().list().isEmpty()) {

            userDAO.deleteById(user.getKey());

            publisher.publishEvent(
                    new EntityLifecycleEvent<>(this, SyncDeltaType.DELETE, user, AuthContextUtils.getDomain()));

            if (!engine.getHistoryService().createHistoricProcessInstanceQuery().
                    processInstanceId(procInstID).list().isEmpty()) {

                engine.getHistoryService().deleteHistoricProcessInstance(procInstID);
            }
        } else {
            FluxnovaRuntimeUtils.saveForFormSubmit(
                    engine,
                    procInstID,
                    dataBinder.getUserTO(user, true),
                    null,
                    null,
                    propByRes,
                    propByLinkedAccount);

            FluxnovaRuntimeUtils.updateStatus(engine, procInstID, user);
            metadata(user, eraser, context);
            User updated = userDAO.save(user);

            publisher.publishEvent(
                    new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, updated, AuthContextUtils.getDomain()));

            engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.TASK);
            engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.USER);
            engine.getRuntimeService().removeVariable(procInstID, FluxnovaRuntimeUtils.WF_EXECUTOR);
        }
    }

    @Override
    public UserWorkflowResult<String> executeNextTask(final WorkflowTaskExecInput workflowTaskExecInput) {
        Authentication original = SecurityContextHolder.getContext().getAuthentication();

        try {
            User user = userDAO.authFind(workflowTaskExecInput.getUserKey());

            FluxnovaRuntimeUtils.checkInternalVariables(workflowTaskExecInput.getVariables());

            String procInstID = FluxnovaRuntimeUtils.getWFProcInstID(engine, user.getKey());

            Map<String, Object> variables = new HashMap<>();
            variables.put(FluxnovaRuntimeUtils.USER_TO, dataBinder.getUserTO(user, true));
            variables.putAll(workflowTaskExecInput.getVariables());

            Set<String> performedTasks = doExecuteNextTask(procInstID, user, variables);
            FluxnovaRuntimeUtils.updateStatus(engine, procInstID, user);
            user = userDAO.save(user);

            publisher.publishEvent(
                    new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, user, AuthContextUtils.getDomain()));

            engine.getRuntimeService().setVariable(
                    procInstID, FluxnovaRuntimeUtils.USER_TO, dataBinder.getUserTO(user, true));

            if (engine.getRuntimeService().createProcessInstanceQuery().
                    processInstanceId(procInstID).active().list().isEmpty()) {

                userDAO.deleteById(user.getKey());

                publisher.publishEvent(
                        new EntityLifecycleEvent<>(this, SyncDeltaType.DELETE, user, AuthContextUtils.getDomain()));

                if (!engine.getHistoryService().createHistoricProcessInstanceQuery().
                        processInstanceId(procInstID).list().isEmpty()) {

                    engine.getHistoryService().deleteHistoricProcessInstance(procInstID);
                }
            } else {
                @SuppressWarnings("unchecked")
                PropagationByResource<String> propByRes = FluxnovaRuntimeUtils.getVariable(engine,
                        procInstID, FluxnovaRuntimeUtils.PROP_BY_RESOURCE, PropagationByResource.class);
                @SuppressWarnings("unchecked")
                PropagationByResource<Pair<String, String>> propByLinkedAccount = FluxnovaRuntimeUtils.getVariable(
                        engine,
                        procInstID, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT, PropagationByResource.class);

                FluxnovaRuntimeUtils.saveForFormSubmit(
                        engine,
                        procInstID,
                        dataBinder.getUserTO(user, true),
                        null,
                        null,
                        propByRes,
                        propByLinkedAccount);
            }

            return new UserWorkflowResult<>(user.getKey(), null, performedTasks);
        } catch (RuntimeException | Error e) {
            // if a pending update fails, restore the original authentication
            // so that a renamed username cannot leak into the current security context
            SecurityContextHolder.getContext().setAuthentication(original);
            throw e;
        }
    }

    protected static void navigateAvailableTasks(
            final Process process, final FlowElement flow, final List<String> availableTasks) {

        if (flow instanceof Gateway) {
            // FlowNode#getOutgoing() is backed by the optional <outgoing> child elements, which are not
            // required by BPMN 2.0 and are absent from most process definitions: look up the outgoing
            // sequence flows by their sourceRef instead
            process.getFlowElements().stream().
                    filter(SequenceFlow.class::isInstance).
                    map(SequenceFlow.class::cast).
                    filter(sequenceFlow -> sequenceFlow.getSource() != null
                            && sequenceFlow.getSource().getId().equals(flow.getId())).
                    forEach(sequenceFlow -> navigateAvailableTasks(process, sequenceFlow, availableTasks));
        } else if (flow instanceof SequenceFlow sequenceFlow) {
            navigateAvailableTasks(process, sequenceFlow.getTarget(), availableTasks);
        } else if (flow instanceof org.finos.fluxnova.bpm.model.bpmn.instance.Task) {
            availableTasks.add(flow.getId());
        } else {
            LOG.debug("Unexpected flow found: {}", flow);
        }
    }

    @Override
    public List<WorkflowTask> getAvailableTasks(final String userKey) {
        String procInstID = FluxnovaRuntimeUtils.getWFProcInstID(engine, userKey);

        List<String> availableTasks = new ArrayList<>();
        try {
            Task currentTask = engine.getTaskService().createTaskQuery().processInstanceId(procInstID).singleResult();

            BpmnModelInstance modelInstance = engine.getRepositoryService().
                    getBpmnModelInstance(FluxnovaRuntimeUtils.getLatestProcDefByKey(
                            engine, FluxnovaRuntimeUtils.WF_PROCESS_ID).getId());
            Process process = modelInstance.getDefinitions().getRootElements().stream().
                    filter(Process.class::isInstance).
                    map(Process.class::cast).
                    findFirst().
                    orElseThrow(() -> new ProcessEngineException("No process found in model instance"));
            process.getFlowElements().stream().
                    filter(SequenceFlow.class::isInstance).
                    map(SequenceFlow.class::cast).
                    filter(flow -> flow.getSource().getId().equals(currentTask.getTaskDefinitionKey())).
                    forEach(flow -> navigateAvailableTasks(process, flow.getTarget(), availableTasks));
        } catch (ProcessEngineException e) {
            throw new WorkflowException(
                    "While reading available tasks for workflow instance " + procInstID, e);
        }

        return availableTasks.stream().map(input -> {
            WorkflowTask workflowTaskTO = new WorkflowTask();
            workflowTaskTO.setName(input);
            return workflowTaskTO;
        }).toList();
    }
}
