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

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.apache.syncope.core.persistence.api.DomainHolder;
import org.apache.syncope.core.persistence.api.dao.ImplementationDAO;
import org.apache.syncope.core.provisioning.api.job.JobExecutionContext;
import org.apache.syncope.core.provisioning.api.job.JobExecutionException;
import org.apache.syncope.core.provisioning.api.job.JobManager;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.AuthDataAccessor;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

class TaskJobTest {

    @Test
    @SuppressWarnings("unchecked")
    void missingExecutorFailsClosed() {
        DomainHolder<String> domainHolder = mock(DomainHolder.class);
        when(domainHolder.getDomains()).thenReturn(Map.of("master", "domain"));

        AuthDataAccessor authDataAccessor = mock(AuthDataAccessor.class);
        when(authDataAccessor.getAuthorities("ghost", null)).
                thenThrow(new UsernameNotFoundException("Could not find any user with username ghost"));

        TaskJob job = new TaskJob();
        ReflectionTestUtils.setField(job, "domainHolder", domainHolder);
        ReflectionTestUtils.setField(job, "implementationDAO", mock(ImplementationDAO.class));
        ReflectionTestUtils.setField(job, "authDataAccessor", authDataAccessor);

        JobExecutionContext context = new JobExecutionContext(
                "master",
                "task-job",
                "ghost",
                false);
        context.data().put(JobManager.TASK_KEY, "task-1");

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(() -> AuthContextUtils.callAsAdmin(any(), any())).
                    thenAnswer(invocation -> invocation.<java.util.concurrent.Callable<?>>getArgument(1).call());

            JobExecutionException e = assertThrows(JobExecutionException.class, () -> job.execute(context));
            assertTrue(e.getMessage().contains("ghost"));
        }
    }
}
