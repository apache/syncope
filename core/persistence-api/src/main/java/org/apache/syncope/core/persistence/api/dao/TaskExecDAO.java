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
package org.apache.syncope.core.persistence.api.dao;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.syncope.common.lib.types.TaskType;
import org.apache.syncope.core.persistence.api.entity.task.Task;
import org.apache.syncope.core.persistence.api.entity.task.TaskExec;
import org.springframework.data.domain.Pageable;

public interface TaskExecDAO extends DAO<TaskExec<?>> {

    <T extends Task<T>> Optional<TaskExec<T>> findById(TaskType type, String key);

    List<TaskExec<?>> findRecent(int max);

    Optional<? extends TaskExec<?>> findLatestStarted(TaskType type, Task<?> task);

    /**
     * Returns the latest started execution for each of the given tasks.
     * The default implementation falls back to one call per task; persistence backends may override it with a
     * batched query.
     *
     * @param type task type
     * @param tasks tasks to look up
     * @return latest started execution by task key
     */
    default Map<String, TaskExec<?>> findLatestStarted(final TaskType type, final Collection<? extends Task<?>> tasks) {
        Map<String, TaskExec<?>> result = new HashMap<>();
        tasks.forEach(task -> findLatestStarted(type, task).ifPresent(exec -> result.put(task.getKey(), exec)));
        return result;
    }

    Optional<? extends TaskExec<?>> findLatestEnded(TaskType type, Task<?> task);

    long count(Task<?> task, OffsetDateTime before, OffsetDateTime after);

    List<TaskExec<?>> findAll(
            Task<?> task,
            OffsetDateTime before,
            OffsetDateTime after,
            Pageable pageable);

    void delete(TaskType type, String key);
}
