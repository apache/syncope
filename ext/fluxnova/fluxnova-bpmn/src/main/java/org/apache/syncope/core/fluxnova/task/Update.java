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
package org.apache.syncope.core.fluxnova.task;

import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.core.fluxnova.impl.FluxnovaRuntimeUtils;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.UserWorkflowResult;
import org.apache.syncope.core.provisioning.api.data.UserDataBinder;
import org.finos.fluxnova.bpm.engine.delegate.DelegateExecution;

public class Update extends FluxnovaServiceTask {

    protected final UserDataBinder dataBinder;

    public Update(final UserDataBinder dataBinder) {
        this.dataBinder = dataBinder;
    }

    @Override
    protected void doExecute(final DelegateExecution execution) {
        UserUR req = FluxnovaRuntimeUtils.getVariable(execution, FluxnovaRuntimeUtils.USER_UR, UserUR.class);
        if (req == null || req.isEmpty()) {
            LOG.warn("No actual update is to be performed: empty or null request");
        } else {
            User user = FluxnovaRuntimeUtils.getVariable(execution, FluxnovaRuntimeUtils.USER, User.class);

            UserWorkflowResult.PropagationInfo propInfo = dataBinder.update(user, req);

            // report updated user and propagation by resource as result
            execution.setVariable(FluxnovaRuntimeUtils.USER, user);
            execution.setVariable(FluxnovaRuntimeUtils.PROP_BY_RESOURCE, propInfo.user());
            execution.setVariable(FluxnovaRuntimeUtils.PROP_BY_LINKEDACCOUNT, propInfo.linkedAccount());
        }
    }
}
