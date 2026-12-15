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

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.apache.commons.lang3.SerializationUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.syncope.common.lib.form.FormProperty;
import org.apache.syncope.common.lib.form.FormPropertyType;
import org.apache.syncope.common.lib.form.FormPropertyValue;
import org.apache.syncope.common.lib.request.PasswordPatch;
import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.common.lib.to.UserRequest;
import org.apache.syncope.common.lib.to.UserRequestForm;
import org.apache.syncope.common.lib.to.UserTO;
import org.apache.syncope.common.lib.to.WorkflowTaskExecInput;
import org.apache.syncope.common.lib.types.ResourceOperation;
import org.apache.syncope.core.fluxnova.api.DropdownValueProvider;
import org.apache.syncope.core.fluxnova.api.UserRequestHandler;
import org.apache.syncope.core.fluxnova.support.DomainProcessEngine;
import org.apache.syncope.core.persistence.api.ApplicationContextProvider;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Entity;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.persistence.api.search.SyncopePage;
import org.apache.syncope.core.provisioning.api.PropagationByResource;
import org.apache.syncope.core.provisioning.api.UserWorkflowResult;
import org.apache.syncope.core.provisioning.api.data.UserDataBinder;
import org.apache.syncope.core.provisioning.api.event.EntityLifecycleEvent;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.workflow.api.WorkflowException;
import org.finos.fluxnova.bpm.engine.ProcessEngineException;
import org.finos.fluxnova.bpm.engine.form.FormType;
import org.finos.fluxnova.bpm.engine.form.TaskFormData;
import org.finos.fluxnova.bpm.engine.history.HistoricVariableInstance;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.HistoricProcessInstanceEntity;
import org.finos.fluxnova.bpm.engine.runtime.ProcessInstance;
import org.finos.fluxnova.bpm.engine.task.IdentityLinkType;
import org.finos.fluxnova.bpm.engine.task.Task;
import org.finos.fluxnova.bpm.engine.task.TaskQuery;
import org.identityconnectors.framework.common.objects.SyncDeltaType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

public class FluxnovaUserRequestHandler implements UserRequestHandler {

    protected static final Logger LOG = LoggerFactory.getLogger(UserRequestHandler.class);

    protected final UserDataBinder dataBinder;

    protected final String adminUser;

    protected final DomainProcessEngine engine;

    protected final UserDAO userDAO;

    protected final EntityFactory entityFactory;

    public FluxnovaUserRequestHandler(
            final UserDataBinder dataBinder,
            final String adminUser,
            final DomainProcessEngine engine,
            final UserDAO userDAO,
            final EntityFactory entityFactory) {

        this.dataBinder = dataBinder;
        this.adminUser = adminUser;
        this.engine = engine;
        this.userDAO = userDAO;
        this.entityFactory = entityFactory;
    }

    protected StringBuilder createProcessInstanceQuery(final String userKey) {
        // Fluxnova's ACT_RU_EXECUTION does not have a START_TIME_ column: the process start time is
        // joined from the history table instead (only used for sorting, as the value itself is read
        // from the history service when the user request is built).
        StringBuilder query = new StringBuilder().
                append("SELECT DISTINCT E.ID_,E.BUSINESS_KEY_,E.PROC_DEF_ID_,E.PROC_INST_ID_,HI.START_TIME_ FROM ")
                .append(engine.getManagementService().getTableName(ExecutionEntity.class))
                .append(" E LEFT JOIN ")
                .append(engine.getManagementService().getTableName(HistoricProcessInstanceEntity.class))
                .append(" HI ON HI.PROC_INST_ID_ = E.PROC_INST_ID_")
                .append(" WHERE E.BUSINESS_KEY_ NOT LIKE '")
                .append(FluxnovaRuntimeUtils.getProcBusinessKey(FluxnovaRuntimeUtils.WF_PROCESS_ID, "%"))
                .append('\'');
        if (userKey != null) {
            query.append(" AND E.BUSINESS_KEY_ LIKE '").
                    append(FluxnovaRuntimeUtils.getProcBusinessKey("%", userKey)).
                    append('\'');
        }
        query.append(" AND E.PARENT_ID_ IS NULL");

        return query;
    }

    protected long countProcessInstances(final StringBuilder processInstanceQuery) {
        return engine.getRuntimeService().createNativeProcessInstanceQuery().
                sql("SELECT COUNT(E.ID_) FROM "
                        + StringUtils.substringAfter(processInstanceQuery.toString(), " FROM ")).
                count();
    }

