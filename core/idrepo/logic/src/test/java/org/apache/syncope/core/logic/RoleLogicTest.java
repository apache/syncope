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
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import java.util.Optional;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.to.RoleTO;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.RoleDAO;
import org.apache.syncope.core.persistence.api.entity.Role;
import org.apache.syncope.core.provisioning.api.data.RoleDataBinder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RoleLogicTest {

    private RoleDataBinder binder;

    private RoleDAO roleDAO;

    private RoleLogic logic;

    @BeforeEach
    void setUp() {
        binder = mock(RoleDataBinder.class);
        roleDAO = mock(RoleDAO.class);
        logic = new RoleLogic(binder, roleDAO);
    }

    @Test
    void createRejectsKeymasterEntitlement() {
        RoleTO to = new RoleTO();
        to.setKey("key");
        to.getEntitlements().add(IdRepoEntitlement.KEYMASTER);

        SyncopeClientException ex = assertThrows(SyncopeClientException.class, () -> logic.create(to));
        assertEquals(ClientExceptionType.InvalidRole, ex.getType());
    }

    @Test
    void updateRejectsKeymasterEntitlement() {
        Role role = mock(Role.class);
        doReturn(Optional.of(role)).when(roleDAO).findById("key");

        RoleTO to = new RoleTO();
        to.setKey("key");
        to.getEntitlements().add(IdRepoEntitlement.KEYMASTER);

        SyncopeClientException ex = assertThrows(SyncopeClientException.class, () -> logic.update(to));
        assertEquals(ClientExceptionType.InvalidRole, ex.getType());
    }
}
