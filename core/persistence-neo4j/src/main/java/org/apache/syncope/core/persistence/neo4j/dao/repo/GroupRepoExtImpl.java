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
package org.apache.syncope.core.persistence.neo4j.dao.repo;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.cache.Cache;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.AnyChecker;
import org.apache.syncope.core.persistence.api.dao.AnyObjectDAO;
import org.apache.syncope.core.persistence.api.dao.AnyTypeClassDAO;
import org.apache.syncope.core.persistence.api.dao.AnyTypeDAO;
import org.apache.syncope.core.persistence.api.dao.DerSchemaDAO;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.RealmDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.Any;
import org.apache.syncope.core.persistence.api.entity.AnyTypeClass;
import org.apache.syncope.core.persistence.api.entity.AnyUtilsFactory;
import org.apache.syncope.core.persistence.api.entity.ExternalResource;
import org.apache.syncope.core.persistence.api.entity.anyobject.AMembership;
import org.apache.syncope.core.persistence.api.entity.anyobject.AnyObject;
import org.apache.syncope.core.persistence.api.entity.group.Group;
import org.apache.syncope.core.persistence.api.entity.group.GroupTypeExtension;
import org.apache.syncope.core.persistence.api.entity.user.UMembership;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.persistence.api.utils.RealmUtils;
import org.apache.syncope.core.persistence.neo4j.entity.AbstractAny;
import org.apache.syncope.core.persistence.neo4j.entity.EntityCacheKey;
import org.apache.syncope.core.persistence.neo4j.entity.Neo4jAnyTypeClass;
import org.apache.syncope.core.persistence.neo4j.entity.Neo4jExternalResource;
import org.apache.syncope.core.persistence.neo4j.entity.Neo4jRealm;
import org.apache.syncope.core.persistence.neo4j.entity.anyobject.Neo4jAMembership;
import org.apache.syncope.core.persistence.neo4j.entity.anyobject.Neo4jAnyObject;
import org.apache.syncope.core.persistence.neo4j.entity.group.Neo4jGroup;
import org.apache.syncope.core.persistence.neo4j.entity.group.Neo4jGroupTypeExtension;
import org.apache.syncope.core.persistence.neo4j.entity.user.Neo4jUMembership;
import org.apache.syncope.core.persistence.neo4j.entity.user.Neo4jUser;
import org.apache.syncope.core.persistence.neo4j.spring.NodeValidator;
import org.apache.syncope.core.provisioning.api.event.EntityLifecycleEvent;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.identityconnectors.framework.common.objects.SyncDeltaType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.data.neo4j.core.Neo4jTemplate;
import org.springframework.transaction.annotation.Transactional;

public class GroupRepoExtImpl extends AbstractAnyRepoExt<Group, Neo4jGroup> implements GroupRepoExt {

    protected final ApplicationEventPublisher publisher;

    protected final RealmDAO realmDAO;

    protected final UserDAO userDAO;

    protected final AnyObjectDAO anyObjectDAO;

    protected final NodeValidator nodeValidator;

    protected final Cache<EntityCacheKey, Neo4jUser> userCache;

    protected final Cache<EntityCacheKey, Neo4jGroup> groupCache;

    protected final Cache<EntityCacheKey, Neo4jAnyObject> anyObjectCache;

    public GroupRepoExtImpl(
            final AnyUtilsFactory anyUtilsFactory,
            final ApplicationEventPublisher publisher,
            final AnyTypeDAO anyTypeDAO,
            final AnyTypeClassDAO anyTypeClassDAO,
            final DerSchemaDAO derSchemaDAO,
            final RealmDAO realmDAO,
            final UserDAO userDAO,
            final AnyObjectDAO anyObjectDAO,
            final AnyChecker anyChecker,
            final Neo4jTemplate neo4jTemplate,
            final Neo4jClient neo4jClient,
            final NodeValidator nodeValidator,
            final Cache<EntityCacheKey, Neo4jUser> userCache,
            final Cache<EntityCacheKey, Neo4jGroup> groupCache,
            final Cache<EntityCacheKey, Neo4jAnyObject> anyObjectCache) {

        super(
                anyTypeDAO,
                anyTypeClassDAO,
                derSchemaDAO,
                anyChecker,
                anyUtilsFactory.getInstance(AnyTypeKind.GROUP),
                neo4jTemplate,
                neo4jClient);

        this.publisher = publisher;
        this.realmDAO = realmDAO;
        this.userDAO = userDAO;
        this.anyObjectDAO = anyObjectDAO;
        this.nodeValidator = nodeValidator;
        this.userCache = userCache;
        this.groupCache = groupCache;
        this.anyObjectCache = anyObjectCache;
    }

