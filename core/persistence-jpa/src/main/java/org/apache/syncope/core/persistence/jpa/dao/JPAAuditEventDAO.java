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
package org.apache.syncope.core.persistence.jpa.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.syncope.common.lib.to.AuditEventTO;
import org.apache.syncope.common.lib.types.OpEvent;
import org.apache.syncope.core.persistence.api.dao.AuditEventDAO;
import org.apache.syncope.core.persistence.api.entity.AuditEvent;
import org.apache.syncope.core.persistence.common.dao.AbstractAuditEventDAO;
import org.apache.syncope.core.persistence.jpa.entity.JPAAuditEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

public class JPAAuditEventDAO extends AbstractAuditEventDAO implements AuditEventDAO {

    protected static final int IN_CLAUSE_MAX_SIZE = 500;

    protected static class AuditEventCriteriaBuilder {

        protected final StringBuilder query = new StringBuilder();

        protected String andIfNeeded() {
            return query.length() == 0 ? " " : " AND ";
        }

        protected int setParameter(final List<Object> parameters, final Object parameter) {
            parameters.add(parameter);
            return parameters.size();
        }

        protected AuditEventCriteriaBuilder entityKey(final String entityKey, final List<Object> parameters) {
            if (entityKey != null) {
                checkEntityKey(entityKey);

                String pattern = "%\"key\":\"" + entityKey + "\"%";
                query.append(andIfNeeded()).
                        append("(before_value LIKE ?").append(setParameter(parameters, pattern)).append(" ESCAPE '#'").
                        append(" OR inputs LIKE ?").append(setParameter(parameters, pattern)).append(" ESCAPE '#'").
                        append(" OR output LIKE ?").append(setParameter(parameters, pattern)).append(" ESCAPE '#'").
                        append(" OR throwable LIKE ?").append(setParameter(parameters, pattern)).append(" ESCAPE '#')");
            }
            return this;
        }

        public AuditEventCriteriaBuilder username(final Set<String> username, final List<Object> parameters) {
            if (!CollectionUtils.isEmpty(username)) {
                query.append(andIfNeeded()).
                        append('(').
                        append(username.stream().map(value -> {
                            String pattern = "%\"username\":\"" + escapeForLike(value) + "\"%";
                            return "(before_value LIKE ?" + setParameter(parameters, pattern) + " ESCAPE '#'"
                                    + " OR inputs LIKE ?" + setParameter(parameters, pattern) + " ESCAPE '#'"
                                    + " OR output LIKE ?" + setParameter(parameters, pattern) + " ESCAPE '#'"
                                    + " OR throwable LIKE ?" + setParameter(parameters, pattern) + " ESCAPE '#')";
                        }).collect(Collectors.joining(" OR "))).
                        append(')');
            }
            return this;
        }

        public AuditEventCriteriaBuilder who(final Set<String> who, final List<Object> parameters) {
            if (!CollectionUtils.isEmpty(who)) {
                query.append(andIfNeeded()).append("who IN (").
                        append(who.stream().
                                map(value -> "?" + setParameter(parameters, value)).
                                collect(Collectors.joining(", "))).
                        append(")");
            }
            return this;
        }

        public AuditEventCriteriaBuilder opEvent(
                final OpEvent.CategoryType type,
                final String category,
                final String subcategory,
                final String op,
                final OpEvent.Outcome outcome,
                final List<Object> parameters) {

            query.append(andIfNeeded()).
                    append("opEvent LIKE ?").append(setParameter(
                    parameters,
                    toOpEvent(type, category, subcategory, op, outcome).replace("[]", "[%]"))).
                    append(" ESCAPE '#'");

            return this;
        }

        public AuditEventCriteriaBuilder before(final OffsetDateTime before, final List<Object> parameters) {
            if (before != null) {
                query.append(andIfNeeded()).
                        append("event_date").append(" <= ?").append(setParameter(parameters, before));
            }
            return this;
        }

        public AuditEventCriteriaBuilder after(final OffsetDateTime after, final List<Object> parameters) {
            if (after != null) {
                query.append(andIfNeeded()).
                        append("event_date").append(" >= ?").append(setParameter(parameters, after));
            }
            return this;
        }

