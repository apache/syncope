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

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.to.DelegationTO;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.DelegationDAO;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Delegation;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.persistence.api.utils.RealmUtils;
import org.apache.syncope.core.provisioning.api.data.DelegationDataBinder;
import org.apache.syncope.core.spring.security.AccessTokenManager;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

public class DelegationLogic extends AbstractTransactionalLogic<DelegationTO> {

    protected final DelegationDataBinder binder;

    protected final DelegationDAO delegationDAO;

    protected final UserDAO userDAO;

    protected final AccessTokenManager accessTokenManager;

    public DelegationLogic(
            final DelegationDataBinder binder,
            final DelegationDAO delegationDAO,
            final UserDAO userDAO,
            final AccessTokenManager accessTokenManager) {

        this.binder = binder;
        this.delegationDAO = delegationDAO;
        this.userDAO = userDAO;
        this.accessTokenManager = accessTokenManager;
    }

    protected void securityChecks(final String delegating, final String entitlement) {
        Set<String> realms = AuthContextUtils.getAuthorizations().getOrDefault(entitlement, Set.of());

        User delegatingUser = delegating == null
                ? null
                : userDAO.findById(delegating).orElse(null);

        if (delegatingUser == null) {
            throw new DelegatedAdministrationException(realms.toString(), AnyTypeKind.USER.name(), delegating);
        }

        // a user can always manage their own delegations; when acting on behalf of another
        // user, the delegating user must be in one of the realms where the entitlement is owned
        boolean ownAccount = delegating.equals(userDAO.findKey(AuthContextUtils.getUsername()).orElse(null));

        if (!ownAccount
                && (realms.isEmpty()
                || !RealmUtils.SubtreePredicate.of(realms).test(delegatingUser.getRealm().getFullPath()))) {

            throw new DelegatedAdministrationException(realms.toString(), AnyTypeKind.USER.name(), delegating);
        }
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public DelegationTO read(final String key) {
        Delegation delegation = delegationDAO.findById(key).
                orElseThrow(() -> new NotFoundException("Delegation " + key));

        securityChecks(delegation.getDelegating().getKey(), IdRepoEntitlement.DELEGATION_READ);

        return binder.getDelegationTO(delegation);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<DelegationTO> list() {
        Set<String> realms = AuthContextUtils.getAuthorizations().getOrDefault(
                IdRepoEntitlement.DELEGATION_LIST, Set.of());
        if (!realms.isEmpty()) {
            RealmUtils.SubtreePredicate canList = RealmUtils.SubtreePredicate.of(realms);
            return delegationDAO.findAll().stream().
                    filter(delegation -> canList.test(delegation.getDelegating().getRealm().getFullPath())).
                    map(binder::getDelegationTO).
                    toList();
        }

        User delegating = userDAO.findByUsername(AuthContextUtils.getUsername()).
                orElseThrow(() -> new NotFoundException("User " + AuthContextUtils.getUsername()));

        return delegationDAO.findByDelegating(delegating).stream().map(binder::getDelegationTO).toList();
    }

    @PreAuthorize("isAuthenticated()")
    public DelegationTO create(final DelegationTO delegationTO) {
        if (delegationTO.getDelegating() != null
                && !SyncopeConstants.UUID_PATTERN.matcher(delegationTO.getDelegating()).matches()) {

            delegationTO.setDelegating(userDAO.findKey(delegationTO.getDelegating()).orElse(null));
        }
        if (delegationTO.getDelegated() != null
                && !SyncopeConstants.UUID_PATTERN.matcher(delegationTO.getDelegated()).matches()) {

            delegationTO.setDelegated(userDAO.findKey(delegationTO.getDelegated()).orElse(null));
        }

        securityChecks(delegationTO.getDelegating(), IdRepoEntitlement.DELEGATION_CREATE);

        Delegation delegation = delegationDAO.save(binder.create(delegationTO));
        accessTokenManager.invalidate(delegation.getDelegated().getUsername());
        return binder.getDelegationTO(delegation);
    }

    @PreAuthorize("isAuthenticated()")
    public DelegationTO update(final DelegationTO delegationTO) {
        Delegation delegation = delegationDAO.findById(delegationTO.getKey()).
                orElseThrow(() -> new NotFoundException("Delegation " + delegationTO.getKey()));

        securityChecks(delegation.getDelegating().getKey(), IdRepoEntitlement.DELEGATION_UPDATE);

        Delegation updated = delegationDAO.save(binder.update(delegation, delegationTO));
        accessTokenManager.invalidate(delegation.getDelegated().getUsername());
        return binder.getDelegationTO(updated);
    }

    @PreAuthorize("isAuthenticated()")
    public DelegationTO delete(final String key) {
        Delegation delegation = delegationDAO.findById(key).
                orElseThrow(() -> new NotFoundException("Delegation " + key));

        securityChecks(delegation.getDelegating().getKey(), IdRepoEntitlement.DELEGATION_DELETE);

        DelegationTO deleted = binder.getDelegationTO(delegation);
        accessTokenManager.invalidate(delegation.getDelegated().getUsername());
        delegationDAO.deleteById(key);
        return deleted;
    }

    @Override
    protected DelegationTO resolveReference(final Method method, final Object... args)
            throws UnresolvedReferenceException {

        String key = null;

        if (ArrayUtils.isNotEmpty(args)) {
            for (int i = 0; key == null && i < args.length; i++) {
                if (args[i] instanceof String string) {
                    key = string;
                } else if (args[i] instanceof DelegationTO delegationTO) {
                    key = delegationTO.getKey();
                }
            }
        }

        if (key != null) {
            try {
                return binder.getDelegationTO(delegationDAO.findById(key).orElseThrow());
            } catch (Throwable ignore) {
                LOG.debug("Unresolved reference", ignore);
                throw new UnresolvedReferenceException(ignore);
            }
        }

        throw new UnresolvedReferenceException();
    }
}