    @Override
    protected Cache<EntityCacheKey, Neo4jGroup> cache() {
        return groupCache;
    }

    @Override
    public Optional<OffsetDateTime> findLastChange(final String key) {
        return findLastChange(key, Neo4jGroup.NODE);
    }

    @Override
    public Collection<String> findAllResourceKeys(final String key) {
        return findById(key).map(Any::getResources).
                orElseGet(List::of).
                stream().map(ExternalResource::getKey).toList();
    }

    @Override
    public Map<String, Long> countByRealm() {
        Collection<Map<String, Object>> result = neo4jClient.query(
                "MATCH (n:" + Neo4jGroup.NODE + ")-[]-(r:" + Neo4jRealm.NODE + ") "
                + "RETURN r.fullPath AS realm, COUNT(n) AS counted").fetch().all();

        return result.stream().collect(Collectors.toMap(r -> r.get("realm").toString(), r -> (Long) r.get("counted")));
    }

    @Transactional(readOnly = true)
    @Override
    public void securityChecks(
            final Set<String> authRealms,
            final String key,
            final String realm) {

        // 0. check if AuthContextUtils.getUsername() is manager of the given group
        boolean authorized = authRealms.stream().
                map(authRealm -> RealmUtils.ManagerRealm.of(authRealm).orElse(null)).
                filter(Objects::nonNull).
                anyMatch(managerRealm -> key.equals(managerRealm.anyKey()));

        // 1. check if group is in Realm (or descendants) for which AuthContextUtils.getUsername() owns entitlement
        if (!authorized) {
            authorized = RealmUtils.SubtreePredicate.of(authRealms).test(realm);
        }

        if (!authorized) {
            Optional.ofNullable(key).map(EntityCacheKey::of).ifPresent(groupCache::remove);
            throw new DelegatedAdministrationException(realm, AnyTypeKind.GROUP.name(), key);
        }
    }

    @Transactional(readOnly = true)
    @Override
    public void securityChecksForMemberships(final Set<String> authRealms, final Collection<String> groups) {
        Set<String> groupAuthRealms = new HashSet<>(authRealms);
        groupAuthRealms.addAll(AuthContextUtils.getAuthorizations().
                getOrDefault(IdRepoEntitlement.GROUP_UPDATE, Set.of()));

        groups.stream().filter(Objects::nonNull).distinct().
                map(this::findById).flatMap(Optional::stream).
                forEach(group -> securityChecks(
                        groupAuthRealms, group.getKey(), group.getRealm().getFullPath()));
    }

    @Override
    public long countUMembers(final String groupKey) {
        return neo4jTemplate.count(
                "MATCH (u:" + Neo4jUser.NODE + ")-[]-"
                + "(n:" + Neo4jUMembership.NODE + ")-[]-"
                + "(g:" + Neo4jGroup.NODE + " {id: $groupKey}) "
                + "RETURN COUNT(DISTINCT u)",
                Map.of("groupKey", groupKey));
    }

