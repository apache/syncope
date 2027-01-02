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
package org.apache.syncope.core.spring.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class RoleAuthorizationUtilsTest {

    private Role role(final Set<String> entitlements, final String... realms) {
        Role role = mock(Role.class);
        when(role.getKey()).thenReturn("role");
        when(role.getEntitlements()).thenReturn(entitlements);
        doReturn(List.of(realms).stream().map(path -> {
            Realm realm = mock(Realm.class);
            when(realm.getFullPath()).thenReturn(path);
            return realm;
        }).toList()).when(role).getRealms();
        return role;
    }

    private void authenticate(final String username, final SyncopeGrantedAuthority... authorities) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "password", List.of(authorities)));
    }

    @AfterEach
    void clearAuthContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void adminIsAlwaysAllowed() {
        Role role = role(Set.of(IdRepoEntitlement.ROLE_CREATE), "/odd");
        authenticate("admin");

        assertTrue(RoleAuthorizationUtils.isRoleAllowed(role, "admin"));
    }

    @Test
    void roleWithKeymasterEntitlementIsNotAllowed() {
        Role role = role(Set.of(IdRepoEntitlement.KEYMASTER), "/odd");
        authenticate("admin");

        assertFalse(RoleAuthorizationUtils.isRoleAllowed(role, "admin"));
    }

    @Test
    void roleWithinCallerAuthorizationsIsAllowed() {
        Role role = role(Set.of(IdRepoEntitlement.USER_READ), "/even/two");
        authenticate("delegated", new SyncopeGrantedAuthority(IdRepoEntitlement.USER_READ, "/even"));

        assertTrue(RoleAuthorizationUtils.isRoleAllowed(role, "admin"));
    }

    @Test
    void roleWithForeignRealmIsNotAllowed() {
        Role role = role(Set.of(IdRepoEntitlement.USER_READ), "/odd");
        authenticate("delegated", new SyncopeGrantedAuthority(IdRepoEntitlement.USER_READ, "/even"));

        assertFalse(RoleAuthorizationUtils.isRoleAllowed(role, "admin"));
    }

    @Test
    void roleWithForeignEntitlementIsNotAllowed() {
        Role role = role(Set.of(IdRepoEntitlement.USER_DELETE), "/even");
        authenticate("delegated", new SyncopeGrantedAuthority(IdRepoEntitlement.USER_READ, "/even"));

        assertFalse(RoleAuthorizationUtils.isRoleAllowed(role, "admin"));
    }

    @Test
    void roleRequiringEntitlementWithoutRealmsIsNotAllowed() {
        Role role = role(Set.of(IdRepoEntitlement.ROLE_LIST), "/even");
        authenticate("delegated", new SyncopeGrantedAuthority(IdRepoEntitlement.ROLE_LIST));

        assertFalse(RoleAuthorizationUtils.isRoleAllowed(role, "admin"));
    }
}
