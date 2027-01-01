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
package org.apache.syncope.core.provisioning.java.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.syncope.common.keymaster.client.api.ConfParamOps;
import org.apache.syncope.common.lib.types.TaskType;
import org.apache.syncope.core.persistence.api.DomainHolder;
import org.apache.syncope.core.persistence.api.dao.ImplementationDAO;
import org.apache.syncope.core.persistence.api.dao.JobStatusDAO;
import org.apache.syncope.core.persistence.api.dao.ReportDAO;
import org.apache.syncope.core.persistence.api.dao.TaskDAO;
import org.apache.syncope.core.persistence.api.entity.task.SchedTask;
import org.apache.syncope.core.persistence.api.entity.task.Task;
import org.apache.syncope.core.persistence.api.entity.task.TaskUtils;
import org.apache.syncope.core.persistence.api.entity.task.TaskUtilsFactory;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.SecurityProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.context.ConfigurableApplicationContext;

class DefaultJobManagerTest {

    private static final String DOMAIN = "test";

    private static class TestDefaultJobManager extends DefaultJobManager {

        private final Map<String, String> executors = new HashMap<>();

        TestDefaultJobManager(
                final DomainHolder<?> domainHolder,
                final SyncopeTaskScheduler scheduler,
                final JobStatusDAO jobStatusDAO,
                final TaskDAO taskDAO,
                final ReportDAO reportDAO,
                final ImplementationDAO implementationDAO,
                final TaskUtilsFactory taskUtilsFactory,
                final ConfParamOps confParamOps,
                final SecurityProperties securityProperties,
                final ConfigurableApplicationContext ctx) {

            super(
                    domainHolder,
                    scheduler,
                    jobStatusDAO,
                    taskDAO,
                    reportDAO,
                    implementationDAO,
                    taskUtilsFactory,
                    confParamOps,
                    securityProperties,
                    ctx);
        }

        @Override
        protected void register(
                final String domain,
                final SchedTask task,
                final String cronExpression,
                final OffsetDateTime startAt,
                final String executor,
                final boolean dryRun,
                final Map<String, Object> jobData) {

            executors.put(task.getKey(), executor);
        }
    }

    private TaskDAO taskDAO;

    private SecurityProperties securityProperties;

    private TestDefaultJobManager jobManager;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        taskDAO = mock(TaskDAO.class);
        securityProperties = mock(SecurityProperties.class);
        when(securityProperties.getAdminUser()).thenReturn("admin");

        ReportDAO reportDAO = mock(ReportDAO.class);
        doReturn(List.of()).when(reportDAO).findAll();

        List.of(TaskType.SCHEDULED, TaskType.PULL, TaskType.PUSH, TaskType.MACRO, TaskType.LIVE_SYNC).
                forEach(type -> doReturn(List.of()).when(taskDAO).findAll(type));

        TaskUtils taskUtils = mock(TaskUtils.class);
        when(taskUtils.getType()).thenReturn(TaskType.SCHEDULED);
        TaskUtilsFactory taskUtilsFactory = mock(TaskUtilsFactory.class);
        when(taskUtilsFactory.getInstance(any(Task.class))).thenReturn(taskUtils);

        jobManager = new TestDefaultJobManager(
                mock(DomainHolder.class),
                mock(SyncopeTaskScheduler.class),
                mock(JobStatusDAO.class),
                taskDAO,
                reportDAO,
                mock(ImplementationDAO.class),
                taskUtilsFactory,
                mock(ConfParamOps.class),
                securityProperties,
                mock(ConfigurableApplicationContext.class));
    }

    private void loadWithTask(final SchedTask task) {
        doReturn(List.of(task)).when(taskDAO).findAll(TaskType.SCHEDULED);

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(() -> AuthContextUtils.runAsAdmin(
                    anyString(), any(Runnable.class))).
                    thenAnswer(invocation -> {
                        invocation.<Runnable>getArgument(1).run();
                        return null;
                    });

            jobManager.load(DOMAIN);
        }
    }

    private static DefaultJobManager jobManager(final JobStatusDAO jobStatusDAO) {
        return new DefaultJobManager(
                mock(DomainHolder.class),
                mock(SyncopeTaskScheduler.class),
                jobStatusDAO,
                mock(TaskDAO.class),
                mock(ReportDAO.class),
                mock(ImplementationDAO.class),
                mock(TaskUtilsFactory.class),
                mock(ConfParamOps.class),
                mock(SecurityProperties.class),
                mock(ConfigurableApplicationContext.class));
    }

    @Test
    void isRunning() {
        JobStatusDAO jobStatusDAO = mock(JobStatusDAO.class);

        when(jobStatusDAO.get("notRunning")).thenReturn(JobStatusDAO.UNKNOWN_STATUS);
        assertFalse(jobManager(jobStatusDAO).isRunning("notRunning"));

        when(jobStatusDAO.get("running")).thenReturn(JobStatusDAO.JOB_FIRED_STATUS);
        assertTrue(jobManager(jobStatusDAO).isRunning("running"));

        // running state must be checked without attempting any lock: a concurrent job start would make the
        // lock insertion fail with a duplicate key, thus poisoning the transaction of the calling thread
        verify(jobStatusDAO, never()).lock(anyString());
        verify(jobStatusDAO, never()).unlock(anyString());
    }

    @Test
    void loadUsesPersistedExecutor() {
        SchedTask task = mock(SchedTask.class);
        when(task.getKey()).thenReturn("task-1");
        when(task.getName()).thenReturn("task");
        when(task.getExecutor()).thenReturn("restricted");

        loadWithTask(task);

        assertEquals("restricted", jobManager.executors.get("task-1"));
    }

    @Test
    void loadFallsBackToAdminWhenExecutorIsNull() {
        SchedTask task = mock(SchedTask.class);
        when(task.getKey()).thenReturn("task-1");
        when(task.getName()).thenReturn("task");
        when(task.getExecutor()).thenReturn(null);

        loadWithTask(task);

        assertEquals("admin", jobManager.executors.get("task-1"));
    }
}
