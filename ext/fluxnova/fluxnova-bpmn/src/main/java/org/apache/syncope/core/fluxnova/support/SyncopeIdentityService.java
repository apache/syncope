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
import org.finos.fluxnova.bpm.engine.impl.IdentityServiceImpl;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * {@link IdentityServiceImpl} whose user and group queries are backed by Syncope's own users and groups, as Fluxnova's
 * identity engine is not used at all.
 */
public class SyncopeIdentityService extends IdentityServiceImpl {

    private final ConfigurableApplicationContext ctx;

    public SyncopeIdentityService(final ConfigurableApplicationContext ctx) {
        this.ctx = ctx;
    }

    @Override
    public UserQuery createUserQuery() {
        return ctx.getBeanFactory().createBean(SyncopeUserQueryImpl.class);
    }

    @Override
    public GroupQuery createGroupQuery() {
        return ctx.getBeanFactory().createBean(SyncopeGroupQueryImpl.class);
    }
}
