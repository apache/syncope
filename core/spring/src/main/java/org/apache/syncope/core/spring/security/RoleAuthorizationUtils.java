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

import java.util.Set;
import java.util.stream.Collectors;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.Role;
import org.apache.syncope.core.persistence.api.utils.RealmUtils;

public final class RoleAuthorizationUtils {

    /**
     * Checks whether the caller is allowed to manage the given Role, either because it is the configured admin or
     * because all the Role's entitlements and realms are within the caller's own authorizations.
     *
     * @param role Role to check
     * @param adminUser configured admin username
     * @return whether the caller is allowed to manage the given Role
     */
    public static boolean isRoleAllowed(final Role role, final String adminUser) {
        if (role.getEntitlements().contains(IdRepoEntitlement.KEYMASTER)) {
            return false;
        }

        if (adminUser.equals(AuthContextUtils.getUsername())) {
            return true;
        }

        Set<String> roleRealms = role.getRealms().stream().map(Realm::getFullPath).collect(Collectors.toSet());

        return role.getEntitlements().stream().allMatch(entitlement -> {
            Set<String> allowedRealms = AuthContextUtils.getAuthorizations().getOrDefault(entitlement, Set.of());
            return !allowedRealms.isEmpty()
                    && roleRealms.stream().allMatch(realm -> RealmUtils.SubtreePredicate.of(allowedRealms).test(realm));
        });
    }

    private RoleAuthorizationUtils() {
        // private constructor for static utility class
    }
}
