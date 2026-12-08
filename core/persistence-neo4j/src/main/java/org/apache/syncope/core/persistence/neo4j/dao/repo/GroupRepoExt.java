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

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.entity.AnyTypeClass;
import org.apache.syncope.core.persistence.api.entity.anyobject.AMembership;
import org.apache.syncope.core.persistence.api.entity.anyobject.AnyObject;
import org.apache.syncope.core.persistence.api.entity.group.Group;
import org.apache.syncope.core.persistence.api.entity.group.GroupTypeExtension;
import org.apache.syncope.core.persistence.api.entity.user.UMembership;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.springframework.data.domain.Pageable;

public interface GroupRepoExt extends AnyRepoExt<Group> {

    String CACHE = "groupCache";

    Map<String, Long> countByRealm();

    void securityChecks(Set<String> authRealms, String key, String realm);

    void securityChecksForMemberships(Set<String> authRealms, Collection<String> groups);

    long countUMembers(String groupKey);

    Map<String, GroupDAO.MembershipCounts> countMembers(Collection<String> groupKeys);

    List<String> findUMembers(String groupKey);

    boolean existsUMembership(String userKey, String groupKey);

    List<UMembership> findUMemberships(Group group, Pageable pageable);

    long countAMembers(String groupKey);

    List<String> findAMembers(String groupKey);

    boolean existsAMembership(String anyObjectKey, String groupKey);

    List<AMembership> findAMemberships(Group group);

    List<GroupTypeExtension> findTypeExtensions(AnyTypeClass anyTypeClass);

    boolean isManager(String key);

    List<User> findManagedUsers(String key);

    List<Group> findManagedGroups(String key);

    List<AnyObject> findManagedAnyObjects(String key);

    @Override
    <S extends Group> S save(S group);

    @Override
    void delete(Group group);
}
