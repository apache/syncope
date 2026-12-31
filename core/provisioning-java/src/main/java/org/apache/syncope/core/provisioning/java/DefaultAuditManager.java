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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.cache.Cache;
import org.apache.commons.lang3.StringUtils;
import org.apache.syncope.common.lib.types.OpEvent;
import org.apache.syncope.core.persistence.api.dao.AuditConfDAO;
import org.apache.syncope.core.persistence.api.dao.AuditEventDAO;
import org.apache.syncope.core.persistence.api.entity.AuditConf;
import org.apache.syncope.core.persistence.api.entity.AuditEvent;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.utils.ExceptionUtils2;
import org.apache.syncope.core.provisioning.api.AuditEventProcessor;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.event.AfterHandlingEvent;
import org.apache.syncope.core.provisioning.api.serialization.POJOHelper;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.identityconnectors.framework.common.objects.OperationalAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public class DefaultAuditManager implements AuditManager {

    protected static final Logger LOG = LoggerFactory.getLogger(AuditManager.class);

    protected static final Set<String> SENSITIVE_PROPERTY_NAMES = Set.of(
            OperationalAttributes.PASSWORD_NAME.toLowerCase(), "accesstoken", "adminmfasecret", "adminpassword",
            "apikey", "bindcredential", "bindpassword", "clientsecret", "credential", "credentials",
            "json", "jwt", "keypassword", "otp", "password", "passwd", "privatekey", "recordkey", "recoverycodes",
            "refreshtoken", "resettoken", "scratchcodes", "secret", "secretkey", "securityanswer", "token",
            "validationcode");

    protected static String cacheKey(
            final String domain,
            final OpEvent.CategoryType type,
            final String category,
            final String subcategory,
            final String op) {

        return StringUtils.defaultString(domain) + '|' + type + '|' + StringUtils.defaultString(category)
                + '|' + StringUtils.defaultString(subcategory) + '|' + StringUtils.defaultString(op);
    }

    protected static String maskAndSerialize(final Object object) {
        JsonNode root = POJOHelper.convertValue(object, JsonNode.class);
        if (root == null) {
            return null;
        }

        maskSensitive(root);
        return POJOHelper.serialize(root);
    }

    protected static String maskSerialized(final String serialized) {
        if (serialized == null) {
            return null;
        }

        JsonNode root = POJOHelper.deserialize(serialized, JsonNode.class);
        if (root == null || root.isValueNode()) {
            return serialized;
        }

        maskSensitive(root);
        return POJOHelper.serialize(root);
    }

    protected static void maskSensitive(final JsonNode node) {
        if (node.isObject()) {
            ObjectNode object = (ObjectNode) node;
            List<String> sensitive = new ArrayList<>();

            for (Map.Entry<String, JsonNode> field : object.properties()) {
                if (isSensitive(object, field.getKey(), field.getValue())) {
                    sensitive.add(field.getKey());
                } else {
                    maskSensitive(field.getValue());
                }
            }

            sensitive.forEach(name -> replaceWithMask(object, name));
        } else if (node.isArray()) {
            node.forEach(DefaultAuditManager::maskSensitive);
        }
    }

    protected static boolean isSensitive(final ObjectNode object, final String name, final JsonNode value) {
        String property = name.toLowerCase(Locale.ROOT);
        if (isSensitiveName(property)) {
            return true;
        }

        // 'attributes' is only sensitive when holding a plain JSON string, e.g. WAConsentDecision's consented
        // attribute values: collections of named attributes (like connector ones) are instead traversed, so that
        // their names remain visible
        if ("attributes".equals(property) && value.isValueNode()) {
            return true;
        }

        if ("value".equals(property) || property.startsWith("valuesto")) {
            String attributeName = object.path("name").asString(null);
            if (isSensitiveName(attributeName)) {
                return true;
            }
        }

        if ("value".equals(property) && object.has("operation")) {
            return true;
        }

        return "values".equals(property)
                && value.isArray()
                && object.path("schema").path("confidential").asBoolean(false);
    }

    protected static boolean isSensitiveName(final String name) {
        return name != null && SENSITIVE_PROPERTY_NAMES.contains(name.toLowerCase(Locale.ROOT));
    }

    protected static void replaceWithMask(final ObjectNode object, final String name) {
        JsonNode value = object.get(name);
        if (value.isArray()) {
            ArrayNode masked = object.putArray(name);
            value.forEach(child -> masked.add(MASKED_VALUE));
        } else {
            object.put(name, MASKED_VALUE);
        }
    }

    protected final AuditConfDAO auditConfDAO;

    protected final AuditEventDAO auditEventDAO;

    protected final EntityFactory entityFactory;

    protected final List<AuditEventProcessor> auditEventProcessors;

    protected final AsyncTaskExecutor taskExecutor;

    protected final Cache<String, Boolean> availabilityCache;

    public DefaultAuditManager(
            final AuditConfDAO auditConfDAO,
            final AuditEventDAO auditEventDAO,
            final EntityFactory entityFactory,
            final List<AuditEventProcessor> auditEventProcessors,
            final AsyncTaskExecutor taskExecutor,
            final Cache<String, Boolean> availabilityCache) {

        this.auditConfDAO = auditConfDAO;
        this.auditEventDAO = auditEventDAO;
        this.entityFactory = entityFactory;
        this.auditEventProcessors = auditEventProcessors;
        this.taskExecutor = taskExecutor;
        this.availabilityCache = availabilityCache;
    }

    @Override
    public boolean auditRequested(
            final String domain,
            final String who,
            final OpEvent.CategoryType type,
            final String category,
            final String subcategory,
            final String op) {

        String key = cacheKey(domain, type, category, subcategory, op);

        Boolean cached = availabilityCache.get(key);
        if (cached == null) {
            cached = AuthContextUtils.callAsAdmin(domain, () -> {
                OpEvent opEvent = new OpEvent(type, category, subcategory, op, OpEvent.Outcome.SUCCESS);
                if (auditConfDAO.findById(opEvent.toString()).map(AuditConf::isActive).orElse(false)) {
                    return true;
                }

                opEvent = new OpEvent(type, category, subcategory, op, OpEvent.Outcome.FAILURE);
                return auditConfDAO.findById(opEvent.toString()).map(AuditConf::isActive).orElse(false);
            });
            availabilityCache.put(key, cached);
        }

        return cached;
    }

    @Override
    public void invalidateCache() {
        availabilityCache.clear();
    }

    @Override
    public void audit(final AfterHandlingEvent event) {
        audit(
                event.getDomain(),
                event.getWho(),
                event.getType(),
                event.getCategory(),
                event.getSubcategory(),
                event.getOp(),
                event.getOutcome(),
                event.getBefore(),
                event.getOutput(),
                event.getInput());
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
                            ifPresent(b -> auditEvent.setBefore(maskAndSerialize(b)));

                    Optional.ofNullable(input).ifPresent(in -> auditEvent.setInputs(Arrays.stream(in).
                            map(DefaultAuditManager::maskAndSerialize).toList()));

                    if (output instanceof Throwable throwable) {
                        auditEvent.setOutput(throwable.getMessage());
                        auditEvent.setThrowable(ExceptionUtils2.getFullStackTrace(throwable));
                    } else {
                        Optional.ofNullable(output).
                                ifPresent(out -> auditEvent.setOutput(maskAndSerialize(out)));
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
