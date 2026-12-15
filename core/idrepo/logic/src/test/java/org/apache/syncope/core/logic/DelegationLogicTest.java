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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.common.lib.to.DelegationTO;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.DelegationDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Delegation;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.data.DelegationDataBinder;
import org.apache.syncope.core.spring.security.AccessTokenManager;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class DelegationLogicTest {

    private DelegationDataBinder binder;

    private DelegationDAO delegationDAO;

    private UserDAO userDAO;

    private DelegationLogic logic;

    @BeforeEach
    void setUp() {
        binder = mock(DelegationDataBinder.class);
        delegationDAO = mock(DelegationDAO.class);
        userDAO = mock(UserDAO.class);
        logic = new DelegationLogic(binder, delegationDAO, userDAO, mock(AccessTokenManager.class));
    }

    private static User user(final String key, final String username, final String realmPath) {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(realmPath);

        User user = mock(User.class);
        when(user.getKey()).thenReturn(key);
        when(user.getUsername()).thenReturn(username);
        when(user.getRealm()).thenReturn(realm);
        return user;
    }

    @Test
    void delegatingUserOutsideAuthorizedRealmsIsRejected() {
        User delegating = user("root-key", "root-user", "/");
        doReturn(Optional.of(delegating)).when(userDAO).findById("root-key");

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of(
                    IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm")));

            assertThrows(
                    DelegatedAdministrationException.class,
                    () -> logic.securityChecks("root-key", IdRepoEntitlement.DELEGATION_CREATE));
        }
    }

    @Test
    void delegatingUserInsideAuthorizedRealmsIsAccepted() {
        User delegating = user("sub-key", "sub-user", "/subrealm/child");
        doReturn(Optional.of(delegating)).when(userDAO).findById("sub-key");

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of(
                    IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm")));

            assertDoesNotThrow(() -> logic.securityChecks("sub-key", IdRepoEntitlement.DELEGATION_CREATE));
        }
    }

    @Test
    void ownAccountDelegationIsAcceptedWithoutEntitlement() {
        User delegating = user("subadmin-key", "subadmin", "/subrealm");
        doReturn(Optional.of(delegating)).when(userDAO).findById("subadmin-key");
        doReturn(Optional.of("subadmin-key")).when(userDAO).findKey("subadmin");

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(AuthContextUtils::getUsername).thenReturn("subadmin");
            auth.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of());

            assertDoesNotThrow(
                    () -> logic.securityChecks("subadmin-key", IdRepoEntitlement.DELEGATION_CREATE));
        }
    }

    @Test
    void ownAccountDelegationIsAcceptedWithEntitlementOnOwnRealm() {
        User delegating = user("subadmin-key", "subadmin", "/subrealm");
        doReturn(Optional.of(delegating)).when(userDAO).findById("subadmin-key");
        doReturn(Optional.of("subadmin-key")).when(userDAO).findKey("subadmin");

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(AuthContextUtils::getUsername).thenReturn("subadmin");
            auth.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of(
                    IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm")));

            assertDoesNotThrow(
                    () -> logic.securityChecks("subadmin-key", IdRepoEntitlement.DELEGATION_CREATE));
        }
    }

    @Test
    void delegatingUserIsRejectedWithoutEntitlement() {
        User delegating = user("other-key", "other-user", "/subrealm");
        doReturn(Optional.of(delegating)).when(userDAO).findById("other-key");

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of());

            assertThrows(
                    DelegatedAdministrationException.class,
                    () -> logic.securityChecks("other-key", IdRepoEntitlement.DELEGATION_CREATE));
        }
    }

    @Test
    void listFiltersByAuthorizedRealms() {
        User rootDelegating = user("root-key", "root-user", "/");
        User subrealmDelegating = user("sub-key", "sub-user", "/subrealm");

        Delegation rootDelegation = mock(Delegation.class);
        when(rootDelegation.getDelegating()).thenReturn(rootDelegating);
        Delegation subrealmDelegation = mock(Delegation.class);
        when(subrealmDelegation.getDelegating()).thenReturn(subrealmDelegating);

        DelegationTO rootTO = new DelegationTO();
        rootTO.setKey("root-delegation");
        DelegationTO subrealmTO = new DelegationTO();
        subrealmTO.setKey("subrealm-delegation");

        doReturn(List.of(rootDelegation, subrealmDelegation)).when(delegationDAO).findAll();
        when(binder.getDelegationTO(rootDelegation)).thenReturn(rootTO);
        when(binder.getDelegationTO(subrealmDelegation)).thenReturn(subrealmTO);

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of(
                    IdRepoEntitlement.DELEGATION_LIST, Set.of("/subrealm")));

            assertEquals(List.of(subrealmTO), logic.list());
        }
    }

    @Test
    void listReturnsAllDelegationsForRootCaller() {
        User rootDelegating = user("root-key", "root-user", "/");
        User subrealmDelegating = user("sub-key", "sub-user", "/subrealm");

        Delegation rootDelegation = mock(Delegation.class);
        when(rootDelegation.getDelegating()).thenReturn(rootDelegating);
        Delegation subrealmDelegation = mock(Delegation.class);
        when(subrealmDelegation.getDelegating()).thenReturn(subrealmDelegating);

        DelegationTO rootTO = new DelegationTO();
        rootTO.setKey("root-delegation");
        DelegationTO subrealmTO = new DelegationTO();
        subrealmTO.setKey("subrealm-delegation");

        doReturn(List.of(rootDelegation, subrealmDelegation)).when(delegationDAO).findAll();
        when(binder.getDelegationTO(rootDelegation)).thenReturn(rootTO);
        when(binder.getDelegationTO(subrealmDelegation)).thenReturn(subrealmTO);

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of(
                    IdRepoEntitlement.DELEGATION_LIST, Set.of("/")));

            assertEquals(List.of(rootTO, subrealmTO), logic.list());
        }
    }

    @Test
    void listWithoutDelegationListReturnsOnlyOwnDelegations() {
        User subrealmDelegating = user("sub-key", "sub-user", "/subrealm");

        Delegation subrealmDelegation = mock(Delegation.class);
        when(subrealmDelegation.getDelegating()).thenReturn(subrealmDelegating);
        DelegationTO subrealmTO = new DelegationTO();
        subrealmTO.setKey("subrealm-delegation");

        doReturn(Optional.of(subrealmDelegating)).when(userDAO).findByUsername("subadmin");
        doReturn(List.of(subrealmDelegation)).when(delegationDAO).findByDelegating(subrealmDelegating);
        when(binder.getDelegationTO(subrealmDelegation)).thenReturn(subrealmTO);

        try (MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class)) {
            auth.when(AuthContextUtils::getUsername).thenReturn("subadmin");
            auth.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of());

            assertEquals(List.of(subrealmTO), logic.list());
        }
    }
}
