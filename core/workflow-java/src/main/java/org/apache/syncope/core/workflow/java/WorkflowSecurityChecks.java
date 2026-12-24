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

import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.syncope.common.lib.request.MembershipUR;
import org.apache.syncope.common.lib.request.StringPatchItem;
import org.apache.syncope.common.lib.to.MembershipTO;
import org.apache.syncope.common.lib.types.PatchOperation;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.RoleDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.Role;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.apache.syncope.core.spring.security.RoleAuthorizationUtils;

/**
 * Authorization checks shared by workflow adapters, so that both REST and direct provisioning flows are covered.
 */
public final class WorkflowSecurityChecks {

    private static void roles(
            final RoleDAO roleDAO,
            final String adminUser,
            final Collection<String> roleKeys) {

        if (roleKeys.isEmpty()) {
            return;
        }

        roleKeys.forEach(roleKey -> roleDAO.findById(roleKey).ifPresent(role -> {
            if (!RoleAuthorizationUtils.isRoleAllowed(role, adminUser)) {
                throw new DelegatedAdministrationException(
                        role.getRealms().stream().map(Realm::getFullPath).toList().toString(),
                        Role.class.getSimpleName(),
                        role.getKey());
            }
        }));
    }

    private static void manager(
            final UserDAO userDAO,
            final GroupDAO groupDAO,
            final Set<String> authRealms,
            final String uManagerKey,
            final String gManagerKey) {

        if (uManagerKey != null) {
            userDAO.findById(uManagerKey).
                    filter(manager -> !manager.getUsername().equals(AuthContextUtils.getUsername())).
                    ifPresent(manager -> userDAO.securityChecks(
                            authRealms,
                            manager.getKey(),
                            manager.getRealm().getFullPath(),
                            userDAO.findAllGroupKeys(manager)));
        }

        if (gManagerKey != null) {
            groupDAO.securityChecksForMemberships(authRealms, Set.of(gManagerKey));
        }
    }

    private static void doCheck(
            final UserDAO userDAO,
            final GroupDAO groupDAO,
            final RoleDAO roleDAO,
            final String adminUser,
            final Set<String> authRealms,
            final Collection<String> groupKeys,
            final String uManagerKey,
            final String gManagerKey,
            final Collection<String> roleKeys) {

        groupDAO.securityChecksForMemberships(authRealms, groupKeys);
        manager(userDAO, groupDAO, authRealms, uManagerKey, gManagerKey);
        roles(roleDAO, adminUser, roleKeys);
    }

    /**
     * Checks memberships, managers and roles requested by a create operation, reading the caller's authorized realms
     * from the given entitlement.
     *
     * @param userDAO user DAO
     * @param groupDAO group DAO
     * @param roleDAO role DAO
     * @param adminUser configured admin username
     * @param entitlement entitlement to read the caller's authorized realms from
     * @param memberships memberships requested for the entity being created
     * @param roles roles requested for the entity being created
     * @param uManagerKey key of the user to be assigned as manager, if any
     * @param gManagerKey key of the group to be assigned as manager, if any
     */
    public static void create(
            final UserDAO userDAO,
            final GroupDAO groupDAO,
            final RoleDAO roleDAO,
            final String adminUser,
            final String entitlement,
            final Collection<MembershipTO> memberships,
            final Collection<String> roles,
            final String uManagerKey,
            final String gManagerKey) {

        Set<String> groups = memberships.stream().
                filter(Objects::nonNull).
                map(membership -> {
                    if (membership.getGroupKey() != null) {
                        return membership.getGroupKey();
                    }
                    return membership.getGroupName() == null
                            ? null
                            : groupDAO.findByName(membership.getGroupName()).
                                    map(group -> group.getKey()).orElse(null);
                }).
                filter(Objects::nonNull).
                collect(Collectors.toSet());

        doCheck(
                userDAO,
                groupDAO,
                roleDAO,
                adminUser,
                AuthContextUtils.getAuthorizations().getOrDefault(entitlement, Set.of()),
                groups,
                uManagerKey,
                gManagerKey,
                roles.stream().filter(Objects::nonNull).collect(Collectors.toSet()));
    }

    /**
     * Checks memberships, managers and roles requested by an update operation, reading the caller's authorized realms
     * from the given entitlement.
     *
     * @param userDAO user DAO
     * @param groupDAO group DAO
     * @param roleDAO role DAO
     * @param adminUser configured admin username
     * @param entitlement entitlement to read the caller's authorized realms from
     * @param memberships memberships requested for the entity being updated
     * @param roles roles requested for the entity being updated
     * @param uManagerKey key of the user to be assigned as manager, if any
     * @param gManagerKey key of the group to be assigned as manager, if any
     */
    public static void update(
            final UserDAO userDAO,
            final GroupDAO groupDAO,
            final RoleDAO roleDAO,
            final String adminUser,
            final String entitlement,
            final Collection<MembershipUR> memberships,
            final Collection<StringPatchItem> roles,
            final String uManagerKey,
            final String gManagerKey) {

        Set<String> groups = memberships.stream().
                filter(Objects::nonNull).
                filter(m -> m.getOperation() == PatchOperation.ADD_REPLACE).
                map(MembershipUR::getGroup).
                filter(Objects::nonNull).
                collect(Collectors.toSet());

        doCheck(
                userDAO,
                groupDAO,
                roleDAO,
                adminUser,
                AuthContextUtils.getAuthorizations().getOrDefault(entitlement, Set.of()),
                groups,
                uManagerKey,
                gManagerKey,
                roles.stream().
                        filter(Objects::nonNull).map(StringPatchItem::getValue).
                        filter(Objects::nonNull).collect(Collectors.toSet()));
    }

    /**
     * Checks managers, reading the caller's authorized realms from the given entitlement.
     *
     * @param userDAO user DAO
     * @param groupDAO group DAO
     * @param entitlement entitlement to read the caller's authorized realms from
     * @param uManagerKey key of the user to be assigned as manager, if any
     * @param gManagerKey key of the group to be assigned as manager, if any
     */
    public static void managers(
            final UserDAO userDAO,
            final GroupDAO groupDAO,
            final String entitlement,
            final String uManagerKey,
            final String gManagerKey) {

        manager(
                userDAO,
                groupDAO,
                AuthContextUtils.getAuthorizations().getOrDefault(entitlement, Set.of()),
                uManagerKey,
                gManagerKey);
    }

    private WorkflowSecurityChecks() {
        // private constructor for static utility class
    }
}
