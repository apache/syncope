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

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Set;
import org.apache.syncope.common.lib.request.AnyCR;
import org.apache.syncope.common.lib.request.AnyUR;
import org.apache.syncope.common.lib.request.MembershipUR;
import org.apache.syncope.common.lib.request.StringPatchItem;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.common.lib.to.MembershipTO;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.RoleDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Any;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.spring.security.SecurityProperties;
import org.springframework.context.ApplicationEventPublisher;

public abstract class AbstractWorkflowAdapter {

    protected final UserDAO userDAO;

    protected final GroupDAO groupDAO;

    protected final RoleDAO roleDAO;

    protected final SecurityProperties securityProperties;

    protected final EntityFactory entityFactory;

    protected final ApplicationEventPublisher publisher;

    protected AbstractWorkflowAdapter(
            final UserDAO userDAO,
            final GroupDAO groupDAO,
            final RoleDAO roleDAO,
            final SecurityProperties securityProperties,
            final EntityFactory entityFactory,
            final ApplicationEventPublisher publisher) {

        this.userDAO = userDAO;
        this.groupDAO = groupDAO;
        this.roleDAO = roleDAO;
        this.securityProperties = securityProperties;
        this.entityFactory = entityFactory;
        this.publisher = publisher;
    }

    /**
     * Checks memberships, managers and roles requested by a create operation against the full set of realms the caller
     * is authorized for: they can belong to realms other than the one of the entity being created.
     *
     * @param entitlement entitlement to read the caller's authorized realms from
     * @param memberships memberships requested for the entity being created
     * @param anyCR create request providing the requested managers
     */
    protected void securityChecksForCreate(
            final String entitlement,
            final Collection<MembershipTO> memberships,
            final AnyCR anyCR) {

        Collection<String> roles = anyCR instanceof UserCR userCR ? userCR.getRoles() : Set.of();
        WorkflowSecurityChecks.create(
                userDAO,
                groupDAO,
                roleDAO,
                securityProperties.getAdminUser(),
                entitlement,
                memberships,
                roles,
                anyCR.getuManager(),
                anyCR.getgManager());
    }

    /**
     * Checks memberships, managers and roles requested by an update operation against the full set of realms the caller
     * is authorized for: they can belong to realms other than the one of the entity being updated.
     *
     * @param entitlement entitlement to read the caller's authorized realms from
     * @param memberships memberships requested for the entity being updated
     * @param anyUR update request providing the requested managers
     */
    protected void securityChecksForUpdate(
            final String entitlement,
            final Collection<MembershipUR> memberships,
            final AnyUR anyUR) {

        Collection<StringPatchItem> roles = anyUR instanceof UserUR userUR ? userUR.getRoles() : Set.of();
        WorkflowSecurityChecks.update(
                userDAO,
                groupDAO,
                roleDAO,
                securityProperties.getAdminUser(),
                entitlement,
                memberships,
                roles,
                anyUR.getuManager() == null ? null : anyUR.getuManager().getValue(),
                anyUR.getgManager() == null ? null : anyUR.getgManager().getValue());
    }

    /**
     * Checks managers requested by a create operation against the full set of realms the caller is authorized for:
     * they can belong to realms other than the one of the entity being created.
     *
     * @param entitlement entitlement to read the caller's authorized realms from
     * @param anyCR create request providing the requested managers
     */
    protected void securityChecksForManagers(final String entitlement, final AnyCR anyCR) {
        WorkflowSecurityChecks.managers(
                userDAO, groupDAO, entitlement, anyCR.getuManager(), anyCR.getgManager());
    }

    /**
     * Checks managers requested by an update operation against the full set of realms the caller is authorized for:
     * they can belong to realms other than the one of the entity being updated.
     *
     * @param entitlement entitlement to read the caller's authorized realms from
     * @param anyUR update request providing the requested managers
     */
    protected void securityChecksForManagers(final String entitlement, final AnyUR anyUR) {
        WorkflowSecurityChecks.managers(
                userDAO,
                groupDAO,
                entitlement,
                anyUR.getuManager() == null ? null : anyUR.getuManager().getValue(),
                anyUR.getgManager() == null ? null : anyUR.getgManager().getValue());
    }

    protected void metadata(final Any any, final String who, final String context) {
        OffsetDateTime now = OffsetDateTime.now();

        if (any.getCreationDate() == null) {
            any.setCreationDate(now);
            any.setCreator(who);
            any.setCreationContext(context);
        }

        any.setLastModifier(who);
        any.setLastChangeDate(now);
        any.setLastChangeContext(context);
    }
}