    @Override
    public Map<String, GroupDAO.MembershipCounts> countMembers(final Collection<String> groupKeys) {
        if (groupKeys.isEmpty()) {
            return Map.of();
        }

        Map<String, long[]> counts = new HashMap<>();

        Collection<Map<String, Object>> userRows = neo4jClient.query(
                "MATCH (u:" + Neo4jUser.NODE + ")-[]-"
                + "(n:" + Neo4jUMembership.NODE + ")-[]-"
                + "(g:" + Neo4jGroup.NODE + ") "
                + "WHERE g.id IN $groupKeys "
                + "RETURN g.id AS groupKey, COUNT(DISTINCT u) AS members").
                bindAll(Map.of("groupKeys", groupKeys)).fetch().all();
        userRows.forEach(row -> counts.computeIfAbsent(
                row.get("groupKey").toString(), key -> new long[2])[0] =
                ((Number) row.get("members")).longValue());

        Collection<Map<String, Object>> anyObjectRows = neo4jClient.query(
                "MATCH (a:" + Neo4jAnyObject.NODE + ")-[]-"
                + "(n:" + Neo4jAMembership.NODE + ")-[]-"
                + "(g:" + Neo4jGroup.NODE + ") "
                + "WHERE g.id IN $groupKeys "
                + "RETURN g.id AS groupKey, COUNT(DISTINCT a) AS members").
                bindAll(Map.of("groupKeys", groupKeys)).fetch().all();
        anyObjectRows.forEach(row -> counts.computeIfAbsent(
                row.get("groupKey").toString(), key -> new long[2])[1] =
                ((Number) row.get("members")).longValue());

        Map<String, GroupDAO.MembershipCounts> result = new HashMap<>(counts.size());
        counts.forEach((key, value) -> result.put(key, new GroupDAO.MembershipCounts(value[0], value[1])));
        return result;
    }

    @Override
    public List<String> findUMembers(final String groupKey) {
        Collection<Map<String, Object>> result = neo4jClient.query(
                "MATCH (u:" + Neo4jUser.NODE + ")-[]-"
                + "(n:" + Neo4jUMembership.NODE + ")-[]-"
                + "(g:" + Neo4jGroup.NODE + " {id: $groupKey}) "
                + "RETURN u.id").bindAll(Map.of("groupKey", groupKey)).fetch().all();
        return result.stream().map(found -> found.get("u.id").toString()).toList();
    }

    @Override
    public boolean existsUMembership(final String userKey, final String groupKey) {
        return neo4jClient.query(
                "MATCH (u:" + Neo4jUser.NODE + " {id: $userKey})-[]-"
                + "(n:" + Neo4jUMembership.NODE + ")-[]-"
                + "(g:" + Neo4jGroup.NODE + " {id: $groupKey}) "
                + "RETURN n.id LIMIT 1").
                bindAll(Map.of("userKey", userKey, "groupKey", groupKey)).
                fetch().one().isPresent();
    }

    @Override
    public List<UMembership> findUMemberships(final Group group, final Pageable pageable) {
        String paged = "";
        if (pageable.isPaged()) {
            paged = " SKIP " + pageable.getPageSize() * pageable.getPageNumber()
                    + " LIMIT " + pageable.getPageSize();
        }
        return toList(
                neo4jClient.query(
                        "MATCH (n:" + Neo4jUMembership.NODE + ")-[]-(g:" + Neo4jGroup.NODE + " {id: $id}) "
                        + "RETURN n.id" + paged)
                        .bindAll(Map.of("id", group.getKey())).fetch().all(),
                "n.id",
                Neo4jUMembership.class,
                null);
    }

    @Override
    public long countAMembers(final String groupKey) {
        return neo4jTemplate.count(
                "MATCH (a:" + Neo4jAnyObject.NODE + ")-[]-"
                + "(n:" + Neo4jAMembership.NODE + ")-[]-"
                + "(g:" + Neo4jGroup.NODE + " {id: $groupKey}) "
                + "RETURN COUNT(DISTINCT a)",
                Map.of("groupKey", groupKey));
    }

    @Override
    public List<String> findAMembers(final String groupKey) {
        Collection<Map<String, Object>> result = neo4jClient.query(
                "MATCH (a:" + Neo4jAnyObject.NODE + ")-[]-"
                + "(n:" + Neo4jAMembership.NODE + ")-[]-"
                + "(g:" + Neo4jGroup.NODE + " {id: $groupKey}) "
                + "RETURN a.id").bindAll(Map.of("groupKey", groupKey)).fetch().all();
        return result.stream().map(found -> found.get("a.id").toString()).toList();
    }

    @Override
    public boolean existsAMembership(final String anyObjectKey, final String groupKey) {
        return neo4jClient.query(
                "MATCH (a:" + Neo4jAnyObject.NODE + " {id: $anyObjectKey})-[]-"
                + "(n:" + Neo4jAMembership.NODE + ")-[]-"
                + "(g:" + Neo4jGroup.NODE + " {id: $groupKey}) "
                + "RETURN n.id LIMIT 1").
                bindAll(Map.of("anyObjectKey", anyObjectKey, "groupKey", groupKey)).
                fetch().one().isPresent();
    }

