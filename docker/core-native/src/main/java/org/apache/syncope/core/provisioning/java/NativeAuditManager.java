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
package org.apache.syncope.core.provisioning.java;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.cache.Cache;
import org.apache.syncope.common.keymaster.client.api.model.Domain;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.common.lib.to.ConnInstanceTO;
import org.apache.syncope.common.lib.to.ResourceTO;
import org.apache.syncope.common.lib.to.UserTO;
import org.apache.syncope.common.lib.types.ConnConfProperty;
import org.apache.syncope.common.lib.types.OpEvent;
import org.apache.syncope.core.persistence.api.dao.AuditConfDAO;
import org.apache.syncope.core.persistence.api.dao.AuditEventDAO;
import org.apache.syncope.core.persistence.api.entity.AuditConf;
import org.apache.syncope.core.persistence.api.entity.AuditEvent;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.utils.ExceptionUtils2;
import org.apache.syncope.core.provisioning.api.AuditEventProcessor;
import org.apache.syncope.core.provisioning.api.serialization.POJOHelper;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.transaction.annotation.Transactional;

/**
 * Native-only audit manager: replaces the Java-serialization clone used while masking sensitive values with a
 * JSON round-trip, which is fully supported by GraalVM native image.
 */
public class NativeAuditManager extends DefaultAuditManager {

    public NativeAuditManager(
            final AuditConfDAO auditConfDAO,
            final AuditEventDAO auditEventDAO,
            final EntityFactory entityFactory,
            final List<AuditEventProcessor> auditEventProcessors,
            final AsyncTaskExecutor taskExecutor,
            final Cache<String, Boolean> availabilityCache) {

        super(auditConfDAO, auditEventDAO, entityFactory, auditEventProcessors, taskExecutor, availabilityCache);
    }

    private static <T> T clone(final T object, final Class<? extends T> type) {
        String json = POJOHelper.serialize(object);
        return json == null ? object : POJOHelper.deserialize(json, type);
    }

    protected static void maskSensitive(final List<ConnConfProperty> conf) {
        conf.stream().filter(property -> property.getSchema().isConfidential()).forEach(property -> {
            int size = property.getValues().size();
            property.getValues().clear();
            for (int i = 0; i < size; i++) {
                property.getValues().add(MASKED_VALUE);
            }
        });
    }

    protected static Object maskSensitive(final Object object) {
        return switch (object) {
            case UserTO userTO -> {
                UserTO clone = clone(userTO, UserTO.class);
                if (clone.getPassword() != null) {
                    clone.setPassword(MASKED_VALUE);
                }
                clone.getLinkedAccounts().forEach(linkedAccount -> {
                    if (linkedAccount.getPassword() != null) {
                        linkedAccount.setPassword(MASKED_VALUE);
                    }
                });
                yield clone;
            }

            case UserCR userCR -> {
                UserCR clone = clone(userCR, UserCR.class);
                if (clone.getPassword() != null) {
                    clone.setPassword(MASKED_VALUE);
                }
                if (clone.getSecurityAnswer() != null) {
                    clone.setSecurityAnswer(MASKED_VALUE);
                }
                clone.getLinkedAccounts().forEach(linkedAccount -> {
                    if (linkedAccount.getPassword() != null) {
                        linkedAccount.setPassword(MASKED_VALUE);
                    }
                });
                yield clone;
            }

            case UserUR userUR -> {
                UserUR clone = clone(userUR, UserUR.class);
                if (clone.getPassword() != null) {
                    clone.getPassword().setValue(MASKED_VALUE);
                }
                if (clone.getSecurityAnswer() != null) {
                    clone.getSecurityAnswer().setValue(MASKED_VALUE);
                }
                clone.getLinkedAccounts().forEach(linkedAccountUR -> Optional.ofNullable(
                        linkedAccountUR.getLinkedAccountTO()).ifPresent(linkedAccount -> {

                    if (linkedAccount.getPassword() != null) {
                        linkedAccount.setPassword(MASKED_VALUE);
                    }
                }));
                yield clone;
            }

            case ConnInstanceTO connInstanceTO -> {
                ConnInstanceTO clone = clone(connInstanceTO, ConnInstanceTO.class);
                maskSensitive(clone.getConf());
                yield clone;
            }

            case ResourceTO resourceTO -> {
                ResourceTO clone = clone(resourceTO, ResourceTO.class);
                clone.getConfOverride().ifPresent(NativeAuditManager::maskSensitive);
                yield clone;
            }

            case Domain domain -> {
                Domain clone = clone(domain, domain.getClass());
                clone.setAdminPassword(MASKED_VALUE);
                yield clone;
            }

            case null ->
                null;
            default ->
                object;
        };
    }

    @Override
    public void audit(
            final String domain,
            final String who,
            final OpEvent.CategoryType type,
            final String category,
            final String subcategory,
            final String op,
            final OpEvent.Outcome outcome,
            final Object before,
            final Object output,
            final Object... input) {

        taskExecutor.submit(() -> AuthContextUtils.runAsAdmin(domain, new Runnable() {

            @Transactional
            @Override
            public void run() {
                OpEvent opEvent = new OpEvent(type, category, subcategory, op, outcome);

                Optional<? extends AuditConf> auditConf = auditConfDAO.findById(opEvent.toString());
                if (auditConf.isEmpty()) {
                    LOG.debug("No audit conf found for {}, skipping", opEvent);
                    return;
                }
                if (!auditConf.get().isActive()) {
                    LOG.debug("Audit conf found for {} is not active, skipping", opEvent);
                    return;
                }

                try {
                    AuditEvent auditEvent = entityFactory.newEntity(AuditEvent.class);
                    auditEvent.setOpEvent(opEvent.toString());
                    auditEvent.setWho(who);
                    auditEvent.setWhen(OffsetDateTime.now());
                    Optional.ofNullable(before).
                            ifPresent(b -> auditEvent.setBefore(POJOHelper.serialize(maskSensitive(b))));

                    Optional.ofNullable(input).ifPresent(in -> auditEvent.setInputs(Arrays.stream(in).
                            filter(Objects::nonNull).map(NativeAuditManager::maskSensitive).map(POJOHelper::serialize).
                            toList()));

                    if (output instanceof Throwable throwable) {
                        auditEvent.setOutput(throwable.getMessage());
                        auditEvent.setThrowable(ExceptionUtils2.getFullStackTrace(throwable));
                    } else {
                        Optional.ofNullable(output).
                                ifPresent(out -> auditEvent.setOutput(POJOHelper.serialize(maskSensitive(out))));
                    }

                    auditEventDAO.save(auditEvent);

                    auditEventProcessors.stream().
                            filter(p -> p.getEvents(domain).contains(opEvent)).
                            forEach(p -> p.process(domain, auditEvent));
                } catch (Exception e) {
                    LOG.error("While processing audit event for conf {}", opEvent, e);
                }
            }
        }));
    }
}
