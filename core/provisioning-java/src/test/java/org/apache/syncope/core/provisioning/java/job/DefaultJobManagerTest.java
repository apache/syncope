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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.apache.syncope.common.keymaster.client.api.ConfParamOps;
import org.apache.syncope.core.persistence.api.DomainHolder;
import org.apache.syncope.core.persistence.api.dao.ImplementationDAO;
import org.apache.syncope.core.persistence.api.dao.JobStatusDAO;
import org.apache.syncope.core.persistence.api.dao.ReportDAO;
import org.apache.syncope.core.persistence.api.dao.TaskDAO;
import org.apache.syncope.core.persistence.api.entity.task.TaskUtilsFactory;
import org.apache.syncope.core.spring.security.SecurityProperties;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;

class DefaultJobManagerTest {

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
}