    @Override
    public List<AMembership> findAMemberships(final Group group) {
        return toList(
                neo4jClient.query(
                        "MATCH (n:" + Neo4jAMembership.NODE + ")-[]-(g:" + Neo4jGroup.NODE + " {id: $id}) "
                        + "RETURN n.id").bindAll(Map.of("id", group.getKey())).fetch().all(),
                "n.id",
                Neo4jAMembership.class,
                null);
    }

    @Override
    protected void securityChecks(final Group group) {
        Set<String> authRealms = AuthContextUtils.getAuthorizations().
                getOrDefault(IdRepoEntitlement.GROUP_READ, Set.of());

        securityChecks(authRealms, group.getKey(), group.getRealm().getFullPath());
    }

    @Override
    public boolean isManager(final String key) {
        return neo4jTemplate.count(
                "MATCH (n:" + Neo4jGroup.NODE + " {id: $key})<-"
                + "[:" + AbstractAny.GROUP_MANAGER_REL + "]-"
                + "(p) "
                + "WHERE p:" + Neo4jUser.NODE + " OR p:" + Neo4jGroup.NODE + " OR p:" + Neo4jAnyObject.NODE + " "
                + "RETURN COUNT(p.id)",
                Map.of("key", key)) > 0;
    }

    @Override
    public List<User> findManagedUsers(final String key) {
        Collection<Map<String, Object>> result = neo4jClient.query(
                // (a) U has gManager set to G1
                "MATCH (n:" + Neo4jGroup.NODE + " {id: $key})-"
                + "[:" + AbstractAny.GROUP_MANAGER_REL + "]-"
                + "(p:" + Neo4jUser.NODE + ") RETURN p.id AS id "
                + "UNION "
                // (b) G2 has gManager set to G1
                + "MATCH (n:" + Neo4jGroup.NODE + " {id: $key})-"
                + "[:" + AbstractAny.GROUP_MANAGER_REL + "]-"
                + "(g:" + Neo4jGroup.NODE + ")-[]-"
                + "(:" + Neo4jUMembership.NODE + ")-[]-"
                + "(p:" + Neo4jUser.NODE + ") RETURN p.id AS id").
                bindAll(Map.of("key", key)).fetch().all();

        return findAllById(
                result.stream().map(found -> found.get("id").toString()).toList(),
                Neo4jUser.class,
                userCache);
    }

    @Override
    public List<Group> findManagedGroups(final String key) {
        Collection<Map<String, Object>> result = neo4jClient.query(
                // (a) G2 has gManager set to G1
                "MATCH (n:" + Neo4jGroup.NODE + " {id: $key})-"
                + "[:" + AbstractAny.GROUP_MANAGER_REL + "]-"
                + "(p:" + Neo4jGroup.NODE + ") RETURN p.id AS id").
                bindAll(Map.of("key", key)).fetch().all();

        return findAllById(
                result.stream().map(found -> found.get("id").toString()).toList(),
                Neo4jGroup.class,
                groupCache);
    }

    @Override
    public List<AnyObject> findManagedAnyObjects(final String key) {
        Collection<Map<String, Object>> result = neo4jClient.query(
                // (a) O has gManager set to G1
                "MATCH (n:" + Neo4jGroup.NODE + " {id: $key})-"
                + "[:" + AbstractAny.GROUP_MANAGER_REL + "]-"
                + "(p:" + Neo4jAnyObject.NODE + ") RETURN p.id AS id "
                + "UNION "
                // (b) G2 has gManager set to G1
                + "MATCH (n:" + Neo4jGroup.NODE + " {id: $key})-"
                + "[:" + AbstractAny.GROUP_MANAGER_REL + "]-"
                + "(g:" + Neo4jGroup.NODE + ")-[]-"
                + "(:" + Neo4jAMembership.NODE + ")-[]-"
                + "(p:" + Neo4jAnyObject.NODE + ") RETURN p.id AS id").
                bindAll(Map.of("key", key)).fetch().all();

        return findAllById(
                result.stream().map(found -> found.get("id").toString()).toList(),
                Neo4jAnyObject.class,
                anyObjectCache);
    }

