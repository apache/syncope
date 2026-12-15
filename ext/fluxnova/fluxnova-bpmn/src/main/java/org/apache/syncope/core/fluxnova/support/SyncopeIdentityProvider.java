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

import org.finos.fluxnova.bpm.engine.identity.GroupQuery;
import org.finos.fluxnova.bpm.engine.identity.UserQuery;
import org.finos.fluxnova.bpm.engine.impl.identity.db.DbIdentityServiceProvider;
import org.finos.fluxnova.bpm.engine.impl.interceptor.CommandContext;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Fluxnova's identity provider backed by Syncope's own users and groups: unlike {@link SyncopeIdentityService}, this
 * is the provider used by Fluxnova internals when resolving candidate users, candidate groups and potential starters
 * (for example {@code TaskQuery#taskCandidateUser}), as Fluxnova's identity engine is not used at all.
 */
public class SyncopeIdentityProvider extends DbIdentityServiceProvider {

    private final ConfigurableApplicationContext ctx;

    public SyncopeIdentityProvider(final ConfigurableApplicationContext ctx) {
        this.ctx = ctx;
    }

    @Override
    public UserQuery createUserQuery() {
        return ctx.getBeanFactory().createBean(SyncopeUserQueryImpl.class);
    }

    @Override
    public SyncopeUserQueryImpl createUserQuery(final CommandContext commandContext) {
        return ctx.getBeanFactory().createBean(SyncopeUserQueryImpl.class);
    }

    @Override
    public GroupQuery createGroupQuery() {
        return ctx.getBeanFactory().createBean(SyncopeGroupQueryImpl.class);
    }

    @Override
    public SyncopeGroupQueryImpl createGroupQuery(final CommandContext commandContext) {
        return ctx.getBeanFactory().createBean(SyncopeGroupQueryImpl.class);
    }
}
