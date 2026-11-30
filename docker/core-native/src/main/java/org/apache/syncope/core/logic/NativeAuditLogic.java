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
package org.apache.syncope.core.logic;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.OpEvent;
import org.apache.syncope.core.persistence.api.dao.AuditConfDAO;
import org.apache.syncope.core.persistence.api.dao.AuditEventDAO;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.ImplementationLookup;
import org.apache.syncope.core.provisioning.api.data.AuditDataBinder;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Native FIT replacement for {@link AuditLogic}: a native image cannot enumerate the logic classes from
 * the classpath, so the classes shipped with the shared logic module are supplied explicitly here.
 */
public class NativeAuditLogic extends AuditLogic {

    private static final String LOGIC_PACKAGE = "org.apache.syncope.core.logic.";

    /**
     * The classes shipped in {@code org.apache.syncope.core.logic} by the core idrepo, idm and am modules.
     * They cannot be discovered by classpath scanning in a native image.
     */
    public static final List<String> LOGIC_CLASS_NAMES = Stream.of(
            "AbstractAnyLogic",
            "AbstractAnyLogic$BeforeResult",
            "AbstractAuthProfileLogic",
            "AbstractExecutableLogic",
            "AbstractJobLogic",
            "AbstractJobLogic$1",
            "AbstractJobLogic$JobReference",
            "AbstractLogic",
            "AbstractLogic$ProvisioningInfo",
            "AbstractTransactionalLogic",
            "AbstractUserLogic",
            "AbstractUserLogic$1",
            "AccessTokenLogic",
            "AMLogicContext",
            "AnyCRUDLogicOp",
            "AnyObjectLogic",
            "AnyObjectLogicOp",
            "AnyTypeClassLogic",
            "AnyTypeLogic",
            "AttrRepoLogic",
            "AuditLogic",
            "AuthModuleLogic",
            "AuthProfileLogic",
            "ClientAppLogic",
            "ClientAppLogic$1",
            "CommandLogic",
            "ConfParamLogic",
            "ConnectorLogic",
            "DelegationLogic",
            "DomainLogic",
            "FIQLQueryLogic",
            "GroupLogic",
            "GroupLogicOp",
            "IdMLogicContext",
            "IdRepoLogicContext",
            "ImplementationLogic",
            "LogicInvocationHandler",
            "MailTemplateLogic",
            "MfaLogic",
            "NetworkServiceLogic",
            "NotificationLogic",
            "OIDCOpEntityLogic",
            "PasswordManagementLogic",
            "PolicyLogic",
            "RealmLogic",
            "ReconciliationLogic",
            "ReconciliationLogic$1",
            "ReconciliationLogic$2",
            "RelationshipTypeLogic",
            "RemediationLogic",
            "ReportLogic",
            "ResourceLogic",
            "ResourceLogic$1",
            "RoleLogic",
            "SAML2IdPEntityLogic",
            "SchemaLogic",
            "SchemaLogic$1",
            "SecurityQuestionLogic",
            "SyncopeLogic",
            "TaskLogic",
            "TaskLogic$1",
            "UnresolvedReferenceException",
            "UserLogic",
            "UserLogicOp",
            "UserSelfLogic",
            "UserSelfLogic$Self").
            map(name -> LOGIC_PACKAGE + name).
            toList();

    public NativeAuditLogic(
            final AuditConfDAO auditConfDAO,
            final AuditEventDAO auditEventDAO,
            final ExternalResourceDAO resourceDAO,
            final EntityFactory entityFactory,
            final ImplementationLookup implementationLookup,
            final AuditDataBinder binder,
            final AuditManager auditManager) {

        super(auditConfDAO, auditEventDAO, resourceDAO, entityFactory, implementationLookup, binder, auditManager);
    }

    @PreAuthorize("hasRole('" + IdRepoEntitlement.AUDIT_LIST + "') "
            + "or hasRole('" + IdRepoEntitlement.NOTIFICATION_LIST + "')")
    @Override
    public List<OpEvent> events() {
        List<OpEvent> events = super.events();

        synchronized (EVENTS) {
            if (EVENTS.stream().noneMatch(event -> event.getType() == OpEvent.CategoryType.LOGIC
                    && "UserLogic".equals(event.getCategory()))) {

                Set<OpEvent> logicEvents = new HashSet<>();
                LOGIC_CLASS_NAMES.forEach(className -> {
                    try {
                        Class<?> clazz = Class.forName(className);
                        if (AbstractLogic.class.isAssignableFrom(clazz)) {
                            for (Method method : clazz.getDeclaredMethods()) {
                                if (Modifier.isPublic(method.getModifiers())) {
                                    addForOutcomes(
                                            logicEvents,
                                            OpEvent.CategoryType.LOGIC,
                                            clazz.getSimpleName(),
                                            null,
                                            method.getName());
                                }
                            }
                        }
                    } catch (ClassNotFoundException | LinkageError e) {
                        LOG.error("Could not resolve logic class {}", className, e);
                    }
                });

                EVENTS.addAll(logicEvents);
                events = EVENTS;
            }
        }

        return events;
    }
}