    @Override
    public <S extends Group> S save(final S group) {
        anyChecker.checkBeforeSave(group, anyUtils);

        // unlink any resource, aux class, user or group owner that was unlinked from group
        // delete any dynamic membership or type extension that was removed from group
        neo4jTemplate.findById(group.getKey(), Neo4jGroup.class).ifPresent(before -> {
            before.getResources().stream().filter(resource -> !group.getResources().contains(resource)).
                    forEach(resource -> deleteRelationship(
                            Neo4jGroup.NODE,
                            Neo4jExternalResource.NODE,
                            group.getKey(),
                            resource.getKey(),
                            Neo4jGroup.GROUP_RESOURCE_REL));
            before.getAuxClasses().stream().filter(auxClass -> !group.getAuxClasses().contains(auxClass)).
                    forEach(auxClass -> deleteRelationship(
                            Neo4jGroup.NODE,
                            Neo4jAnyTypeClass.NODE,
                            group.getKey(),
                            auxClass.getKey(),
                            Neo4jGroup.GROUP_AUX_CLASSES_REL));
            if (before.getuManager() != null && group.getuManager() == null) {
                deleteRelationship(
                        Neo4jGroup.NODE,
                        Neo4jUser.NODE,
                        group.getKey(),
                        before.getuManager().getKey(),
                        AbstractAny.USER_MANAGER_REL);
            }
            if (before.getgManager() != null && group.getgManager() == null) {
                deleteRelationship(
                        Neo4jGroup.NODE,
                        Neo4jGroup.NODE,
                        group.getKey(),
                        before.getgManager().getKey(),
                        AbstractAny.GROUP_MANAGER_REL);
            }

            Set<String> beforeTypeExts = before.getTypeExtensions().stream().map(GroupTypeExtension::getKey).
                    collect(Collectors.toSet());
            beforeTypeExts.removeAll(group.getTypeExtensions().stream().map(GroupTypeExtension::getKey).toList());
            neo4jTemplate.deleteAllById(beforeTypeExts, Neo4jGroupTypeExtension.class);
        });

        S merged = neo4jTemplate.save(nodeValidator.validate(group));

        groupCache.put(EntityCacheKey.of(merged.getKey()), (Neo4jGroup) merged);

        return merged;
    }

    @Override
    public void delete(final Group group) {
        findAMemberships(group).forEach(membership -> {
            AnyObject leftEnd = membership.getLeftEnd();
            leftEnd.remove(membership);
            membership.setRightEnd(null);
            leftEnd.getPlainAttrs(membership).forEach(leftEnd::remove);
            neo4jTemplate.deleteById(membership.getKey(), Neo4jAMembership.class);

            anyObjectDAO.save(leftEnd);
            publisher.publishEvent(
                    new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, leftEnd, AuthContextUtils.getDomain()));
        });

        findUMemberships(group, Pageable.unpaged()).forEach(membership -> {
            User leftEnd = membership.getLeftEnd();
            leftEnd.remove(membership);
            membership.setRightEnd(null);
            leftEnd.getPlainAttrs(membership).forEach(leftEnd::remove);
            neo4jTemplate.deleteById(membership.getKey(), Neo4jUMembership.class);

            userDAO.save(leftEnd);
            publisher.publishEvent(
                    new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, leftEnd, AuthContextUtils.getDomain()));
        });

        groupCache.remove(EntityCacheKey.of(group.getKey()));

        cascadeDelete(
                Neo4jGroupTypeExtension.NODE,
                Neo4jGroup.NODE,
                group.getKey());

        neo4jTemplate.deleteById(group.getKey(), Neo4jGroup.class);
    }

    @Override
    public List<GroupTypeExtension> findTypeExtensions(final AnyTypeClass anyTypeClass) {
        return findByRelationship(
                Neo4jGroupTypeExtension.NODE,
                Neo4jAnyTypeClass.NODE,
                anyTypeClass.getKey(),
                Neo4jGroupTypeExtension.class,
                null);
    }
}
