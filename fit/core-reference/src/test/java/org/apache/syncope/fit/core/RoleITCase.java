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
package org.apache.syncope.fit.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.apache.syncope.client.lib.SyncopeClient;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.request.StringPatchItem;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.common.lib.to.ProvisioningResult;
import org.apache.syncope.common.lib.to.RoleTO;
import org.apache.syncope.common.lib.to.UserTO;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.lib.types.FluxnovaEntitlement;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.PatchOperation;
import org.apache.syncope.common.rest.api.service.RoleService;
import org.apache.syncope.common.rest.api.service.UserService;
import org.apache.syncope.fit.AbstractITCase;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class RoleITCase extends AbstractITCase {

    public static RoleTO getSampleRoleTO(final String name) {
        RoleTO role = new RoleTO();
        role.setKey(name + getUUIDString());
        role.getRealms().add("/even");
        role.getEntitlements().add(IdRepoEntitlement.AUDIT_SET);

        return role;
    }

    @Test
    public void list() {
        List<RoleTO> roleTOs = ROLE_SERVICE.list();
        assertNotNull(roleTOs);
        assertFalse(roleTOs.isEmpty());
        roleTOs.forEach(Assertions::assertNotNull);
    }

    @Test
    public void read() {
        RoleTO roleTO = ROLE_SERVICE.read("Search for realm evenTwo");
        assertNotNull(roleTO);
        assertTrue(roleTO.getEntitlements().contains(IdRepoEntitlement.USER_READ));
    }

    @Test
    public void create() {
        RoleTO role = new RoleTO();
        role.getRealms().add(SyncopeConstants.ROOT_REALM);
        role.getRealms().add("/even/two");
        role.getEntitlements().add(IdRepoEntitlement.AUDIT_SET);

        try {
            createRole(role);
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.InvalidRole, e.getType());
        }

        role.setKey("new" + getUUIDString());
        role = createRole(role);
        assertNotNull(role);
    }

    @Test
    public void createWithTilde() {
        RoleTO role = new RoleTO();
        role.getRealms().add(SyncopeConstants.ROOT_REALM);
        role.getEntitlements().add(IdRepoEntitlement.AUDIT_SET);
        role.setKey("new~" + getUUIDString());
        role = createRole(role);
        assertNotNull(role);
    }

    @Test
    public void createWithExistingKey() {
        RoleTO role = getSampleRoleTO("createWithExistingKey");
        role.getEntitlements().add(IdRepoEntitlement.USER_READ);
        role = createRole(role);

        try {
            RoleTO replacement = new RoleTO();
            replacement.setKey(role.getKey());
            replacement.getRealms().add(SyncopeConstants.ROOT_REALM);
            replacement.getEntitlements().add(IdRepoEntitlement.USER_UPDATE);

            try {
                ROLE_SERVICE.create(replacement);
                fail("This should not happen");
            } catch (SyncopeClientException e) {
                assertEquals(ClientExceptionType.EntityExists, e.getType());
            }

            RoleTO actual = ROLE_SERVICE.read(role.getKey());
            assertEquals(role.getEntitlements(), actual.getEntitlements());
            assertEquals(role.getRealms(), actual.getRealms());
        } finally {
            ROLE_SERVICE.delete(role.getKey());
        }
    }

    @Test
    public void createWithExistingKeyAsRoleCreateOnly() {
        RoleTO creator = new RoleTO();
        creator.setKey("roleCreator" + getUUIDString());
        creator.getRealms().add("/even");
        creator.getEntitlements().add(IdRepoEntitlement.ROLE_CREATE);
        creator = createRole(creator);

        UserCR userCR = UserITCase.getUniqueSample("roleCreator" + getUUIDString() + "@syncope.apache.org");
        userCR.setRealm("/even");
        userCR.getRoles().add(creator.getKey());
        UserTO user = createUser(userCR).getEntity();

        try {
            RoleTO replacement = new RoleTO();
            replacement.setKey(creator.getKey());
            replacement.getRealms().add(SyncopeConstants.ROOT_REALM);
            replacement.getEntitlements().add(IdRepoEntitlement.USER_READ);
            replacement.getEntitlements().add(IdRepoEntitlement.USER_UPDATE);

            SyncopeClient userClient = CLIENT_FACTORY.create(user.getUsername(), DEFAULT_PASSWORD);
            try {
                userClient.getService(RoleService.class).create(replacement);
                fail("This should not happen");
            } catch (SyncopeClientException e) {
                assertEquals(ClientExceptionType.EntityExists, e.getType());
            }

            RoleTO actual = ROLE_SERVICE.read(creator.getKey());
            assertEquals(creator.getEntitlements(), actual.getEntitlements());
            assertEquals(creator.getRealms(), actual.getRealms());
        } finally {
            USER_SERVICE.delete(user.getKey());
            ROLE_SERVICE.delete(creator.getKey());
        }
    }

    @Test
    public void roleAssignmentDelegatedAdministration() {
        RoleTO adminRole = new RoleTO();
        adminRole.setKey("roleAdmin_" + getUUIDString());
        adminRole.getEntitlements().add(IdRepoEntitlement.USER_CREATE);
        adminRole.getEntitlements().add(IdRepoEntitlement.USER_UPDATE);
        adminRole.getEntitlements().add(IdRepoEntitlement.USER_READ);
        adminRole.getEntitlements().add(IdRepoEntitlement.USER_SEARCH);
        adminRole.getRealms().add("/even");
        adminRole = createRole(adminRole);

        RoleTO evenRole = new RoleTO();
        evenRole.setKey("evenRole_" + getUUIDString());
        evenRole.getEntitlements().add(IdRepoEntitlement.USER_READ);
        evenRole.getRealms().add("/even");
        evenRole = createRole(evenRole);

        RoleTO subEvenRole = new RoleTO();
        subEvenRole.setKey("subEvenRole_" + getUUIDString());
        subEvenRole.getEntitlements().add(IdRepoEntitlement.USER_READ);
        subEvenRole.getRealms().add("/even/two");
        subEvenRole = createRole(subEvenRole);

        RoleTO oddRole = new RoleTO();
        oddRole.setKey("oddRole_" + getUUIDString());
        oddRole.getEntitlements().add(IdRepoEntitlement.USER_READ);
        oddRole.getRealms().add("/odd");
        oddRole = createRole(oddRole);

        RoleTO privilegedRole = new RoleTO();
        privilegedRole.setKey("privilegedRole_" + getUUIDString());
        privilegedRole.getEntitlements().add(IdRepoEntitlement.ROLE_CREATE);
        privilegedRole.getRealms().add("/even");
        privilegedRole = createRole(privilegedRole);

        UserCR adminCR = UserITCase.getUniqueSample("roleAdmin@syncope.apache.org");
        adminCR.setRealm("/even");
        adminCR.getRoles().add(adminRole.getKey());
        UserTO admin = createUser(adminCR).getEntity();

        UserTO target = null;
        try {
            UserService service = CLIENT_FACTORY.create(admin.getUsername(), DEFAULT_PASSWORD).
                    getService(UserService.class);

            // role within the delegated admin's authorities can be assigned on create
            UserCR targetCR = UserITCase.getUniqueSample("roleTarget@syncope.apache.org");
            targetCR.setRealm("/even");
            targetCR.getRoles().add(evenRole.getKey());
            Response response = service.create(targetCR);
            assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus());
            target = response.readEntity(new GenericType<ProvisioningResult<UserTO>>() {
            }).getEntity();
            assertTrue(target.getRoles().contains(evenRole.getKey()));
            final String targetKey = target.getKey();
            final String privilegedRoleKey = privilegedRole.getKey();
            final String oddRoleKey = oddRole.getKey();

            // role on a different realm cannot be assigned on create
            UserCR deniedCR = UserITCase.getUniqueSample("roleDenied@syncope.apache.org");
            deniedCR.setRealm("/even");
            deniedCR.getRoles().add(oddRoleKey);
            SyncopeClientException e = assertThrows(SyncopeClientException.class, () -> service.create(deniedCR));
            assertEquals(ClientExceptionType.DelegatedAdministration, e.getType());

            // role with an entitlement not owned by the delegated admin cannot be assigned on update
            e = assertThrows(SyncopeClientException.class, () -> service.update(new UserUR.Builder(targetKey).
                    role(new StringPatchItem.Builder().
                            operation(PatchOperation.ADD_REPLACE).
                            value(privilegedRoleKey).
                            build()).
                    build()));
            assertEquals(ClientExceptionType.DelegatedAdministration, e.getType());
            assertFalse(USER_SERVICE.read(targetKey).getRoles().contains(privilegedRoleKey));

            // role on a different realm cannot be assigned on update
            e = assertThrows(SyncopeClientException.class, () -> service.update(new UserUR.Builder(targetKey).
                    role(new StringPatchItem.Builder().
                            operation(PatchOperation.ADD_REPLACE).
                            value(oddRoleKey).
                            build()).
                    build()));
            assertEquals(ClientExceptionType.DelegatedAdministration, e.getType());
            assertFalse(USER_SERVICE.read(targetKey).getRoles().contains(oddRoleKey));

            // role within the delegated admin's authorities can be assigned on update
            service.update(new UserUR.Builder(targetKey).
                    role(new StringPatchItem.Builder().
                            operation(PatchOperation.ADD_REPLACE).
                            value(subEvenRole.getKey()).
                            build()).
                    build());
            assertTrue(USER_SERVICE.read(targetKey).getRoles().contains(subEvenRole.getKey()));

            // role within the delegated admin's authorities can be removed
            service.update(new UserUR.Builder(targetKey).
                    role(new StringPatchItem.Builder().
                            operation(PatchOperation.DELETE).
                            value(evenRole.getKey()).
                            build()).
                    build());
            assertFalse(USER_SERVICE.read(targetKey).getRoles().contains(evenRole.getKey()));
        } finally {
            if (target != null) {
                USER_SERVICE.delete(target.getKey());
            }
            USER_SERVICE.delete(admin.getKey());
            ROLE_SERVICE.delete(adminRole.getKey());
            ROLE_SERVICE.delete(evenRole.getKey());
            ROLE_SERVICE.delete(subEvenRole.getKey());
            ROLE_SERVICE.delete(oddRole.getKey());
            ROLE_SERVICE.delete(privilegedRole.getKey());
        }
    }

    @Test
    public void update() {
        RoleTO role = getSampleRoleTO("update");
        role = createRole(role);
        assertNotNull(role);

        assertFalse(role.getEntitlements().contains(FluxnovaEntitlement.WORKFLOW_TASK_LIST));
        assertFalse(role.getRealms().contains("/even/two"));

        role.getEntitlements().add(FluxnovaEntitlement.WORKFLOW_TASK_LIST);
        role.getRealms().add("/even/two");

        ROLE_SERVICE.update(role);

        role = ROLE_SERVICE.read(role.getKey());
        assertTrue(role.getEntitlements().contains(FluxnovaEntitlement.WORKFLOW_TASK_LIST));
        assertTrue(role.getRealms().contains("/even/two"));
    }

    @Test
    public void delete() {
        RoleTO role = getSampleRoleTO("delete");
        Response response = ROLE_SERVICE.create(role);

        RoleTO actual = getObject(response.getLocation(), RoleService.class, RoleTO.class);
        assertNotNull(actual);

        ROLE_SERVICE.delete(actual.getKey());

        try {
            ROLE_SERVICE.read(actual.getKey());
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.NotFound, e.getType());
        }
    }
}