        public String build() {
            return query.toString();
        }
    }

    protected final EntityManager entityManager;

    public JPAAuditEventDAO(final EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Transactional
    @Override
    public AuditEvent save(final AuditEvent auditEvent) {
        return entityManager.merge(auditEvent);
    }

    protected AuditEventCriteriaBuilder criteriaBuilder(final String entityKey, final List<Object> parameters) {
        return new AuditEventCriteriaBuilder().entityKey(entityKey, parameters);
    }

    protected void fillWithParameters(final Query query, final List<Object> parameters) {
        for (int i = 0; i < parameters.size(); i++) {
            if (parameters.get(i) instanceof Boolean aBoolean) {
                query.setParameter(i + 1, aBoolean ? 1 : 0);
            } else {
                query.setParameter(i + 1, parameters.get(i));
            }
        }
    }

    @Transactional(readOnly = true)
    @Override
    public long count(
            final String entityKey,
            final Set<String> username,
            final Set<String> who,
            final OpEvent.CategoryType type,
            final String category,
            final String subcategory,
            final String op,
            final OpEvent.Outcome outcome,
            final OffsetDateTime before,
            final OffsetDateTime after) {

        List<Object> parameters = new ArrayList<>();
        String queryString = "SELECT COUNT(0)"
                + " FROM " + JPAAuditEvent.TABLE
                + " WHERE" + criteriaBuilder(entityKey, parameters).
                        username(username, parameters).
                        who(who, parameters).
                        opEvent(type, category, subcategory, op, outcome, parameters).
                        before(before, parameters).
                        after(after, parameters).
                        build();
        Query query = entityManager.createNativeQuery(queryString);
        fillWithParameters(query, parameters);

        return ((Number) query.getSingleResult()).longValue();
    }

    @Transactional(readOnly = true)
    @Override
    public List<AuditEventTO> search(
            final String entityKey,
            final Set<String> username,
            final Set<String> who,
            final OpEvent.CategoryType type,
            final String category,
            final String subcategory,
            final String op,
            final OpEvent.Outcome outcome,
            final OffsetDateTime before,
            final OffsetDateTime after,
            final Pageable pageable) {

        List<Object> parameters = new ArrayList<>();
        String queryString = "SELECT id"
                + " FROM " + JPAAuditEvent.TABLE
                + " WHERE" + criteriaBuilder(entityKey, parameters).
                        username(username, parameters).
                        who(who, parameters).
                        opEvent(type, category, subcategory, op, outcome, parameters).
                        before(before, parameters).
                        after(after, parameters).
                        build();

        List<Sort.Order> orderBy = filterOrderBy(pageable.getSort().stream(), JPAAuditEvent.class);
        if (!orderBy.isEmpty()) {
            queryString += " ORDER BY " + orderBy.stream().
                    map(clause -> ("when".equals(clause.getProperty())
                            ? "event_date"
                            : clause.getProperty()) + ' ' + clause.getDirection().name()).
                    collect(Collectors.joining(","));
        }

        Query query = entityManager.createNativeQuery(queryString);
        fillWithParameters(query, parameters);

        if (pageable.isPaged()) {
            query.setFirstResult(pageable.getPageSize() * pageable.getPageNumber());
            query.setMaxResults(pageable.getPageSize());
        }

        @SuppressWarnings("unchecked")
        List<Object> entries = query.getResultList();
        List<String> ids = entries.stream().map(Object::toString).toList();

        if (ids.isEmpty()) {
            return List.of();
        }

        Map<String, JPAAuditEvent> found = new HashMap<>();
        for (int i = 0; i < ids.size(); i += IN_CLAUSE_MAX_SIZE) {
            List<String> chunk = ids.subList(i, Math.min(i + IN_CLAUSE_MAX_SIZE, ids.size()));
            entityManager.createQuery(
                    "SELECT e FROM " + JPAAuditEvent.class.getSimpleName() + " e WHERE e.id IN :ids",
                    JPAAuditEvent.class).
                    setParameter("ids", chunk).
                    getResultList().
                    forEach(event -> found.put(event.getKey(), event));
        }

        return ids.stream().
                map(found::get).
                filter(Objects::nonNull).
                map(this::toAuditEventTO).
                toList();
    }
}
