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
package org.apache.syncope.core.provisioning.java.propagation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.Future;
import org.apache.commons.lang3.StringUtils;
import org.apache.syncope.common.lib.types.ExecStatus;
import org.apache.syncope.common.lib.types.ResourceOperation;
import org.apache.syncope.core.persistence.api.attrvalue.PlainAttrValidationManager;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.api.dao.PlainSchemaDAO;
import org.apache.syncope.core.persistence.api.dao.TaskDAO;
import org.apache.syncope.core.persistence.api.entity.AnyUtilsFactory;
import org.apache.syncope.core.persistence.api.entity.Exec;
import org.apache.syncope.core.persistence.api.entity.task.PropagationTask;
import org.apache.syncope.core.persistence.api.entity.task.TaskExec;
import org.apache.syncope.core.persistence.api.entity.task.TaskUtilsFactory;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.ConnectorManager;
import org.apache.syncope.core.provisioning.api.data.TaskDataBinder;
import org.apache.syncope.core.provisioning.api.notification.NotificationManager;
import org.apache.syncope.core.provisioning.api.propagation.PropagationException;
import org.apache.syncope.core.provisioning.api.propagation.PropagationReporter;
import org.apache.syncope.core.provisioning.api.propagation.PropagationTaskInfo;
import org.apache.syncope.core.provisioning.java.pushpull.OutboundMatcher;
import org.apache.syncope.core.provisioning.java.utils.ConnObjectUtils;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.AuthDataAccessor;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.task.AsyncTaskExecutor;

/**
 * Sorts the tasks to be executed according to related
 * {@link org.apache.syncope.core.persistence.api.entity.ExternalResource}'s priority, then execute.
 * Tasks related to resources with NULL priority run after prioritized tasks. When the caller waits, tasks that may
 * write uidOnCreate run one at a time, while the other tasks can run concurrently.
 * Failure during execution of a task related to resource with non-NULL priority are treated as fatal and will interrupt
 * the whole process, resulting in a global failure.
 */
public class PriorityPropagationTaskExecutor extends AbstractPropagationTaskExecutor {

    protected final AuthDataAccessor authDataAccessor;

    protected final AsyncTaskExecutor taskExecutor;

    public PriorityPropagationTaskExecutor(
            final ConnectorManager connectorManager,
            final ConnObjectUtils connObjectUtils,
            final TaskDAO taskDAO,
            final ExternalResourceDAO resourceDAO,
            final PlainSchemaDAO plainSchemaDAO,
            final NotificationManager notificationManager,
            final AuditManager auditManager,
            final TaskDataBinder taskDataBinder,
            final AnyUtilsFactory anyUtilsFactory,
            final TaskUtilsFactory taskUtilsFactory,
            final OutboundMatcher outboundMatcher,
            final PlainAttrValidationManager validator,
            final ApplicationEventPublisher publisher,
            final AuthDataAccessor authDataAccessor,
            final AsyncTaskExecutor taskExecutor) {

        super(connectorManager,
                connObjectUtils,
                taskDAO,
                resourceDAO,
                plainSchemaDAO,
                notificationManager,
                auditManager,
                taskDataBinder,
                anyUtilsFactory,
                taskUtilsFactory,
                outboundMatcher,
                validator,
                publisher);
        this.authDataAccessor = authDataAccessor;
        this.taskExecutor = taskExecutor;
    }

    /**
     * Creates new instances of {@link Callable} for synchronous invocation.
     *
     * @param taskInfo to be executed
     * @param reporter to report propagation execution status
     * @param executor user that triggered the propagation execution
     * @return new {@link Callable} instance for synchronous invocation
     */
    protected Callable<TaskExec<PropagationTask>> newPropagationTaskCallable(
            final PropagationTaskInfo taskInfo,
            final PropagationReporter reporter,
            final String executor) {

        return () -> {
            LOG.debug("Execution started for {}", taskInfo);

            TaskExec<PropagationTask> execution = this.execute(taskInfo, reporter, executor);

            LOG.debug("Execution completed for {} with results {}", taskInfo, execution);

            return execution;
        };
    }

    /**
     * Creates new instances of {@link Callable} for usage with{@link CompletionService}.
     *
     * @param taskInfo to be executed
     * @param reporter to report propagation execution status
     * @param domain executor's domain
     * @param executor user that triggered the propagation execution
     * @param authorities executor's authorities
     * @return new {@link Callable} instance for usage with {@link CompletionService}
     */
    protected Callable<TaskExec<PropagationTask>> newPropagationTaskCallable(
            final PropagationTaskInfo taskInfo,
            final PropagationReporter reporter,
            final String domain,
            final String executor,
            final Set<SyncopeGrantedAuthority> authorities) {

        return () -> AuthContextUtils.callAs(
                domain,
                executor,
                authorities,
                newPropagationTaskCallable(taskInfo, reporter, executor));
    }

