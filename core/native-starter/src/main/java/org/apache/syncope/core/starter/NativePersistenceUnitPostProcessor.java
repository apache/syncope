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
package org.apache.syncope.core.starter;

import java.util.List;
import org.springframework.orm.jpa.persistenceunit.MutablePersistenceUnitInfo;
import org.springframework.orm.jpa.persistenceunit.PersistenceUnitPostProcessor;

/**
 * Native-image-specific persistence unit post processor.
 *
 * <p>
 * Classpath scanning ({@code packagesToScan}) cannot resolve {@code *.class} resources in a native
 * image, so Hibernate would not see any managed entity class. The JPA entity classes are therefore
 * registered explicitly here.
 * </p>
 */
public class NativePersistenceUnitPostProcessor implements PersistenceUnitPostProcessor {

    private static final List<String> MANAGED_CLASSES = List.of(
            // am
            "org.apache.syncope.core.persistence.jpa.entity.am.JPAAttrRepo",
            "org.apache.syncope.core.persistence.jpa.entity.am.JPAAuthModule",
            "org.apache.syncope.core.persistence.jpa.entity.am.JPAAuthProfile",
            "org.apache.syncope.core.persistence.jpa.entity.am.JPACASSPClientApp",
            "org.apache.syncope.core.persistence.jpa.entity.am.JPAOIDCOpEntity",
            "org.apache.syncope.core.persistence.jpa.entity.am.JPAOIDCRPClientApp",
            "org.apache.syncope.core.persistence.jpa.entity.am.JPAPasswordManagement",
            "org.apache.syncope.core.persistence.jpa.entity.am.JPASAML2IdPEntity",
            "org.apache.syncope.core.persistence.jpa.entity.am.JPASAML2SPClientApp",
            "org.apache.syncope.core.persistence.jpa.entity.am.JPAWAConfigEntry",
            // anyobject
            "org.apache.syncope.core.persistence.jpa.entity.anyobject.JPAAMembership",
            "org.apache.syncope.core.persistence.jpa.entity.anyobject.JPAAnyObject",
            "org.apache.syncope.core.persistence.jpa.entity.anyobject.JPAARelationship",
            // group
            "org.apache.syncope.core.persistence.jpa.entity.group.JPAGRelationship",
            "org.apache.syncope.core.persistence.jpa.entity.group.JPAGroup",
            "org.apache.syncope.core.persistence.jpa.entity.group.JPAGroupTypeExtension",
            // root
            "org.apache.syncope.core.persistence.jpa.entity.JPAAccessToken",
            "org.apache.syncope.core.persistence.jpa.entity.JPAAnyAbout",
            "org.apache.syncope.core.persistence.jpa.entity.JPAAnyTemplateRealm",
            "org.apache.syncope.core.persistence.jpa.entity.JPAAnyType",
            "org.apache.syncope.core.persistence.jpa.entity.JPAAnyTypeClass",
            "org.apache.syncope.core.persistence.jpa.entity.JPAAuditConf",
            "org.apache.syncope.core.persistence.jpa.entity.JPAAuditEvent",
            "org.apache.syncope.core.persistence.jpa.entity.JPABatch",
            "org.apache.syncope.core.persistence.jpa.entity.JPAConnInstance",
            "org.apache.syncope.core.persistence.jpa.entity.JPADelegation",
            "org.apache.syncope.core.persistence.jpa.entity.JPADerSchema",
            "org.apache.syncope.core.persistence.jpa.entity.JPAExternalResource",
            "org.apache.syncope.core.persistence.jpa.entity.JPAFIQLQuery",
            "org.apache.syncope.core.persistence.jpa.entity.JPAImplementation",
            "org.apache.syncope.core.persistence.jpa.entity.JPAJobStatus",
            "org.apache.syncope.core.persistence.jpa.entity.JPAMailTemplate",
            "org.apache.syncope.core.persistence.jpa.entity.JPANotification",
            "org.apache.syncope.core.persistence.jpa.entity.JPAPlainSchema",
            "org.apache.syncope.core.persistence.jpa.entity.JPARealm",
            "org.apache.syncope.core.persistence.jpa.entity.JPARelationshipType",
            "org.apache.syncope.core.persistence.jpa.entity.JPARelationshipTypeExtension",
            "org.apache.syncope.core.persistence.jpa.entity.JPARemediation",
            "org.apache.syncope.core.persistence.jpa.entity.JPAReport",
            "org.apache.syncope.core.persistence.jpa.entity.JPAReportExec",
            "org.apache.syncope.core.persistence.jpa.entity.JPARole",
            // keymaster
            "org.apache.syncope.core.persistence.jpa.entity.keymaster.JPAConfParam",
            "org.apache.syncope.core.persistence.jpa.entity.keymaster.JPADomain",
            "org.apache.syncope.core.persistence.jpa.entity.keymaster.JPANetworkService",
            // policy
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAAccessPolicy",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAAccountPolicy",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAAttrReleasePolicy",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAAuthPolicy",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAInboundCorrelationRuleEntity",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAInboundPolicy",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAPasswordPolicy",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAPropagationPolicy",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAPushCorrelationRuleEntity",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPAPushPolicy",
            "org.apache.syncope.core.persistence.jpa.entity.policy.JPATicketExpirationPolicy",
            // task
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAAnyTemplateLiveSyncTask",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAAnyTemplatePullTask",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAFormPropertyDef",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPALiveSyncTask",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPALiveSyncTaskExec",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAMacroTask",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAMacroTaskCommand",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAMacroTaskExec",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPANotificationTask",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPANotificationTaskExec",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAPropagationTask",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAPropagationTaskExec",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAPullTask",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAPullTaskExec",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAPushTask",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPAPushTaskExec",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPASchedTask",
            "org.apache.syncope.core.persistence.jpa.entity.task.JPASchedTaskExec",
            // user
            "org.apache.syncope.core.persistence.jpa.entity.user.JPALinkedAccount",
            "org.apache.syncope.core.persistence.jpa.entity.user.JPASecurityQuestion",
            "org.apache.syncope.core.persistence.jpa.entity.user.JPAUMembership",
            "org.apache.syncope.core.persistence.jpa.entity.user.JPAURelationship",
            "org.apache.syncope.core.persistence.jpa.entity.user.JPAUser"
    );

    @Override
    public void postProcessPersistenceUnitInfo(final MutablePersistenceUnitInfo persistenceUnitInfo) {
        MANAGED_CLASSES.forEach(persistenceUnitInfo::addManagedClassName);
    }
}
