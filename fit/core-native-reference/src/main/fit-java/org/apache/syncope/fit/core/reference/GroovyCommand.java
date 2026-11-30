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

import java.util.Map;
import org.apache.syncope.common.keymaster.client.api.ConfParamOps;
import org.apache.syncope.common.keymaster.client.api.StandardConfParams;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.command.CommandArgs;
import org.apache.syncope.core.persistence.api.ApplicationContextProvider;
import org.apache.syncope.core.provisioning.api.macro.Command;

public class GroovyCommand implements Command<CommandArgs> {

    @Override
    public Result run(final CommandArgs args) {
        boolean pwdResetAllowed = ApplicationContextProvider.getApplicationContext().getBean(ConfParamOps.class).get(
                SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_RESET_ALLOWED, false, boolean.class);
        return new Result(String.valueOf(pwdResetAllowed), Map.of());
    }
}
