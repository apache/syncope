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
package org.apache.syncope.core.logic;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.apache.syncope.common.lib.to.PullTaskTO;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.TaskType;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.api.dao.JobStatusDAO;
import org.apache.syncope.core.persistence.api.dao.NotificationDAO;
import org.apache.syncope.core.persistence.api.dao.TaskDAO;
import org.apache.syncope.core.persistence.api.dao.TaskExecDAO;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.task.PullTask;
import org.apache.syncope.core.persistence.api.entity.task.TaskUtils;
import org.apache.syncope.core.persistence.api.entity.task.TaskUtilsFactory;
import org.apache.syncope.core.provisioning.api.data.TaskDataBinder;
import org.apache.syncope.core.provisioning.api.job.JobManager;
import org.apache.syncope.core.provisioning.api.notification.NotificationJobDelegate;
import org.apache.syncope.core.provisioning.api.propagation.PropagationTaskExecutor;
import org.apache.syncope.core.provisioning.java.job.SyncopeTaskScheduler;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class TaskLogicTest {

    private static Realm realm(final String fullPath) {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(fullPath);
        return realm;
    }

    private static void authenticate(final String entitlement, final String realm) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "user",
                        "password",
                        List.of(new SyncopeGrantedAuthority(entitlement, realm))));
    }

    private TaskDAO taskDAO;

    private TaskDataBinder binder;

    private JobManager jobManager;

    private TaskLogic logic;

    @BeforeEach
    void setUp() {
        taskDAO = mock(TaskDAO.class);
        binder = mock(TaskDataBinder.class);
        jobManager = mock(JobManager.class);

        logic = new TaskLogic(
                jobManager,
                mock(SyncopeTaskScheduler.class),
                mock(JobStatusDAO.class),
                taskDAO,
                mock(TaskExecDAO.class),
                mock(ExternalResourceDAO.class),
                mock(NotificationDAO.class),
                binder,
                mock(PropagationTaskExecutor.class),
                mock(NotificationJobDelegate.class),
                mock(TaskUtilsFactory.class));
    }

    @AfterEach
    void clearAuthContext() {
        SecurityContextHolder.clearContext();
    }

    private PullTask pullTask(final String destinationRealm) {
        PullTask task = mock(PullTask.class);
        TaskUtils taskUtils = mock(TaskUtils.class);
        when(taskUtils.getType()).thenReturn(TaskType.PULL);
        Realm destination = realm(destinationRealm);
        when(task.getDestinationRealm()).thenReturn(destination);
        when(task.getKey()).thenReturn("pullTask");
        when(task.isActive()).thenReturn(true);
        doReturn(Optional.of(task)).when(taskDAO).findById(TaskType.PULL, "pullTask");
        doReturn(Optional.of(task)).when(taskDAO).findById("pullTask");
        when(logic.taskUtilsFactory.getInstance(task)).thenReturn(taskUtils);
        return task;
    }

    @Test
    void readPullTaskRequiresRealmAuthorization() {
        pullTask("/odd");

        authenticate(IdRepoEntitlement.TASK_READ, "/even");
        assertThrows(
                DelegatedAdministrationException.class,
                () -> logic.read(TaskType.PULL, "pullTask", false));
        verify(binder, never()).getTaskTO(any(), any(), anyBoolean());

        authenticate(IdRepoEntitlement.TASK_READ, "/odd");
        PullTaskTO result = new PullTaskTO();
        result.setKey("pullTask");
        when(binder.getTaskTO(any(), any(), anyBoolean())).thenReturn(result);
        assertNotNull(logic.read(TaskType.PULL, "pullTask", false));
    }

    @Test
    void createPullTaskRequiresRealmAuthorizationOnDestination() {
        PullTaskTO taskTO = new PullTaskTO();
        taskTO.setDestinationRealm("/odd");
        TaskUtils taskUtils = mock(TaskUtils.class);
        when(taskUtils.getType()).thenReturn(TaskType.PULL);
        when(logic.taskUtilsFactory.getInstance(taskTO)).thenReturn(taskUtils);

        authenticate(IdRepoEntitlement.TASK_CREATE, "/even");
        assertThrows(
                DelegatedAdministrationException.class,
                () -> logic.createSchedTask(TaskType.PULL, taskTO));
        verify(binder, never()).createSchedTask(any(), any());
    }

    @Test
    void executePullTaskRequiresRealmAuthorizationOnDestination() {
        PullTask task = pullTask("/odd");

        authenticate(IdRepoEntitlement.TASK_EXECUTE, "/even");
        assertThrows(
                DelegatedAdministrationException.class,
                () -> logic.doExecute(task, null, false, java.util.Map.of()));
        verify(jobManager, never()).execute(any(), any(), any(), anyBoolean(), any());
    }

    @Test
    void deletePullTaskRequiresRealmAuthorization() {
        pullTask("/odd");

        authenticate(IdRepoEntitlement.TASK_DELETE, "/even");
        assertThrows(DelegatedAdministrationException.class, () -> logic.delete(TaskType.PULL, "pullTask"));
        verify(taskDAO, never()).delete(any());
    }

    @Test
    void createPullTaskPersistsCurrentUserAsExecutor() {
        PullTaskTO taskTO = new PullTaskTO();
        taskTO.setDestinationRealm("/");
        TaskUtils taskUtils = mock(TaskUtils.class);
        when(taskUtils.getType()).thenReturn(TaskType.PULL);
        when(logic.taskUtilsFactory.getInstance(taskTO)).thenReturn(taskUtils);

        PullTask created = mock(PullTask.class);
        when(created.getKey()).thenReturn("newPullTask");
        when(binder.createSchedTask(taskTO, taskUtils)).thenReturn(created);
        doReturn(created).when(taskDAO).save(created);
        PullTaskTO resultTO = new PullTaskTO();
        resultTO.setKey("newPullTask");
        when(binder.getTaskTO(created, taskUtils, false)).thenReturn(resultTO);

        authenticate(IdRepoEntitlement.TASK_CREATE, "/");
        logic.createSchedTask(TaskType.PULL, taskTO);

        verify(created).setExecutor("user");
        verify(jobManager).register(created, "user");
    }

    @Test
    void updatePullTaskPersistsCurrentUserAsExecutor() {
        PullTask task = pullTask("/");
        TaskUtils taskUtils = mock(TaskUtils.class);
        when(taskUtils.getType()).thenReturn(TaskType.PULL);
        when(logic.taskUtilsFactory.getInstance(task)).thenReturn(taskUtils);

        PullTaskTO taskTO = new PullTaskTO();
        taskTO.setKey("pullTask");
        taskTO.setDestinationRealm("/");
        PullTaskTO resultTO = new PullTaskTO();
        resultTO.setKey("pullTask");
        doReturn(task).when(taskDAO).save(task);
        when(binder.getTaskTO(task, taskUtils, false)).thenReturn(resultTO);

        authenticate(IdRepoEntitlement.TASK_UPDATE, "/");
        logic.updateSchedTask(TaskType.PULL, taskTO);

        verify(binder).updateSchedTask(task, taskTO, taskUtils);
        verify(task).setExecutor("user");
        verify(jobManager).register(task, "user");
    }
}
