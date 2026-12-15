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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.to.DelegationTO;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.DelegationDAO;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Delegation;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.data.DelegationDataBinder;
import org.apache.syncope.core.spring.security.AccessTokenManager;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DelegationLogicTest {

    private static final String DELEGATING = "11111111-1111-1111-1111-111111111111";

    private DelegationDataBinder binder;

    private DelegationDAO delegationDAO;

    private UserDAO userDAO;

    private AccessTokenManager accessTokenManager;

    private DelegationLogic logic;

    @BeforeEach
    void setUp() {
        binder = mock(DelegationDataBinder.class);
        delegationDAO = mock(DelegationDAO.class);
        userDAO = mock(UserDAO.class);
        accessTokenManager = mock(AccessTokenManager.class);
        logic = new DelegationLogic(binder, delegationDAO, userDAO, accessTokenManager);
    }

    @AfterEach
    void tearDown() {
        LogicTestAuth.clear();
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
    void readMissing() {
        doReturn(Optional.empty()).when(delegationDAO).findById("missing");

        assertThrows(NotFoundException.class, () -> logic.read("missing"));
    }

    @Test
    void read() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_READ, Set.of(SyncopeConstants.ROOT_REALM)));

        User delegating = user(DELEGATING, "delegating", SyncopeConstants.ROOT_REALM);
        doReturn(Optional.of(delegating)).when(userDAO).findById(DELEGATING);

        Delegation delegation = mock(Delegation.class);
        DelegationTO to = new DelegationTO();
        to.setKey("key");

        when(delegation.getDelegating()).thenReturn(delegating);
        doReturn(Optional.of(delegation)).when(delegationDAO).findById("key");
        when(binder.getDelegationTO(delegation)).thenReturn(to);

        assertSame(to, logic.read("key"));
    }

    @Test
    void listWithoutListEntitlement() {
        doReturn(Optional.empty()).when(userDAO).findByUsername("unauthenticated");

        assertThrows(NotFoundException.class, () -> logic.list());
    }

    @Test
    void listWithListEntitlement() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_LIST, Set.of(SyncopeConstants.ROOT_REALM)));

        User delegating = user(DELEGATING, "delegating", SyncopeConstants.ROOT_REALM);
        Delegation delegation = mock(Delegation.class);
        when(delegation.getDelegating()).thenReturn(delegating);

        DelegationTO to = new DelegationTO();
        to.setKey("key");

        doReturn(List.of(delegation)).when(delegationDAO).findAll();
        when(binder.getDelegationTO(delegation)).thenReturn(to);

        assertEquals(List.of(to), logic.list());
    }

    @Test
    void create() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_CREATE, Set.of(SyncopeConstants.ROOT_REALM)));

        User delegating = user(DELEGATING, "delegating", SyncopeConstants.ROOT_REALM);
        doReturn(Optional.of(delegating)).when(userDAO).findById(DELEGATING);

        DelegationTO to = new DelegationTO();
        to.setKey("key");
        to.setDelegating(DELEGATING);

        Delegation delegation = mock(Delegation.class);
        when(delegation.getDelegated()).thenAnswer(ic -> mock(User.class));
        when(binder.create(to)).thenReturn(delegation);
        when(delegationDAO.save(delegation)).thenReturn(delegation);
        when(binder.getDelegationTO(delegation)).thenReturn(to);

        assertSame(to, logic.create(to));
    }

    @Test
    void updateMissing() {
        DelegationTO to = new DelegationTO();
        to.setKey("missing");
        doReturn(Optional.empty()).when(delegationDAO).findById("missing");

        assertThrows(NotFoundException.class, () -> logic.update(to));
    }

    @Test
    void update() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_UPDATE, Set.of(SyncopeConstants.ROOT_REALM)));

        User delegating = user(DELEGATING, "delegating", SyncopeConstants.ROOT_REALM);
        doReturn(Optional.of(delegating)).when(userDAO).findById(DELEGATING);

        DelegationTO to = new DelegationTO();
        to.setKey("key");
        to.setDelegating(DELEGATING);

        Delegation delegation = mock(Delegation.class);
        when(delegation.getDelegated()).thenReturn(delegating);
        when(delegation.getDelegating()).thenReturn(delegating);
        doReturn(Optional.of(delegation)).when(delegationDAO).findById("key");
        when(binder.update(delegation, to)).thenReturn(delegation);
        when(delegationDAO.save(delegation)).thenReturn(delegation);
        when(binder.getDelegationTO(delegation)).thenReturn(to);

        assertSame(to, logic.update(to));
    }

    @Test
    void deleteMissing() {
        doReturn(Optional.empty()).when(delegationDAO).findById("missing");

        assertThrows(NotFoundException.class, () -> logic.delete("missing"));
    }

    @Test
    void delete() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_DELETE, Set.of(SyncopeConstants.ROOT_REALM)));

        User delegating = user(DELEGATING, "delegating", SyncopeConstants.ROOT_REALM);
        doReturn(Optional.of(delegating)).when(userDAO).findById(DELEGATING);

        Delegation delegation = mock(Delegation.class);
        DelegationTO to = new DelegationTO();
        to.setKey("key");

        when(delegation.getDelegating()).thenReturn(delegating);
        when(delegation.getDelegated()).thenAnswer(ic -> mock(User.class));
        doReturn(Optional.of(delegation)).when(delegationDAO).findById("key");
        when(binder.getDelegationTO(delegation)).thenReturn(to);

        assertSame(to, logic.delete("key"));
        verify(delegationDAO).deleteById("key");
    }

    @Test
    void delegatingUserOutsideAuthorizedRealmsIsRejected() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm")));

        User delegating = user("root-key", "root-user", "/");
        doReturn(Optional.of(delegating)).when(userDAO).findById("root-key");

        assertThrows(
                DelegatedAdministrationException.class,
                () -> logic.securityChecks("root-key", IdRepoEntitlement.DELEGATION_CREATE));
    }

    @Test
    void delegatingUserInsideAuthorizedRealmsIsAccepted() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm")));

        User delegating = user("sub-key", "sub-user", "/subrealm/child");
        doReturn(Optional.of(delegating)).when(userDAO).findById("sub-key");

        assertDoesNotThrow(() -> logic.securityChecks("sub-key", IdRepoEntitlement.DELEGATION_CREATE));
    }

    @Test
    void ownAccountDelegationIsAcceptedWithoutEntitlement() {
        LogicTestAuth.authenticate("subadmin", "Master");

        User delegating = user("subadmin-key", "subadmin", "/subrealm");
        doReturn(Optional.of(delegating)).when(userDAO).findById("subadmin-key");
        doReturn(Optional.of("subadmin-key")).when(userDAO).findKey("subadmin");

        assertDoesNotThrow(
                () -> logic.securityChecks("subadmin-key", IdRepoEntitlement.DELEGATION_CREATE));
    }

    @Test
    void ownAccountDelegationIsAcceptedWithEntitlementOnOwnRealm() {
        LogicTestAuth.authenticate("subadmin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm")));

        User delegating = user("subadmin-key", "subadmin", "/subrealm");
        doReturn(Optional.of(delegating)).when(userDAO).findById("subadmin-key");
        doReturn(Optional.of("subadmin-key")).when(userDAO).findKey("subadmin");

        assertDoesNotThrow(
                () -> logic.securityChecks("subadmin-key", IdRepoEntitlement.DELEGATION_CREATE));
    }

    @Test
    void delegatingUserIsRejectedWithoutEntitlement() {
        LogicTestAuth.authenticate("subadmin", "Master");

        User delegating = user("other-key", "other-user", "/subrealm");
        doReturn(Optional.of(delegating)).when(userDAO).findById("other-key");

        assertThrows(
                DelegatedAdministrationException.class,
                () -> logic.securityChecks("other-key", IdRepoEntitlement.DELEGATION_CREATE));
    }

    @Test
    void listFiltersByAuthorizedRealms() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_LIST, Set.of("/subrealm")));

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

        assertEquals(List.of(subrealmTO), logic.list());
    }

    @Test
    void listReturnsAllDelegationsForRootCaller() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.DELEGATION_LIST, Set.of(SyncopeConstants.ROOT_REALM)));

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

        assertEquals(List.of(rootTO, subrealmTO), logic.list());
    }

    @Test
    void listWithoutDelegationListReturnsOnlyOwnDelegations() {
        LogicTestAuth.authenticate("subadmin", "Master");

        User subrealmDelegating = user("sub-key", "sub-user", "/subrealm");

        Delegation subrealmDelegation = mock(Delegation.class);
        when(subrealmDelegation.getDelegating()).thenReturn(subrealmDelegating);
        DelegationTO subrealmTO = new DelegationTO();
        subrealmTO.setKey("subrealm-delegation");

        doReturn(Optional.of(subrealmDelegating)).when(userDAO).findByUsername("subadmin");
        doReturn(List.of(subrealmDelegation)).when(delegationDAO).findByDelegating(subrealmDelegating);
        when(binder.getDelegationTO(subrealmDelegation)).thenReturn(subrealmTO);

        assertEquals(List.of(subrealmTO), logic.list());
    }
}