    protected boolean failed(
            final PropagationTaskInfo taskInfpo,
            final TaskExec<PropagationTask> exec,
            final ExecStatus execStatus) {

        return execStatus == ExecStatus.FAILURE;
    }

    @Override
    public PropagationReporter execute(
            final Collection<PropagationTaskInfo> taskInfos,
            final boolean nullPriorityAsync,
            final String executor) {

        PropagationReporter reporter = new DefaultPropagationReporter();
        try {
            List<PropagationTaskInfo> prioritizedTasks = taskInfos.stream().
                    filter(task -> task.getResource().getPropagationPriority() != null).
                    sorted(Comparator.comparing(task -> task.getResource().getPropagationPriority())).
                    toList();
            LOG.debug("Propagation tasks sorted by priority, for serial execution: {}", prioritizedTasks);

            List<PropagationTaskInfo> concurrentTasks = taskInfos.stream().
                    filter(task -> !prioritizedTasks.contains(task)).
                    toList();
            LOG.debug("Propagation tasks for concurrent execution: {}", concurrentTasks);

            // first process priority resources sequentially and fail as soon as any propagation failure is reported
            prioritizedTasks.forEach(taskInfo -> {
                TaskExec<PropagationTask> exec = null;
                ExecStatus execStatus;
                String errorMessage = null;
                try {
                    exec = newPropagationTaskCallable(taskInfo, reporter, executor).call();
                    execStatus = ExecStatus.valueOf(exec.getStatus());
                } catch (Exception e) {
                    LOG.error("Unexpected exception", e);
                    execStatus = ExecStatus.FAILURE;
                    errorMessage = e.getMessage();
                }
                if (failed(taskInfo, exec, execStatus)) {
                    throw new PropagationException(
                            taskInfo.getResource().getKey(),
                            Optional.ofNullable(exec).map(Exec::getMessage).orElse(errorMessage));
                }
            });

            // tasks related to resources with uidOnCreate will be sequentially executed
            // then process non-priority resources concurrently...
            if (!concurrentTasks.isEmpty()) {
                CompletionService<TaskExec<PropagationTask>> completionService =
                        new ExecutorCompletionService<>(taskExecutor);
                List<Future<TaskExec<PropagationTask>>> futures = new ArrayList<>();
                List<PropagationTaskInfo> uidOnCreateTasks = new ArrayList<>();

                concurrentTasks.forEach(taskInfo -> {
                    if (!nullPriorityAsync
                            && (taskInfo.getOperation() == ResourceOperation.CREATE
                            || taskInfo.getOperation() == ResourceOperation.UPDATE)
                            && taskInfo.getResource().getProvisionByAnyType(taskInfo.getAnyType())
                            .filter(provision -> StringUtils.isNotBlank(provision.getUidOnCreate()))
                            .isPresent()) {
                        uidOnCreateTasks.add(taskInfo);
                    } else {
                        submitTask(completionService, taskInfo, reporter, executor, nullPriorityAsync)
                                .ifPresent(futures::add);
                    }
                });

                // ...waiting for all callables to complete, if async processing was not required
                if (!nullPriorityAsync) {
                    for (PropagationTaskInfo taskInfo : uidOnCreateTasks) {
                        Optional<Future<TaskExec<PropagationTask>>> future =
                                submitTask(completionService, taskInfo, reporter, executor, false);
                        if (future.isPresent()) {
                            try {
                                future.get().get();
                            } catch (Exception e) {
                                LOG.error("While submitting task with uid on create sequential execution: {}", taskInfo,
                                        e);
                            }
                        }
                    }

                    futures.forEach(future -> {
                        try {
                            future.get();
                        } catch (Exception e) {
                            LOG.error("Unexpected exception", e);
                        }
                    });
                }
            }
        } catch (PropagationException e) {
            LOG.error("Error propagation priority resource", e);
            reporter.onPriorityResourceFailure(e.getResourceName(), taskInfos);
        }

        return reporter;
    }

    private Optional<Future<TaskExec<PropagationTask>>> submitTask(
            final CompletionService<TaskExec<PropagationTask>> completionService,
            final PropagationTaskInfo taskInfo,
            final PropagationReporter reporter,
            final String executor,
            final boolean nullPriorityAsync) {

        String domain = AuthContextUtils.getDomain();
        Set<SyncopeGrantedAuthority> authorities = authDataAccessor.getAuthorities(executor, null);

        try {
            Future<TaskExec<PropagationTask>> future = completionService.submit(
                    newPropagationTaskCallable(taskInfo, reporter, domain, executor, authorities));
            if (nullPriorityAsync) {
                reporter.onSuccessOrNonPriorityResourceFailures(
                        taskInfo, ExecStatus.CREATED, null, null, null, null);
            }
            return Optional.of(future);
        } catch (Exception e) {
            LOG.error("While submitting task for async execution: {}", taskInfo, e);
            rejected(taskInfo, e.getMessage(), reporter, executor);
            return Optional.empty();
        }
    }
}
