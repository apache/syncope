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
package org.apache.syncope.core.provisioning.api.data;

import org.apache.syncope.common.lib.to.AuthProfileTO;
import org.apache.syncope.core.persistence.api.entity.am.AuthProfile;

public interface AuthProfileDataBinder {

    /**
     * Builds a TO out of the given entity, with sensitive values redacted.
     *
     * @param authProfile entity to build the TO from
     * @return redacted TO for the given entity
     */
    AuthProfileTO getAuthProfileTO(AuthProfile authProfile);

    /**
     * Creates a new entity from the given TO.
     *
     * @param authProfileTO TO to create the entity from
     * @return created entity
     */
    AuthProfile create(AuthProfileTO authProfileTO);

    /**
     * Updates the given entity from the given TO: redacted sensitive values in the TO are treated as placeholders,
     * so existing values are preserved for entries matching by identity, while new entries never inherit sensitive
     * values; explicitly provided values are set instead.
     *
     * @param authProfile entity to update
     * @param authProfileTO TO to update the entity from
     * @return updated entity
     */
    AuthProfile update(AuthProfile authProfile, AuthProfileTO authProfileTO);
}
