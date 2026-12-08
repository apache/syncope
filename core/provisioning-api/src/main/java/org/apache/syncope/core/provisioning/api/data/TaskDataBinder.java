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
package org.apache.syncope.core.provisioning.api.data;

import java.util.Locale;
import java.util.Map;
import org.apache.syncope.common.lib.form.SyncopeForm;
import org.apache.syncope.common.lib.to.ExecTO;
import org.apache.syncope.common.lib.to.SchedTaskTO;
import org.apache.syncope.common.lib.to.TaskTO;
import org.apache.syncope.core.persistence.api.entity.task.MacroTask;
import org.apache.syncope.core.persistence.api.entity.task.SchedTask;
import org.apache.syncope.core.persistence.api.entity.task.Task;
import org.apache.syncope.core.persistence.api.entity.task.TaskExec;
import org.apache.syncope.core.persistence.api.entity.task.TaskUtils;

public interface TaskDataBinder {

    SchedTask createSchedTask(SchedTaskTO taskTO, TaskUtils taskUtil);

    void updateSchedTask(SchedTask task, SchedTaskTO taskTO, TaskUtils taskUtil);

    String buildRefDesc(Task<?> task);

    ExecTO getExecTO(TaskExec<?> execution);

    <T extends TaskTO> T getTaskTO(Task<?> task, TaskUtils taskUtil, boolean details);

    /**
     * Same as {@link #getTaskTO(Task, TaskUtils, boolean)}, but reusing the latest started executions already
     * computed for a batch of tasks.
     *
     * @param task task
     * @param taskUtil task utilities
     * @param details whether detailed information is to be included
     * @param latestStarted latest started execution by task key, or {@code null} to look it up on the fly
     * @param <T> task transfer object type
     * @return task transfer object
     */
    default <T extends TaskTO> T getTaskTO(
            final Task<?> task,
            final TaskUtils taskUtil,
            final boolean details,
            final Map<String, TaskExec<?>> latestStarted) {

        return getTaskTO(task, taskUtil, details);
    }

    SyncopeForm getMacroTaskForm(MacroTask task, Locale locale);
}
