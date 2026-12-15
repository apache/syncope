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

import java.util.Set;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.to.DelegationTO;
import org.apache.syncope.common.lib.to.RoleTO;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.dao.RoleDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Delegation;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.Role;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.persistence.api.utils.RealmUtils;
import org.apache.syncope.core.provisioning.api.data.DelegationDataBinder;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DelegationDataBinderImpl implements DelegationDataBinder {

    protected static final Logger LOG = LoggerFactory.getLogger(DelegationDataBinder.class);

    protected final UserDAO userDAO;

    protected final RoleDAO roleDAO;

    protected final EntityFactory entityFactory;

    public DelegationDataBinderImpl(
            final UserDAO userDAO,
            final RoleDAO roleDAO,
            final EntityFactory entityFactory) {

        this.userDAO = userDAO;
        this.roleDAO = roleDAO;
        this.entityFactory = entityFactory;
    }

    @Override
    public Delegation create(final DelegationTO delegationTO) {
        Delegation delegation = entityFactory.newEntity(Delegation.class);

        User delegating = userDAO.findById(delegationTO.getDelegating()).
                orElseThrow(() -> new NotFoundException("Delegating User " + delegationTO.getDelegating()));
        delegation.setDelegating(delegating);

        User delegated = userDAO.findById(delegationTO.getDelegated()).
                orElseThrow(() -> new NotFoundException("Delegated User " + delegationTO.getDelegated()));
        delegation.setDelegated(delegated);

        return update(delegation, delegationTO);
    }

    protected boolean isRoleAllowed(final Role role, final Set<String> allowedRealms) {
        return allowedRealms != null
                && !role.getRealms().isEmpty()
                && role.getRealms().stream().
                        allMatch(realm -> RealmUtils.SubtreePredicate.of(allowedRealms).test(realm.getFullPath()));
    }

    protected boolean areDelegatingAuthoritiesAllowed(final User delegating, final Set<String> allowedRealms) {
        return allowedRealms != null
                && delegating.getRoles().stream().
                        flatMap(role -> role.getRealms().stream()).
                        allMatch(realm -> RealmUtils.SubtreePredicate.of(allowedRealms).test(realm.getFullPath()));
    }

    @Override
    public Delegation update(final Delegation delegation, final DelegationTO delegationTO) {
        delegation.setStart(delegationTO.getStart());
        delegation.setEnd(delegationTO.getEnd());

        String entitlement = delegation.getKey() == null
                ? IdRepoEntitlement.DELEGATION_CREATE
                : IdRepoEntitlement.DELEGATION_UPDATE;
        Set<String> allowedRealms = AuthContextUtils.getAuthorizations().get(entitlement);
        // when no entitlement is granted, only own-account delegations reach this binder, as
        // DelegationLogic#securityChecks already rejected any other case
        boolean checkRealms = allowedRealms != null && !allowedRealms.isEmpty();

        // 1. add or update all (valid) roles from TO
        delegationTO.getRoles().forEach(roleKey -> {
            if (roleKey == null) {
                LOG.error("Null {}", RoleTO.class.getSimpleName());
            } else {
                Role role = roleDAO.findById(roleKey).orElseThrow(() -> {
                    SyncopeClientException sce = SyncopeClientException.build(ClientExceptionType.InvalidRole);
                    sce.getElements().add("Role " + roleKey + " not found");
                    return sce;
                });

                if (delegation.getDelegating().getRoles().contains(role)) {
                    if (!checkRealms || isRoleAllowed(role, allowedRealms)) {
                        delegation.add(role);
                    } else {
                        throw new DelegatedAdministrationException(
                                role.getRealms().stream().map(Realm::getKey).toList().toString(),
                                Role.class.getSimpleName(),
                                role.getKey());
                    }
                } else {
                    SyncopeClientException sce = SyncopeClientException.build(ClientExceptionType.InvalidRole);
                    sce.getElements().add("Role " + roleKey + " not owned by delegating User");
                    throw sce;
                }
            }
        });

        // 2. remove all roles not contained in the TO
        delegation.getRoles().removeIf(role -> !delegationTO.getRoles().contains(role.getKey()));

        // 3. an empty-role delegation grants all the delegating user's authorities, so make sure
        // they do not exceed the realms where the authenticated user owns the requested entitlement
        if (checkRealms && delegation.getRoles().isEmpty()
                && !areDelegatingAuthoritiesAllowed(delegation.getDelegating(), allowedRealms)) {

            throw new DelegatedAdministrationException(
                    delegation.getDelegating().getRoles().stream().
                            flatMap(role -> role.getRealms().stream()).
                            map(Realm::getFullPath).
                            toList().
                            toString(),
                    AnyTypeKind.USER.name(),
                    delegation.getDelegating().getKey());
        }

        return delegation;
    }

    @Override
    public DelegationTO getDelegationTO(final Delegation delegation) {
        DelegationTO delegationTO = new DelegationTO();

        delegationTO.setKey(delegation.getKey());
        delegationTO.setDelegating(delegation.getDelegating().getKey());
        delegationTO.setDelegated(delegation.getDelegated().getKey());
        delegationTO.setStart(delegation.getStart());
        delegationTO.setEnd(delegation.getEnd());
        delegationTO.getRoles().addAll(delegation.getRoles().stream().map(Role::getKey).toList());

        return delegationTO;
    }
}