    protected UserRequest getUserRequest(final ProcessInstance procInst) {
        Pair<String, String> split = FluxnovaRuntimeUtils.splitProcBusinessKey(procInst.getBusinessKey());

        UserRequest userRequest = new UserRequest();
        userRequest.setBpmnProcess(split.getLeft());
        userRequest.setStartTime(FluxnovaRuntimeUtils.getStartTime(engine, procInst.getId()));
        userDAO.findUsername(split.getRight()).ifPresent(userRequest::setUsername);
        userRequest.setExecutionId(procInst.getId());
        Task task = engine.getTaskService().createTaskQuery()
                .initializeFormKeys().processInstanceId(procInst.getProcessInstanceId()).singleResult();
        userRequest.setActivityId(task.getTaskDefinitionKey());
        userRequest.setTaskId(task.getId());
        userRequest.setHasForm(StringUtils.isNotBlank(task.getFormKey()));
        return userRequest;
    }

    @Transactional(readOnly = true)
    @Override
    public Page<UserRequest> getUserRequests(final String userKey, final Pageable pageable) {
        StringBuilder query = createProcessInstanceQuery(userKey);
        long count = countProcessInstances(query);

        if (!pageable.getSort().isEmpty()) {
            query.append(" ORDER BY");

            for (Sort.Order clause : pageable.getSort()) {
                boolean sorted = true;
                switch (clause.getProperty().trim()) {
                    case "bpmnProcess" ->
                        query.append(" E.PROC_DEF_ID_");

                    case "startTime" ->
                        query.append(" HI.START_TIME_");

                    case "executionId" ->
                        query.append(" E.PROC_INST_ID_");

                    default -> {
                        LOG.warn("User request sort request by {}: unsupported, ignoring", clause.getProperty().trim());
                        sorted = false;
                    }
                }
                if (sorted) {
                    if (clause.getDirection() == Sort.Direction.ASC) {
                        query.append(" ASC,");
                    } else {
                        query.append(" DESC,");
                    }
                }
            }

            query.setLength(query.length() - 1);
        }

        List<UserRequest> result = engine.getRuntimeService().createNativeProcessInstanceQuery().
                sql(query.toString()).listPage(
                pageable.getPageSize() * pageable.getPageNumber(),
                pageable.getPageSize()).stream().
                map(this::getUserRequest).
                toList();

        return new SyncopePage<>(result, pageable, count);
    }

    protected User lazyLoad(final User user) {
        // using BeanUtils to access all user's properties and trigger lazy loading - we are about to
        // serialize a User instance for availability within workflow tasks, and this breaks transactions
        BeanUtils.copyProperties(user, entityFactory.newEntity(User.class));
        return user;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = { Throwable.class })
    public UserRequest start(final String bpmnProcess, final User user, final WorkflowTaskExecInput inputVariables) {
        Map<String, Object> variables = new HashMap<>();
        variables.put(FluxnovaRuntimeUtils.WF_EXECUTOR, AuthContextUtils.getUsername());
        variables.put(FluxnovaRuntimeUtils.USER, lazyLoad(user));
        variables.put(FluxnovaRuntimeUtils.USER_TO, dataBinder.getUserTO(user, true));
        if (inputVariables != null) {
            variables.putAll(inputVariables.getVariables());
        }
        ProcessInstance procInst = null;
        try {
            procInst = engine.getRuntimeService().startProcessInstanceByKey(bpmnProcess, variables);
        } catch (ProcessEngineException e) {
            FluxnovaRuntimeUtils.throwException(e, "While starting " + bpmnProcess + " instance");
        }

        FluxnovaRuntimeUtils.updateBusinessKey(
                engine, Objects.requireNonNull(procInst).getProcessInstanceId(),
                FluxnovaRuntimeUtils.getProcBusinessKey(bpmnProcess, user.getKey()));

        return getUserRequest(engine.getRuntimeService().createProcessInstanceQuery().
                processInstanceId(procInst.getProcessInstanceId()).singleResult());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = { Throwable.class })
    public Pair<ProcessInstance, String> parse(final String executionId) {
        ProcessInstance procInst = null;
        try {
            procInst = engine.getRuntimeService().
                    createProcessInstanceQuery().processInstanceId(executionId).singleResult();
            if (procInst == null) {
                throw new ProcessEngineException("ProcessInstance with id " + executionId);
            }
        } catch (ProcessEngineException e) {
            LOG.error("Could find execution ProcessInstance with id {}", executionId, e);
            throw new NotFoundException("User request execution with id " + executionId);
        }

        return Pair.of(procInst, getUserKey(procInst.getProcessInstanceId()));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = { Throwable.class })
    public void cancel(final ProcessInstance procInst, final String reason) {
        if (FluxnovaRuntimeUtils.WF_PROCESS_ID.equals(procInst.getProcessDefinitionKey())) {
            throw new WorkflowException(new IllegalArgumentException(
                    "Cannot cancel a " + FluxnovaRuntimeUtils.WF_PROCESS_ID + " execution"));
        }

        engine.getRuntimeService().deleteProcessInstance(procInst.getId(), reason);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = { Throwable.class })
    public void cancelByProcessDefinition(final String processDefinitionId) {
        engine.getRuntimeService().
                createProcessInstanceQuery().processDefinitionId(processDefinitionId).list().
                forEach(procInst -> engine.getRuntimeService().deleteProcessInstance(
                        procInst.getId(), "Cascade Delete process definition " + processDefinitionId));
    }

