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
package org.apache.syncope.core.workflow.java;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.common.lib.request.MembershipUR;
import org.apache.syncope.common.lib.request.StringPatchItem;
import org.apache.syncope.common.lib.to.MembershipTO;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.PatchOperation;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.RoleDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.Role;
import org.apache.syncope.core.persistence.api.entity.group.Group;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class WorkflowSecurityChecksTest {

    private static final String ADMIN = "admin";

    private GroupDAO groupDAO;

    private UserDAO userDAO;

    private RoleDAO roleDAO;

    @BeforeEach
    void setUp() {
        groupDAO = mock(GroupDAO.class);
        userDAO = mock(UserDAO.class);
        roleDAO = mock(RoleDAO.class);

        List<SyncopeGrantedAuthority> authorities = List.of(
                new SyncopeGrantedAuthority(IdRepoEntitlement.USER_CREATE, "/even"),
                new SyncopeGrantedAuthority(IdRepoEntitlement.USER_UPDATE, "/even"),
                new SyncopeGrantedAuthority(IdRepoEntitlement.GROUP_UPDATE, "/even"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("delegated", "password", authorities));
    }

    @AfterEach
    void clearAuthContext() {
        SecurityContextHolder.clearContext();
    }

    private Role role(final String key, final Set<String> entitlements, final String... realms) {
        Role role = mock(Role.class);
        when(role.getKey()).thenReturn(key);
        when(role.getEntitlements()).thenReturn(entitlements);
        doReturn(List.of(realms).stream().map(path -> {
            Realm realm = mock(Realm.class);
            when(realm.getFullPath()).thenReturn(path);
            return realm;
        }).toList()).when(role).getRealms();
        return role;
    }

    @Test
    void addedGroupsAreChecked() {
        List<MembershipUR> memberships = List.of(
                new MembershipUR.Builder("evenGroup").build(),
                new MembershipUR.Builder("deletedGroup").operation(PatchOperation.DELETE).build());

        WorkflowSecurityChecks.update(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_UPDATE,
                memberships,
                Set.of(),
                null,
                null);

        verify(groupDAO).securityChecksForMemberships(Set.of("/even"), Set.of("evenGroup"));
    }

    @Test
    void checkForCreateReadsRealmsFromEntitlement() {
        List<MembershipTO> memberships = List.of(new MembershipTO.Builder("evenGroup").build());

        WorkflowSecurityChecks.create(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_CREATE,
                memberships,
                Set.of(),
                null,
                null);

        verify(groupDAO).securityChecksForMemberships(Set.of("/even"), Set.of("evenGroup"));
    }

    @Test
    void createByNameIsChecked() {
        Group group = mock(Group.class);
        when(group.getKey()).thenReturn("oddGroup");
        doReturn(Optional.of(group)).when(groupDAO).findByName("oddGroup");

        WorkflowSecurityChecks.create(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_CREATE,
                List.of(new MembershipTO.Builder(null).groupName("oddGroup").build()),
                Set.of(),
                null,
                null);

        verify(groupDAO).securityChecksForMemberships(Set.of("/even"), Set.of("oddGroup"));
    }

    @Test
    void unauthorizedCreateByNamePreventsOperation() {
        Group group = mock(Group.class);
        when(group.getKey()).thenReturn("oddGroup");
        doReturn(Optional.of(group)).when(groupDAO).findByName("oddGroup");
        doThrow(new DelegatedAdministrationException("/odd", "GROUP", "oddGroup")).
                when(groupDAO).securityChecksForMemberships(any(), any());

        assertThrows(
                DelegatedAdministrationException.class,
                () -> WorkflowSecurityChecks.create(
                        userDAO,
                        groupDAO,
                        roleDAO,
                        ADMIN,
                        IdRepoEntitlement.USER_CREATE,
                        List.of(new MembershipTO.Builder(null).groupName("oddGroup").build()),
                        Set.of(),
                        null,
                        null));
    }

    @Test
    void checkForManagersReadsRealmsFromEntitlement() {
        WorkflowSecurityChecks.managers(
                userDAO, groupDAO, IdRepoEntitlement.GROUP_UPDATE, null, "evenGroup");

        verify(groupDAO).securityChecksForMemberships(Set.of("/even"), Set.of("evenGroup"));
    }

    @Test
    void unauthorizedAddedGroupPreventsOperation() {
        doThrow(new DelegatedAdministrationException("/odd", "GROUP", "oddGroup")).
                when(groupDAO).securityChecksForMemberships(any(), any());

        assertThrows(
                DelegatedAdministrationException.class,
                () -> WorkflowSecurityChecks.update(
                        userDAO,
                        groupDAO,
                        roleDAO,
                        ADMIN,
                        IdRepoEntitlement.USER_UPDATE,
                        List.of(new MembershipUR.Builder("oddGroup").build()),
                        Set.of(),
                        null,
                        null));
    }

    @Test
    void groupManagerIsChecked() {
        WorkflowSecurityChecks.create(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_UPDATE,
                List.of(),
                Set.of(),
                null,
                "oddGroup");

        verify(groupDAO).securityChecksForMemberships(Set.of("/even"), Set.of("oddGroup"));
    }

    @Test
    void foreignUserManagerIsChecked() {
        User manager = mock(User.class);
        when(manager.getUsername()).thenReturn("manager");
        when(manager.getKey()).thenReturn("managerKey");
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn("/odd");
        when(manager.getRealm()).thenReturn(realm);
        doReturn(Optional.of(manager)).when(userDAO).findById("managerKey");

        doThrow(new DelegatedAdministrationException("/odd", AnyTypeKind.USER.name(), "managerKey")).
                when(userDAO).securityChecks(any(), anyString(), anyString(), any());

        assertThrows(
                DelegatedAdministrationException.class,
                () -> WorkflowSecurityChecks.create(
                        userDAO,
                        groupDAO,
                        roleDAO,
                        ADMIN,
                        IdRepoEntitlement.USER_UPDATE,
                        List.of(),
                        Set.of(),
                        "managerKey",
                        null));
    }

    @Test
    void selfUserManagerIsAllowed() {
        User manager = mock(User.class);
        when(manager.getUsername()).thenReturn("delegated");
        doReturn(Optional.of(manager)).when(userDAO).findById("selfKey");

        WorkflowSecurityChecks.create(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_UPDATE,
                List.of(),
                Set.of(),
                "selfKey",
                null);

        verify(userDAO, never()).securityChecks(any(), anyString(), anyString(), any());
    }

    @Test
    void allowedRoleOnCreateIsAccepted() {
        Role role = role("evenRole", Set.of(IdRepoEntitlement.USER_CREATE), "/even/two");
        doReturn(Optional.of(role)).when(roleDAO).findById("evenRole");

        WorkflowSecurityChecks.create(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_CREATE,
                List.of(),
                List.of("evenRole"),
                null,
                null);
    }

    @Test
    void roleWithForeignRealmOnCreatePreventsOperation() {
        Role role = role("oddRole", Set.of(IdRepoEntitlement.USER_CREATE), "/odd");
        doReturn(Optional.of(role)).when(roleDAO).findById("oddRole");

        assertThrows(
                DelegatedAdministrationException.class,
                () -> WorkflowSecurityChecks.create(
                        userDAO,
                        groupDAO,
                        roleDAO,
                        ADMIN,
                        IdRepoEntitlement.USER_CREATE,
                        List.of(),
                        List.of("oddRole"),
                        null,
                        null));
    }

    @Test
    void roleWithForeignEntitlementOnCreatePreventsOperation() {
        Role role = role("roleAdmin", Set.of(IdRepoEntitlement.ROLE_CREATE), "/even");
        doReturn(Optional.of(role)).when(roleDAO).findById("roleAdmin");

        assertThrows(
                DelegatedAdministrationException.class,
                () -> WorkflowSecurityChecks.create(
                        userDAO,
                        groupDAO,
                        roleDAO,
                        ADMIN,
                        IdRepoEntitlement.USER_CREATE,
                        List.of(),
                        List.of("roleAdmin"),
                        null,
                        null));
    }

    @Test
    void unknownRoleOnCreateIsIgnored() {
        doReturn(Optional.empty()).when(roleDAO).findById("unknown");

        WorkflowSecurityChecks.create(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_CREATE,
                List.of(),
                List.of("unknown"),
                null,
                null);
    }

    @Test
    void allowedRoleOnUpdateIsAccepted() {
        Role role = role("evenRole", Set.of(IdRepoEntitlement.USER_UPDATE), "/even");
        doReturn(Optional.of(role)).when(roleDAO).findById("evenRole");

        WorkflowSecurityChecks.update(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_UPDATE,
                List.of(),
                List.of(new StringPatchItem.Builder().
                        operation(PatchOperation.ADD_REPLACE).
                        value("evenRole").
                        build()),
                null,
                null);
    }

    @Test
    void unauthorizedRoleOnUpdatePreventsOperation() {
        Role role = role("oddRole", Set.of(IdRepoEntitlement.USER_UPDATE), "/odd");
        doReturn(Optional.of(role)).when(roleDAO).findById("oddRole");

        assertThrows(
                DelegatedAdministrationException.class,
                () -> WorkflowSecurityChecks.update(
                        userDAO,
                        groupDAO,
                        roleDAO,
                        ADMIN,
                        IdRepoEntitlement.USER_UPDATE,
                        List.of(),
                        List.of(new StringPatchItem.Builder().
                                operation(PatchOperation.ADD_REPLACE).
                                value("oddRole").
                                build()),
                        null,
                        null));
    }

    @Test
    void unauthorizedRoleOnDeletePreventsOperation() {
        Role role = role("roleAdmin", Set.of(IdRepoEntitlement.ROLE_CREATE), "/even");
        doReturn(Optional.of(role)).when(roleDAO).findById("roleAdmin");

        assertThrows(
                DelegatedAdministrationException.class,
                () -> WorkflowSecurityChecks.update(
                        userDAO,
                        groupDAO,
                        roleDAO,
                        ADMIN,
                        IdRepoEntitlement.USER_UPDATE,
                        List.of(),
                        List.of(new StringPatchItem.Builder().
                                operation(PatchOperation.DELETE).
                                value("roleAdmin").
                                build()),
                        null,
                        null));
    }

    @Test
    void adminCanAssignAnyRole() {
        Role role = role("roleAdmin", Set.of(IdRepoEntitlement.ROLE_CREATE), "/odd");
        doReturn(Optional.of(role)).when(roleDAO).findById("roleAdmin");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(ADMIN, "password", List.of()));

        WorkflowSecurityChecks.create(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_CREATE,
                List.of(),
                List.of("roleAdmin"),
                null,
                null);

        verify(roleDAO).findById("roleAdmin");
    }

    @Test
    void deletedGroupsAreIgnored() {
        List<MembershipUR> memberships = List.of(
                new MembershipUR.Builder("group").operation(PatchOperation.DELETE).build());

        WorkflowSecurityChecks.update(
                userDAO,
                groupDAO,
                roleDAO,
                ADMIN,
                IdRepoEntitlement.USER_UPDATE,
                memberships,
                Set.of(),
                null,
                null);

        verify(groupDAO).securityChecksForMemberships(Set.of("/even"), Set.of());
    }
}
