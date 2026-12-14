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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.finos.fluxnova.bpm.engine.identity.User;
import org.finos.fluxnova.bpm.engine.impl.Page;
import org.finos.fluxnova.bpm.engine.impl.UserQueryImpl;
import org.finos.fluxnova.bpm.engine.impl.interceptor.CommandContext;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.UserEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fluxnova's {@link UserQueryImpl} backed by Syncope's users.
 */
public class SyncopeUserQueryImpl extends UserQueryImpl {

    private static final long serialVersionUID = 4403344392227706318L;

    @Autowired
    private UserDAO userDAO;

    @Autowired
    private GroupDAO groupDAO;

    private List<User> result;

    private static User fromSyncopeUser(final org.apache.syncope.core.persistence.api.entity.user.User syncopeUser) {
        UserEntity user = new UserEntity();
        user.setId(syncopeUser.getUsername());
        return user;
    }

    private List<User> execute() {
        if (result == null) {
            if (getId() != null) {
                result = userDAO.findByUsername(getId()).
                        filter(user -> getGroupId() == null || userDAO.findAllGroupNames(user).contains(getGroupId())).
                        map(user -> List.of(fromSyncopeUser(user))).
                        orElseGet(List::of);
            } else if (getGroupId() != null) {
                result = groupDAO.findByName(getGroupId()).
                        map(group -> {
                            List<User> users = new ArrayList<>();
                            Set<String> usernames = new HashSet<>();
                            groupDAO.findUMemberships(group, Pageable.unpaged()).stream().
                                    map(pair -> fromSyncopeUser(pair.getLeftEnd())).
                                    filter(user -> usernames.add(user.getId())).
                                    forEach(users::add);
                            return users;
                        }).
                        orElseGet(ArrayList::new);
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
    public List<User> executeList(final CommandContext commandContext, final Page page) {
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
    public List<User> list() {
        checkQueryOk();

        return execute();
    }

    @Transactional(readOnly = true)
    @Override
    public User singleResult() {
        checkQueryOk();

        List<User> users = execute();
        return users.isEmpty()
                ? null
                : users.getFirst();
    }
}
