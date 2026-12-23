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
package org.apache.syncope.core.persistence.jpa.upgrade;

public class PostgreSQLUpgradeStatements extends AbstractUpgradeStatements {

    @Override
    public String getStatements() {
        String postgreSQLUpgradeStatements =
                """
                ALTER TABLE SyncopeUser ALTER COLUMN password TYPE TEXT;
                ALTER TABLE SyncopeUser ALTER COLUMN securityAnswer TYPE TEXT;
                ALTER TABLE LinkedAccount ALTER COLUMN password TYPE TEXT;
                ALTER TABLE ConnInstance ALTER COLUMN poolConf TYPE TEXT;
                ALTER TABLE JobStatus ALTER COLUMN jobStatus TYPE TEXT;

                ALTER TABLE AccountPolicy
                    ALTER COLUMN propagateSuspension TYPE BOOLEAN USING propagateSuspension::text::boolean;
                ALTER TABLE AttrReleasePolicy
                    ALTER COLUMN status TYPE BOOLEAN USING status::text::boolean;
                ALTER TABLE AuditConf
                    ALTER COLUMN active TYPE BOOLEAN USING active::text::boolean;
                ALTER TABLE ExternalResource
                    ALTER COLUMN enforceMandatoryCondition TYPE BOOLEAN
                        USING enforceMandatoryCondition::text::boolean;
                ALTER TABLE FormPropertyDef
                    ALTER COLUMN dropdownFreeForm TYPE BOOLEAN USING dropdownFreeForm::text::boolean,
                    ALTER COLUMN dropdownSingleSelection TYPE BOOLEAN USING dropdownSingleSelection::text::boolean,
                    ALTER COLUMN readable TYPE BOOLEAN USING readable::text::boolean,
                    ALTER COLUMN required TYPE BOOLEAN USING required::text::boolean,
                    ALTER COLUMN writable TYPE BOOLEAN USING writable::text::boolean;
                ALTER TABLE LinkedAccount
                    ALTER COLUMN suspended TYPE BOOLEAN USING suspended::text::boolean;
                ALTER TABLE LiveSyncTask
                    ALTER COLUMN active TYPE BOOLEAN USING active::text::boolean,
                    ALTER COLUMN performCreate TYPE BOOLEAN USING performCreate::text::boolean,
                    ALTER COLUMN performDelete TYPE BOOLEAN USING performDelete::text::boolean,
                    ALTER COLUMN performUpdate TYPE BOOLEAN USING performUpdate::text::boolean,
                    ALTER COLUMN syncStatus TYPE BOOLEAN USING syncStatus::text::boolean,
                    ALTER COLUMN remediation TYPE BOOLEAN USING remediation::text::boolean;
                ALTER TABLE MacroTask
                    ALTER COLUMN active TYPE BOOLEAN USING active::text::boolean,
                    ALTER COLUMN continueOnError TYPE BOOLEAN USING continueOnError::text::boolean,
                    ALTER COLUMN saveExecs TYPE BOOLEAN USING saveExecs::text::boolean;
                ALTER TABLE Notification
                    ALTER COLUMN active TYPE BOOLEAN USING active::text::boolean,
                    ALTER COLUMN selfAsRecipient TYPE BOOLEAN USING selfAsRecipient::text::boolean;
                ALTER TABLE NotificationTask
                    ALTER COLUMN executed TYPE BOOLEAN USING executed::text::boolean;
                ALTER TABLE PasswordPolicy
                    ALTER COLUMN allowNullPassword TYPE BOOLEAN USING allowNullPassword::text::boolean;
                ALTER TABLE PlainSchema
                    ALTER COLUMN multivalue TYPE BOOLEAN USING multivalue::text::boolean,
                    ALTER COLUMN readonly TYPE BOOLEAN USING readonly::text::boolean,
                    ALTER COLUMN uniqueConstraint TYPE BOOLEAN USING uniqueConstraint::text::boolean;
                ALTER TABLE PropagationPolicy
                    ALTER COLUMN fetchAroundProvisioning TYPE BOOLEAN USING fetchAroundProvisioning::text::boolean,
                    ALTER COLUMN updateDelta TYPE BOOLEAN USING updateDelta::text::boolean;
                ALTER TABLE PullTask
                    ALTER COLUMN active TYPE BOOLEAN USING active::text::boolean,
                    ALTER COLUMN performCreate TYPE BOOLEAN USING performCreate::text::boolean,
                    ALTER COLUMN performDelete TYPE BOOLEAN USING performDelete::text::boolean,
                    ALTER COLUMN performUpdate TYPE BOOLEAN USING performUpdate::text::boolean,
                    ALTER COLUMN syncStatus TYPE BOOLEAN USING syncStatus::text::boolean,
                    ALTER COLUMN remediation TYPE BOOLEAN USING remediation::text::boolean;
                ALTER TABLE PushTask
                    ALTER COLUMN active TYPE BOOLEAN USING active::text::boolean,
                    ALTER COLUMN performCreate TYPE BOOLEAN USING performCreate::text::boolean,
                    ALTER COLUMN performDelete TYPE BOOLEAN USING performDelete::text::boolean,
                    ALTER COLUMN performUpdate TYPE BOOLEAN USING performUpdate::text::boolean,
                    ALTER COLUMN syncStatus TYPE BOOLEAN USING syncStatus::text::boolean;
                ALTER TABLE Report
                    ALTER COLUMN active TYPE BOOLEAN USING active::text::boolean;
                ALTER TABLE SchedTask
                    ALTER COLUMN active TYPE BOOLEAN USING active::text::boolean;
                ALTER TABLE SyncopeUser
                    ALTER COLUMN mustChangePassword TYPE BOOLEAN USING mustChangePassword::text::boolean,
                    ALTER COLUMN suspended TYPE BOOLEAN USING suspended::text::boolean;
                ALTER TABLE SAML2SPClientApp
                    ALTER COLUMN skewAllowance TYPE VARCHAR(255) USING skewAllowance::varchar;
                """;

        return commonStatements() + postgreSQLUpgradeStatements;
    }
}
