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
package org.apache.syncope.core.fluxnova.support;

import java.util.ArrayList;
import java.util.List;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.finos.fluxnova.bpm.engine.identity.Group;
import org.finos.fluxnova.bpm.engine.impl.GroupQueryImpl;
import org.finos.fluxnova.bpm.engine.impl.Page;
import org.finos.fluxnova.bpm.engine.impl.interceptor.CommandContext;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.GroupEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fluxnova's {@link GroupQueryImpl} backed by Syncope's groups.
 */
public class SyncopeGroupQueryImpl extends GroupQueryImpl {

    private static final long serialVersionUID = -2595069675443343682L;

    @Autowired
    private UserDAO userDAO;

    @Autowired
    private GroupDAO groupDAO;

    private List<Group> result;

    private static Group fromSyncopeGroup(final String name) {
        GroupEntity group = new GroupEntity();
        group.setId(name);
        return group;
    }

    private List<Group> execute() {
        if (result == null) {
            if (getId() != null) {
                result = groupDAO.findByName(getId()).
                        map(group -> List.of(fromSyncopeGroup(group.getName()))).
                        orElseGet(List::of);
            } else if (getUserId() != null) {
                result = userDAO.findByUsername(getUserId()).
                        map(user -> userDAO.findAllGroupNames(user).stream().
                        map(SyncopeGroupQueryImpl::fromSyncopeGroup).
                        toList()).
                        orElseGet(List::of);
            } else {
                result = new ArrayList<>();
            }
        }

        return result;
    }

    @Override
    public long executeCount(final CommandContext commandContext) {
        return execute().size();
    }

    @Override
    public List<Group> executeList(final CommandContext commandContext, final Page page) {
        return execute();
    }

    @Transactional(readOnly = true)
    @Override
    public long count() {
        checkQueryOk();

        return execute().size();
    }

    @Transactional(readOnly = true)
    @Override
    public List<Group> list() {
        checkQueryOk();

        return execute();
    }

    @Transactional(readOnly = true)
    @Override
    public Group singleResult() {
        checkQueryOk();

        List<Group> groups = execute();
        return groups.isEmpty()
                ? null
                : groups.getFirst();
    }
}