    @Override
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = { Throwable.class })
    public void cancelByUser(final EntityLifecycleEvent<Entity> event) {
        if (AuthContextUtils.getDomain().equals(event.getDomain())
                && event.getType() == SyncDeltaType.DELETE
                && event.getEntity() instanceof final User user) {

            engine.getRuntimeService().createNativeProcessInstanceQuery().
                    sql(createProcessInstanceQuery(user.getKey()).toString()).
                    list().forEach(procInst -> engine.getRuntimeService().deleteProcessInstance(
                            procInst.getId(), "Cascade Delete user " + user.getUsername()));
        }
    }

    protected static FormPropertyType fromFluxnovaFormType(final FormType fluxnovaFormType) {
        FormPropertyType result = FormPropertyType.String;

        if (null != fluxnovaFormType.getName()) {
            switch (fluxnovaFormType.getName()) {
                case "long":
                    result = FormPropertyType.Long;
                    break;

                case "enum":
                    result = FormPropertyType.Enum;
                    break;

                case "date":
                    result = FormPropertyType.Date;
                    break;

                case "boolean":
                    result = FormPropertyType.Boolean;
                    break;

                case "dropdown":
                    result = FormPropertyType.Dropdown;
                    break;

                case "password":
                    result = FormPropertyType.Password;
                    break;

                case "string":
                default:
                    break;
            }
        }

        return result;
    }

    protected UserRequestForm getForm(final Task task) {
        return Optional.ofNullable(task).
                map(t -> getForm(t, engine.getFormService().getTaskFormData(t.getId()))).
                orElse(null);
    }

    // legacy <camunda:formProperty> is the only way to define form properties in Fluxnova
    @SuppressWarnings("deprecation")
    protected UserRequestForm getForm(final Task task, final TaskFormData fd) {
        UserRequestForm formTO =
                getForm(task.getProcessInstanceId(), task.getId(), fd.getFormKey(), fd.getFormProperties());
        formTO.setCreateTime(task.getCreateTime());
        formTO.setDueDate(task.getDueDate());
        formTO.setExecutionId(task.getExecutionId());
        formTO.setAssignee(task.getAssignee());

        return formTO;
    }

    protected String getUserKey(final String procInstId) {
        String procBusinessKey = engine.getRuntimeService().createProcessInstanceQuery().
                processInstanceId(procInstId).singleResult().getBusinessKey();

        return StringUtils.substringAfter(procBusinessKey, ":");
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = { Throwable.class })
    public String getUsername(final String taskId) {
        Task task = getTask(taskId);

        return userDAO.findUsername(getUserKey(task.getProcessInstanceId())).
                orElseThrow(() -> new NotFoundException("User for task " + taskId));
    }

    protected void maskPasswords(final UserRequestForm formTO) {
        if (formTO.getUserTO() != null) {
            UserTO userTO = SerializationUtils.clone(formTO.getUserTO());
            userTO.setPassword(null);
            userTO.getLinkedAccounts().forEach(account -> account.setPassword(null));
            formTO.setUserTO(userTO);
        }

        if (formTO.getUserUR() != null) {
            UserUR userUR = SerializationUtils.clone(formTO.getUserUR());
            userUR.setPassword(null);
            userUR.getLinkedAccounts().stream().
                    filter(patch -> patch.getLinkedAccountTO() != null).
                    forEach(patch -> patch.getLinkedAccountTO().setPassword(null));
            formTO.setUserUR(userUR);
        }
    }

    // legacy <camunda:formProperty> is the only way to define form properties in Fluxnova
    @SuppressWarnings({ "unchecked", "deprecation" })
    protected UserRequestForm getForm(
            final String procInstId,
            final String taskId,
            final String formKey,
            final List<org.finos.fluxnova.bpm.engine.form.FormProperty> props) {

        UserRequestForm formTO = new UserRequestForm();

        formTO.setBpmnProcess(engine.getRuntimeService().createProcessInstanceQuery().
                processInstanceId(procInstId).singleResult().getProcessDefinitionKey());

        User user = userDAO.findById(getUserKey(procInstId)).
                orElseThrow(() -> new NotFoundException("User for process instance id " + procInstId));
        formTO.setUsername(user.getUsername());

        formTO.setTaskId(taskId);
        formTO.setFormKey(formKey);

        formTO.setUserTO(FluxnovaRuntimeUtils.getVariable(engine, procInstId, FluxnovaRuntimeUtils.USER_TO,
                UserTO.class));
        formTO.setUserUR(FluxnovaRuntimeUtils.getVariable(engine, procInstId, FluxnovaRuntimeUtils.USER_UR,
                UserUR.class));

        formTO.getProperties().addAll(props.stream().map(fProp -> {
            FormProperty propertyTO = new FormProperty();
            propertyTO.setId(fProp.getId());
            propertyTO.setName(fProp.getName());
            propertyTO.setReadable(fProp.isReadable());
            propertyTO.setRequired(fProp.isRequired());
            propertyTO.setWritable(fProp.isWritable());
            propertyTO.setValue(fProp.getValue());
            propertyTO.setType(fromFluxnovaFormType(fProp.getType()));
            switch (propertyTO.getType()) {
                case Date ->
                    propertyTO.setDatePattern((String) fProp.getType().getInformation("datePattern"));

                case Enum ->
                    ((Map<String, String>) fProp.getType().getInformation("values")).
                            forEach((key, value) -> propertyTO.getEnumValues().add(new FormPropertyValue(key, value)));

                case Dropdown -> {
                    String valueProviderBean = (String) fProp.getType().getInformation(DropdownValueProvider.NAME);
                    try {
                        DropdownValueProvider valueProvider = ApplicationContextProvider.getApplicationContext().
                                getBean(valueProviderBean, DropdownValueProvider.class);
                        valueProvider.getValues().forEach((key, value) -> propertyTO.getDropdownValues().add(
                                new FormPropertyValue(key, value)));
                    } catch (Exception e) {
                        LOG.error("Could not find bean {} of type {} for form property {}",
                                valueProviderBean, DropdownValueProvider.class.getName(), propertyTO.getId(), e);
                    }
                }

                default -> {
                }
            }
            return propertyTO;
        }).toList());

        maskPasswords(formTO);

        return formTO;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = { Throwable.class })
    public UserRequestForm getForm(final String userKey, final String taskId) {
        TaskQuery query = engine.getTaskService().createTaskQuery().initializeFormKeys().taskId(taskId);
        if (userKey != null) {
            query.processInstanceBusinessKeyLike(FluxnovaRuntimeUtils.getProcBusinessKey("%", userKey));
        }

        String authUser = AuthContextUtils.getUsername();

        return adminUser.equals(authUser)
                ? getForm(getTask(taskId))
                : getForm(query.or().taskCandidateUser(authUser).taskAssignee(authUser).endOr().singleResult());
    }

    @Transactional(readOnly = true)
    @Override
    public Page<UserRequestForm> getForms(final String userKey, final Pageable pageable) {
        TaskQuery query = engine.getTaskService().createTaskQuery().initializeFormKeys();
        if (userKey != null) {
            query.processInstanceBusinessKeyLike(FluxnovaRuntimeUtils.getProcBusinessKey("%", userKey));
        }

        String authUser = AuthContextUtils.getUsername();
        return adminUser.equals(authUser)
                ? getForms(query, pageable)
                : getForms(query.or().taskCandidateUser(authUser).taskAssignee(authUser).endOr(), pageable);
    }

    protected Page<UserRequestForm> getForms(final TaskQuery query, final Pageable pageable) {
        // Fluxnova's TaskQuery has no "taskWithFormKey()" filter: the tasks without a
        // form key are filtered out - along with sorting and paging - in memory
        List<UserRequestForm> forms = query.list().stream().
                filter(task -> StringUtils.isNotBlank(task.getFormKey())).
                map(this::getForm).
                toList();

        Comparator<UserRequestForm> comparator = pageable.getSort().stream().map(clause -> {
            Comparator<UserRequestForm> order = null;
            switch (clause.getProperty().trim()) {
                case "bpmnProcess" ->
                    order = Comparator.comparing(UserRequestForm::getBpmnProcess,
                            Comparator.nullsLast(Comparator.naturalOrder()));

                case "executionId" ->
                    order = Comparator.comparing(UserRequestForm::getExecutionId,
                            Comparator.nullsLast(Comparator.naturalOrder()));

                case "taskId" ->
                    order = Comparator.comparing(UserRequestForm::getTaskId,
                            Comparator.nullsLast(Comparator.naturalOrder()));

                case "createTime" ->
                    order = Comparator.comparing(UserRequestForm::getCreateTime,
                            Comparator.nullsLast(Comparator.naturalOrder()));

                case "dueDate" ->
                    order = Comparator.comparing(UserRequestForm::getDueDate,
                            Comparator.nullsLast(Comparator.naturalOrder()));

                case "assignee" ->
                    order = Comparator.comparing(UserRequestForm::getAssignee,
                            Comparator.nullsLast(Comparator.naturalOrder()));

                default ->
                    LOG.warn("Form sort request by {}: unsupported, ignoring", clause.getProperty().trim());
            }
            if (order == null) {
                return null;
            }
            return clause.getDirection() == Sort.Direction.DESC ? order.reversed() : order;
        }).filter(Objects::nonNull).reduce((first, second) -> first.thenComparing(second)).orElse(null);

        Optional.ofNullable(comparator).ifPresent(forms::sort);

        int offset = pageable.getPageSize() * pageable.getPageNumber();
        List<UserRequestForm> result = forms.stream().skip(offset).limit(pageable.getPageSize()).toList();

        return new SyncopePage<>(result, pageable, forms.size());
    }

    protected Pair<Task, TaskFormData> parseTask(final String taskId) {
        Task task = getTask(taskId);

        TaskFormData formData;
        try {
            formData = engine.getFormService().getTaskFormData(task.getId());
        } catch (ProcessEngineException e) {
            throw new NotFoundException("Form for Fluxnova Task " + taskId, e);
        }

        return Pair.of(task, formData);
    }

    protected Task getTask(final String taskId) throws NotFoundException {
        Task task;
        try {
            task = engine.getTaskService().createTaskQuery().initializeFormKeys().taskId(taskId).singleResult();
            if (task == null || StringUtils.isBlank(task.getFormKey())) {
                throw new ProcessEngineException("NULL result");
            }
        } catch (ProcessEngineException e) {
            throw new NotFoundException("Fluxnova Task " + taskId, e);
        }
        return task;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = { Throwable.class })
    public UserRequestForm claimForm(final String taskId) {
        Pair<Task, TaskFormData> parsed = parseTask(taskId);

        String authUser = AuthContextUtils.getUsername();
        if (!adminUser.equals(authUser)) {
            List<Task> tasksForUser = engine.getTaskService().createTaskQuery().
                    taskId(taskId).
                    or().taskCandidateUser(authUser).taskAssignee(authUser).endOr().list();
            if (tasksForUser.isEmpty()) {
                throw new WorkflowException(
                        new IllegalArgumentException(authUser + " is not candidate nor assignee of task " + taskId));
            }
        }

        boolean hasAssignees = engine.getTaskService().getIdentityLinksForTask(taskId).stream().
                anyMatch(identityLink -> IdentityLinkType.ASSIGNEE.equals(identityLink.getType()));
        if (hasAssignees) {
            try {
                FluxnovaRuntimeUtils.unclaim(engine, taskId);
            } catch (ProcessEngineException e) {
                throw new WorkflowException("While unclaiming task " + taskId, e);
            }
        }

        Task task;
        try {
            engine.getTaskService().claim(taskId, authUser);
            task = engine.getTaskService().createTaskQuery().taskId(taskId).singleResult();
        } catch (ProcessEngineException e) {
            throw new WorkflowException("While reading task " + taskId, e);
        }

        return FluxnovaUserRequestHandler.this.getForm(task, parsed.getRight());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = { Throwable.class })
    public UserRequestForm unclaimForm(final String taskId) {
        Pair<Task, TaskFormData> parsed = parseTask(taskId);

        Task task;
        try {
            FluxnovaRuntimeUtils.unclaim(engine, taskId);
            task = engine.getTaskService().createTaskQuery().taskId(taskId).singleResult();
        } catch (ProcessEngineException e) {
            throw new WorkflowException("While unclaiming task " + taskId, e);
        }

        return FluxnovaUserRequestHandler.this.getForm(task, parsed.getRight());
    }

    protected Map<String, Object> getPropertiesForSubmit(final UserRequestForm form) {
        // Fluxnova's form type conversions (e.g. StringFormType) are not null-safe:
        // submitting a writable property with a null value makes the engine fail with an NPE,
        // so unset properties are not submitted at all.
        Map<String, Object> props = new HashMap<>();
        form.getProperties().stream().
                filter(FormProperty::isWritable).
                filter(prop -> prop.getValue() != null).
                forEach(prop -> props.put(prop.getId(), prop.getValue()));
        return Collections.unmodifiableMap(props);
    }

    protected <T> T getHistoricVariable(
            final List<HistoricVariableInstance> historicVariables, final String name, final Class<T> valueRef) {

        return historicVariables.stream().filter(v -> name.equals(v.getName())).
                findFirst().map(v -> valueRef.cast(v.getValue())).orElse(null);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = { Throwable.class })
    @SuppressWarnings("unchecked")
    public UserWorkflowResult<UserUR> submitForm(final UserRequestForm form) {
        Pair<Task, TaskFormData> parsed = parseTask(form.getTaskId());

        String authUser = AuthContextUtils.getUsername();
        if (!parsed.getLeft().getAssignee().equals(authUser)) {
            throw new WorkflowException(new IllegalArgumentException("Task " + form.getTaskId() + " assigned to "
                    + parsed.getLeft().getAssignee() + " but submitted by " + authUser));
        }

        String procInstId = parsed.getLeft().getProcessInstanceId();

        User user = userDAO.findById(getUserKey(procInstId)).
                orElseThrow(() -> new NotFoundException("User for process instance id " + procInstId));

        Set<String> preTasks = FluxnovaRuntimeUtils.getPerformedTasks(engine, procInstId);

        // restore or update password
        if (form.getUserUR() != null
                && form.getUserUR().getPassword() != null
                && StringUtils.isNotBlank(form.getUserUR().getPassword().getValue())) {

            Optional.ofNullable(FluxnovaRuntimeUtils.getVariable(
                    engine, procInstId, FluxnovaRuntimeUtils.USER_UR, UserUR.class)).ifPresent(stored -> {

                        stored.setPassword(form.getUserUR().getPassword());
                        engine.getRuntimeService().setVariable(procInstId, FluxnovaRuntimeUtils.USER_UR, stored);
                        engine.getRuntimeService().setVariable(
                                procInstId,
                                FluxnovaRuntimeUtils.ENCRYPTED_PWD,
                                FluxnovaRuntimeUtils.encrypt(form.getUserUR().getPassword().getValue()));
                    });
        }

        engine.getRuntimeService().setVariable(procInstId, FluxnovaRuntimeUtils.TASK, "submit");
        engine.getRuntimeService().setVariable(procInstId, FluxnovaRuntimeUtils.FORM_SUBMITTER, authUser);
        engine.getRuntimeService().setVariable(procInstId, FluxnovaRuntimeUtils.USER, lazyLoad(user));
        try {
            engine.getFormService().submitTaskForm(form.getTaskId(), getPropertiesForSubmit(form));
        } catch (ProcessEngineException e) {
            FluxnovaRuntimeUtils.throwException(e, "While submitting form for task " + form.getTaskId());
        }
        Set<String> postTasks = FluxnovaRuntimeUtils.getPerformedTasks(engine, procInstId);
        postTasks.removeAll(preTasks);
        postTasks.add(form.getTaskId());
        if (procInstId.equals(FluxnovaRuntimeUtils.getWFProcInstID(engine, user.getKey()))) {
            FluxnovaRuntimeUtils.updateStatus(engine, procInstId, user);
        }

        user = userDAO.save(user);

        PropagationByResource<String> propByRes;
        PropagationByResource<Pair<String, String>> propByLinkedAccount;
        String clearPassword = null;
        UserUR userUR;
        if (engine.getRuntimeService().
                createProcessInstanceQuery().processInstanceId(procInstId).singleResult() == null) {

            List<HistoricVariableInstance> historicVariables = engine.getHistoryService().
                    createHistoricVariableInstanceQuery().processInstanceId(procInstId).list();

            // see if there is any propagation to be done
            propByRes = getHistoricVariable(
                    historicVariables, FluxnovaRuntimeUtils.PROP_BY_RESOURCE, PropagationByResource.class);
            propByLinkedAccount = getHistoricVariable(
                    historicVariables, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT, PropagationByResource.class);

            // fetch - if available - the encrypted password
            String encryptedPwd = getHistoricVariable(
                    historicVariables, FluxnovaRuntimeUtils.ENCRYPTED_PWD, String.class);
            if (StringUtils.isNotBlank(encryptedPwd)) {
                clearPassword = FluxnovaRuntimeUtils.decrypt(encryptedPwd);
            }

            userUR = getHistoricVariable(historicVariables, FluxnovaRuntimeUtils.USER_UR, UserUR.class);
        } else {
            engine.getRuntimeService().removeVariable(procInstId, FluxnovaRuntimeUtils.TASK);
            engine.getRuntimeService().removeVariable(procInstId, FluxnovaRuntimeUtils.FORM_SUBMITTER);
            engine.getRuntimeService().removeVariable(procInstId, FluxnovaRuntimeUtils.USER);
            engine.getRuntimeService().removeVariable(procInstId, FluxnovaRuntimeUtils.USER_TO);

            // see if there is any propagation to be done
            propByRes = FluxnovaRuntimeUtils.getVariable(engine,
                    procInstId, FluxnovaRuntimeUtils.PROP_BY_RESOURCE, PropagationByResource.class);
            engine.getRuntimeService().removeVariable(procInstId, FluxnovaRuntimeUtils.PROP_BY_RESOURCE);
            propByLinkedAccount = FluxnovaRuntimeUtils.getVariable(engine,
                    procInstId, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT, PropagationByResource.class);
            engine.getRuntimeService().removeVariable(procInstId, FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT);

            // fetch - if available - the encrypted password
            String encryptedPwd = FluxnovaRuntimeUtils.getVariable(engine,
                    procInstId, FluxnovaRuntimeUtils.ENCRYPTED_PWD, String.class);
            engine.getRuntimeService().removeVariable(procInstId, FluxnovaRuntimeUtils.ENCRYPTED_PWD);
            if (StringUtils.isNotBlank(encryptedPwd)) {
                clearPassword = FluxnovaRuntimeUtils.decrypt(encryptedPwd);
            }

            Boolean enabled = FluxnovaRuntimeUtils.getVariable(engine,
                    procInstId, FluxnovaRuntimeUtils.ENABLED, Boolean.class);
            engine.getRuntimeService().removeVariable(procInstId, FluxnovaRuntimeUtils.ENABLED);

            // supports approval chains
            FluxnovaRuntimeUtils.saveForFormSubmit(
                    engine,
                    procInstId,
                    dataBinder.getUserTO(user, true),
                    clearPassword,
                    enabled,
                    propByRes,
                    propByLinkedAccount);

            userUR = FluxnovaRuntimeUtils.getVariable(engine,
                    procInstId, FluxnovaRuntimeUtils.USER_UR, UserUR.class);
            engine.getRuntimeService().removeVariable(procInstId, FluxnovaRuntimeUtils.USER_UR);
        }

        if (userUR == null) {
            userUR = new UserUR();
            userUR.setKey(user.getKey());
            userUR.setPassword(new PasswordPatch.Builder().onSyncope(true).value(clearPassword).build());

            Set<String> pwdResources = new HashSet<>();
            if (propByRes != null) {
                pwdResources.addAll(propByRes.get(ResourceOperation.CREATE));
            }
            if (propByLinkedAccount != null) {
                pwdResources.addAll(propByLinkedAccount.get(ResourceOperation.CREATE).stream().
                        map(Pair::getLeft).toList());
            }
            userUR.getPassword().getResources().addAll(pwdResources);
        }

        return new UserWorkflowResult<>(
                userUR,
                new UserWorkflowResult.PropagationInfo(propByRes, propByLinkedAccount),
                postTasks);
    }
}
