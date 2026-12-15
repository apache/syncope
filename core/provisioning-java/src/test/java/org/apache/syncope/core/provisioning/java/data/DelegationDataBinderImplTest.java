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
package org.apache.syncope.core.provisioning.java.data;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.common.lib.to.DelegationTO;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.RoleDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Delegation;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.Role;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class DelegationDataBinderImplTest {

    private UserDAO userDAO;

    private RoleDAO roleDAO;

    private DelegationDataBinderImpl binder;

    @BeforeEach
    void setUp() {
        userDAO = mock(UserDAO.class);
        roleDAO = mock(RoleDAO.class);
        binder = new DelegationDataBinderImpl(userDAO, roleDAO, mock(EntityFactory.class));
    }

    private static Realm realm(final String fullPath) {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(fullPath);
        when(realm.getKey()).thenReturn(fullPath);
        return realm;
    }

    private static Role role(final String key, final Realm... realms) {
        Role role = mock(Role.class);
        when(role.getKey()).thenReturn(key);
        doReturn(List.of(realms)).when(role).getRealms();
        return role;
    }

    private static Delegation delegation(final User delegating) {
        Delegation delegation = mock(Delegation.class);
        Set<Role> roles = new HashSet<>();
        when(delegation.getKey()).thenReturn(null);
        when(delegation.getDelegating()).thenReturn(delegating);
        doReturn(roles).when(delegation).getRoles();
        doAnswer(invocation -> roles.add(invocation.getArgument(0))).when(delegation).add(any(Role.class));
        return delegation;
    }

    private static User delegating(final String username, final Role... roles) {
        User user = mock(User.class);
        when(user.getUsername()).thenReturn(username);
        doReturn(List.of(roles)).when(user).getRoles();
        return user;
    }

    private static DelegationTO delegationTO(final String... roleKeys) {
        DelegationTO delegationTO = new DelegationTO();
        delegationTO.setDelegating("delegating");
        delegationTO.setDelegated("delegated");
        delegationTO.getRoles().addAll(List.of(roleKeys));
        return delegationTO;
    }

    private static MockedStatic<AuthContextUtils> auth(
            final String username, final String entitlement, final Set<String> realms) {

        MockedStatic<AuthContextUtils> auth = mockStatic(AuthContextUtils.class);
        auth.when(AuthContextUtils::getUsername).thenReturn(username);
        auth.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of(entitlement, realms));
        return auth;
    }

    @Test
    void rootRoleIsRejectedForSubrealmCaller() {
        Realm root = realm("/");
        Role rootRole = role("root-role", root);
        User delegating = delegating("root-user", rootRole);
        Delegation delegation = delegation(delegating);
        doReturn(Optional.of(rootRole)).when(roleDAO).findById("root-role");

        try (MockedStatic<AuthContextUtils> ignored = auth(
                "subadmin", IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm"))) {

            assertThrows(
                    DelegatedAdministrationException.class,
                    () -> binder.update(delegation, delegationTO("root-role")));
        }
    }

    @Test
    void rootRoleIsRejectedForMultiRealmRole() {
        Realm root = realm("/");
        Realm subrealm = realm("/subrealm");
        Role multiRealmRole = role("multi-realm-role", subrealm, root);
        User delegating = delegating("root-user", multiRealmRole);
        Delegation delegation = delegation(delegating);
        doReturn(Optional.of(multiRealmRole)).when(roleDAO).findById("multi-realm-role");

        try (MockedStatic<AuthContextUtils> ignored = auth(
                "subadmin", IdRepoEntitlement.DELEGATION_CREATE, Set.of(subrealm.getFullPath()))) {

            assertThrows(
                    DelegatedAdministrationException.class,
                    () -> binder.update(delegation, delegationTO("multi-realm-role")));
        }
    }

    @Test
    void subrealmRoleIsAcceptedForSubrealmCaller() {
        Realm subrealm = realm("/subrealm");
        Role subrealmRole = role("subrealm-role", subrealm);
        User delegating = delegating("sub-user", subrealmRole);
        Delegation delegation = delegation(delegating);
        doReturn(Optional.of(subrealmRole)).when(roleDAO).findById("subrealm-role");

        try (MockedStatic<AuthContextUtils> ignored = auth(
                "subadmin", IdRepoEntitlement.DELEGATION_CREATE, Set.of(subrealm.getFullPath()))) {

            assertDoesNotThrow(() -> binder.update(delegation, delegationTO("subrealm-role")));
        }
    }

    @Test
    void emptyRoleDelegationIsRejectedWhenDelegatingUserHasRootRole() {
        Realm root = realm("/");
        Role rootRole = role("root-role", root);
        User delegating = delegating("root-user", rootRole);
        Delegation delegation = delegation(delegating);

        try (MockedStatic<AuthContextUtils> ignored = auth(
                "subadmin", IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm"))) {

            assertThrows(
                    DelegatedAdministrationException.class,
                    () -> binder.update(delegation, delegationTO()));
        }
    }

    @Test
    void emptyRoleDelegationIsAcceptedForRootCaller() {
        Realm root = realm("/");
        Role rootRole = role("root-role", root);
        User delegating = delegating("root-user", rootRole);
        Delegation delegation = delegation(delegating);

        try (MockedStatic<AuthContextUtils> ignored = auth(
                "rootadmin", IdRepoEntitlement.DELEGATION_CREATE, Set.of(root.getFullPath()))) {

            assertDoesNotThrow(() -> binder.update(delegation, delegationTO()));
        }
    }

    @Test
    void ownAccountDelegationWithRootRoleIsRejectedForSubrealmCaller() {
        Realm root = realm("/");
        Role rootRole = role("root-role", root);
        User delegating = delegating("subadmin", rootRole);
        Delegation delegation = delegation(delegating);
        doReturn(Optional.of(rootRole)).when(roleDAO).findById("root-role");

        try (MockedStatic<AuthContextUtils> ignored = auth(
                "subadmin", IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm"))) {

            assertThrows(
                    DelegatedAdministrationException.class,
                    () -> binder.update(delegation, delegationTO("root-role")));
        }
    }

    @Test
    void ownAccountDelegationWithSubrealmRoleIsAcceptedForSubrealmCaller() {
        Realm subrealm = realm("/subrealm");
        Role subrealmRole = role("subrealm-role", subrealm);
        User delegating = delegating("subadmin", subrealmRole);
        Delegation delegation = delegation(delegating);
        doReturn(Optional.of(subrealmRole)).when(roleDAO).findById("subrealm-role");

        try (MockedStatic<AuthContextUtils> ignored = auth(
                "subadmin", IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm"))) {

            assertDoesNotThrow(() -> binder.update(delegation, delegationTO("subrealm-role")));
        }
    }

    @Test
    void ownAccountEmptyRoleDelegationIsRejectedWhenDelegatingUserHasRootRole() {
        Realm root = realm("/");
        Role rootRole = role("root-role", root);
        User delegating = delegating("subadmin", rootRole);
        Delegation delegation = delegation(delegating);

        try (MockedStatic<AuthContextUtils> ignored = auth(
                "subadmin", IdRepoEntitlement.DELEGATION_CREATE, Set.of("/subrealm"))) {

            assertThrows(
                    DelegatedAdministrationException.class,
                    () -> binder.update(delegation, delegationTO()));
        }
    }

    @Test
    void noEntitlementSkipsRoleRealmChecks() {
        Realm root = realm("/");
        Role rootRole = role("root-role", root);
        User delegating = delegating("subadmin", rootRole);
        Delegation delegation = delegation(delegating);
        doReturn(Optional.of(rootRole)).when(roleDAO).findById("root-role");

        try (MockedStatic<AuthContextUtils> ignored = mockStatic(AuthContextUtils.class)) {
            ignored.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of());

            assertDoesNotThrow(() -> binder.update(delegation, delegationTO("root-role")));
        }
    }

    @Test
    void noEntitlementSkipsEmptyRoleRealmChecks() {
        Realm root = realm("/");
        Role rootRole = role("root-role", root);
        User delegating = delegating("subadmin", rootRole);
        Delegation delegation = delegation(delegating);

        try (MockedStatic<AuthContextUtils> ignored = mockStatic(AuthContextUtils.class)) {
            ignored.when(AuthContextUtils::getAuthorizations).thenReturn(Map.of());

            assertDoesNotThrow(() -> binder.update(delegation, delegationTO()));
        }
    }
}
