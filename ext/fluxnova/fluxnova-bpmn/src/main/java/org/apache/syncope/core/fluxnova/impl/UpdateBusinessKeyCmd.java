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

import org.finos.fluxnova.bpm.engine.impl.interceptor.Command;
import org.finos.fluxnova.bpm.engine.impl.interceptor.CommandContext;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.ExecutionEntity;

/**
 * Command which updates the business key of a process instance: Fluxnova's {@code RuntimeService}
 * does not expose this operation, which is required to keep the process instance id associated
 * with the user it refers to.
 */
public class UpdateBusinessKeyCmd implements Command<Void> {

    private final String procInstId;

    private final String businessKey;

    public UpdateBusinessKeyCmd(final String procInstId, final String businessKey) {
        this.procInstId = procInstId;
        this.businessKey = businessKey;
    }

    @Override
    public Void execute(final CommandContext context) {
        ExecutionEntity execution = context.getExecutionManager().findExecutionById(procInstId);
        if (execution != null) {
            execution.setProcessBusinessKey(businessKey);
        }

        return null;
    }
}
