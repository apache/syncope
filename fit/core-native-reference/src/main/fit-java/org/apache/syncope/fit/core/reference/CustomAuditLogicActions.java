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
package org.apache.syncope.fit.core.reference;

import java.time.OffsetDateTime;
import org.apache.syncope.common.lib.request.AnyUR;
import org.apache.syncope.common.lib.types.OpEvent;
import org.apache.syncope.core.logic.api.LogicActions;
import org.apache.syncope.core.persistence.api.ApplicationContextProvider;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.spring.security.AuthContextUtils;

/**
 * Compiled equivalent of the Groovy implementation used by {@code AuditITCase}.
 */
public class CustomAuditLogicActions implements LogicActions {

    @Override
    public <R extends AnyUR> R beforeUpdate(final R input) {
        ApplicationContextProvider.getApplicationContext().getBean(AuditManager.class).audit(
                AuthContextUtils.getDomain(),
                AuthContextUtils.getWho(),
                OpEvent.CategoryType.CUSTOM,
                null,
                null,
                "MY_EVENT",
                OpEvent.Outcome.SUCCESS,
                "before",
                OffsetDateTime.now().toString());
        return input;
    }
}
