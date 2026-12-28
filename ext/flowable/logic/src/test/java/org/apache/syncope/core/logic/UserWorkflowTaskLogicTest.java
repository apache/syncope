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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import org.apache.syncope.common.lib.to.UserTO;
import org.apache.syncope.common.lib.to.WorkflowTaskExecInput;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.flowable.api.WorkflowTaskManager;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.UserWorkflowResult;
import org.apache.syncope.core.provisioning.api.data.UserDataBinder;
import org.apache.syncope.core.provisioning.api.propagation.PropagationManager;
import org.apache.syncope.core.provisioning.api.propagation.PropagationTaskExecutor;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class UserWorkflowTaskLogicTest {

    private WorkflowTaskManager wfTaskManager;

    private UserDataBinder binder;

    private UserDAO userDAO;

    private UserWorkflowTaskLogic logic;

    @BeforeEach
    void setUp() {
        wfTaskManager = mock(WorkflowTaskManager.class);
        binder = mock(UserDataBinder.class);
        userDAO = mock(UserDAO.class);
        logic = new UserWorkflowTaskLogic(
                wfTaskManager,
                mock(PropagationManager.class),
                mock(PropagationTaskExecutor.class),
                binder,
                userDAO);

        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "delegated", "password",
                List.of(new SyncopeGrantedAuthority(IdRepoEntitlement.USER_UPDATE, "/even"))));
    }

    @AfterEach
    void clearAuthContext() {
        SecurityContextHolder.clearContext();
    }

    private User user(final String realmPath) {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(realmPath);

        User user = mock(User.class);
        when(user.getKey()).thenReturn("userKey");
        when(user.getRealm()).thenReturn(realm);
        return user;
    }

    private WorkflowTaskExecInput input() {
        WorkflowTaskExecInput input = new WorkflowTaskExecInput();
        input.setUserKey("userKey");
        return input;
    }

    @Test
    void executeNextTaskIsAllowedOnOwnRealms() {
        User user = user("/even");
        when(userDAO.authFind("userKey")).thenReturn(user);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of());
        when(wfTaskManager.executeNextTask(any(WorkflowTaskExecInput.class))).
                thenReturn(new UserWorkflowResult<>("userKey", null, Set.of()));

        UserTO userTO = new UserTO();
        userTO.setKey("userKey");
        when(binder.getUserTO("userKey")).thenReturn(userTO);

        assertEquals(userTO, logic.executeNextTask(input()));

        verify(userDAO).securityChecks(eq(Set.of("/even")), eq("userKey"), eq("/even"), any());
    }

    @Test
    void executeNextTaskIsForbiddenOnForeignRealms() {
        User user = user("/odd");
        when(userDAO.authFind("userKey")).thenReturn(user);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of());
        doThrow(new DelegatedAdministrationException("/odd", "USER", "userKey")).
                when(userDAO).securityChecks(any(), any(), any(), any());

        assertThrows(DelegatedAdministrationException.class, () -> logic.executeNextTask(input()));

        verify(wfTaskManager, never()).executeNextTask(any());
    }
}
