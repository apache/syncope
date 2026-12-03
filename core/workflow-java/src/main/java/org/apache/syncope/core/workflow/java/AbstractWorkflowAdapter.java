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
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Any;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.springframework.context.ApplicationEventPublisher;

public abstract class AbstractWorkflowAdapter {

    protected final UserDAO userDAO;

    protected final GroupDAO groupDAO;

    protected final EntityFactory entityFactory;

    protected final ApplicationEventPublisher publisher;

    protected AbstractWorkflowAdapter(
            final UserDAO userDAO,
            final GroupDAO groupDAO,
            final EntityFactory entityFactory,
            final ApplicationEventPublisher publisher) {

        this.userDAO = userDAO;
        this.groupDAO = groupDAO;
        this.entityFactory = entityFactory;
        this.publisher = publisher;
    }

    protected void securityChecksForGroups(final Set<String> authRealms, final Collection<String> groups) {
        groupDAO.securityChecksForMemberships(authRealms, groups);
    }

    protected void securityChecksForManagers(
            final Set<String> authRealms, final String uManagerKey, final String gManagerKey) {

        WorkflowSecurityChecks.checkManager(userDAO, groupDAO, authRealms, uManagerKey, gManagerKey);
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
