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
package org.apache.syncope.core.persistence.neo4j.inner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.apache.syncope.core.persistence.api.dao.JobStatusDAO;
import org.apache.syncope.core.persistence.api.entity.JobStatus;
import org.apache.syncope.core.persistence.neo4j.AbstractTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class JobStatusTest extends AbstractTest {

    @Autowired
    private JobStatusDAO jobStatusDAO;

    @Test
    void lockAndUnlock() {
        String key = "job-" + UUID.randomUUID();

        assertEquals(JobStatusDAO.UNKNOWN_STATUS, jobStatusDAO.get(key));

        assertTrue(jobStatusDAO.lock(key));
        assertEquals(JobStatusDAO.JOB_FIRED_STATUS, jobStatusDAO.get(key));
        assertFalse(jobStatusDAO.lock(key));

        jobStatusDAO.unlock(key);
        assertEquals(JobStatusDAO.UNKNOWN_STATUS, jobStatusDAO.get(key));
    }

    @Test
    void setAndGet() {
        String key = "job-" + UUID.randomUUID();
        assertTrue(jobStatusDAO.lock(key));

        jobStatusDAO.set(key, "Started");
        assertEquals("Started", jobStatusDAO.get(key));

        String longStatus = "Started " + "x".repeat(1000);
        jobStatusDAO.set(key, longStatus);
        assertEquals(longStatus, jobStatusDAO.get(key));
    }

    @Test
    void findAll() {
        String key = "job-" + UUID.randomUUID();
        assertTrue(jobStatusDAO.lock(key));

        String status = "Started " + "x".repeat(1000);
        jobStatusDAO.set(key, status);

        JobStatus jobStatus = jobStatusDAO.findAll().stream().
                filter(candidate -> key.equals(candidate.getKey())).
                findFirst().
                orElseThrow();
        assertEquals(status, jobStatus.getStatus());
    }
}
