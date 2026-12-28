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
package org.apache.syncope.core.flowable.task;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.core.flowable.impl.FlowableRuntimeUtils;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.UserWorkflowResult;
import org.apache.syncope.core.provisioning.api.data.UserDataBinder;
import org.apache.syncope.core.workflow.api.WorkflowException;
import org.flowable.engine.delegate.DelegateExecution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PasswordResetTest {

    private UserDataBinder dataBinder;

    private PasswordReset passwordReset;

    @BeforeEach
    void setUp() {
        dataBinder = mock(UserDataBinder.class);
        passwordReset = new PasswordReset(dataBinder, mock(UserDAO.class));
    }

    private DelegateExecution execution(final User user, final String token, final String password) {
        DelegateExecution execution = mock(DelegateExecution.class);
        when(execution.getVariable(FlowableRuntimeUtils.USER, User.class)).thenReturn(user);
        when(execution.getVariable(FlowableRuntimeUtils.TOKEN, String.class)).thenReturn(token);
        when(execution.getVariable(FlowableRuntimeUtils.PASSWORD, String.class)).thenReturn(password);
        return execution;
    }

    @Test
    void noPendingTokenFails() {
        User user = mock(User.class);
        when(user.getToken()).thenReturn(null);

        assertThrows(WorkflowException.class,
                () -> passwordReset.doExecute(execution(user, null, "newPassword123")));
    }

    @Test
    void wrongTokenFails() {
        User user = mock(User.class);
        when(user.getToken()).thenReturn("expectedToken");
        when(user.checkToken("wrongToken")).thenReturn(false);

        assertThrows(WorkflowException.class,
                () -> passwordReset.doExecute(execution(user, "wrongToken", "newPassword123")));
    }

    @Test
    void matchingTokenUpdatesPassword() {
        User user = mock(User.class);
        when(user.getToken()).thenReturn("expectedToken");
        when(user.checkToken("expectedToken")).thenReturn(true);
        when(user.getKey()).thenReturn("userKey");
        when(dataBinder.update(any(User.class), any(UserUR.class))).
                thenReturn(new UserWorkflowResult.PropagationInfo(null, null));

        passwordReset.doExecute(execution(user, "expectedToken", "newPassword123"));

        verify(user).removeToken();
    }
}
