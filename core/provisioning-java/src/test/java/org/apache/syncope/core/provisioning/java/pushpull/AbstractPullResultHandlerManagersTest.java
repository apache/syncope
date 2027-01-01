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
package org.apache.syncope.core.provisioning.java.pushpull;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.common.lib.types.AnyEntitlement;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.ConflictResolutionAction;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.MatchType;
import org.apache.syncope.common.lib.types.TaskType;
import org.apache.syncope.core.persistence.api.dao.AnyTypeDAO;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.AnyType;
import org.apache.syncope.core.persistence.api.entity.AnyUtils;
import org.apache.syncope.core.persistence.api.entity.AnyUtilsFactory;
import org.apache.syncope.core.persistence.api.entity.ExternalResource;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.group.Group;
import org.apache.syncope.core.persistence.api.entity.task.PullTask;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.Connector;
import org.apache.syncope.core.provisioning.api.pushpull.InboundActions;
import org.apache.syncope.core.provisioning.api.pushpull.ProvisioningProfile;
import org.apache.syncope.core.provisioning.api.rules.InboundMatch;
import org.apache.syncope.core.spring.security.AccessTokenManager;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class AbstractPullResultHandlerManagersTest {

    private static Realm realm(final String fullPath) {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(fullPath);
        return realm;
    }

    private static void authenticate(final String entitlement, final String realm) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "caller",
                        "password",
                        List.of(new SyncopeGrantedAuthority(entitlement, realm))));
    }

    private UserDAO userDAO;

    private GroupDAO groupDAO;

    private UserDAO anyDAO;

    private InboundMatcher inboundMatcher;

    private AnyTypeDAO anyTypeDAO;

    private AccessTokenManager accessTokenManager;

    private DefaultUserPullResultHandler handler;

    @BeforeEach
    void setUp() {
        userDAO = mock(UserDAO.class);
        groupDAO = mock(GroupDAO.class);
        anyDAO = mock(UserDAO.class);
        inboundMatcher = mock(InboundMatcher.class);
        anyTypeDAO = mock(AnyTypeDAO.class);
        accessTokenManager = mock(AccessTokenManager.class);

        AnyUtils anyUtils = mock(AnyUtils.class);
        AnyUtilsFactory anyUtilsFactory = mock(AnyUtilsFactory.class);
        when(anyUtilsFactory.getInstance(AnyTypeKind.USER)).thenReturn(anyUtils);
        when(anyUtils.anyTypeKind()).thenReturn(AnyTypeKind.USER);
        doReturn(anyDAO).when(anyUtils).dao();

        PullTask pullTask = mock(PullTask.class);
        when(pullTask.getResource()).thenReturn(mock(ExternalResource.class));
        ProvisioningProfile<PullTask, InboundActions> profile = new ProvisioningProfile<>(
                mock(Connector.class),
                TaskType.PULL,
                pullTask,
                ConflictResolutionAction.IGNORE,
                List.of(),
                "executor",
                false);

        handler = new DefaultUserPullResultHandler();
        handler.userDAO = userDAO;
        handler.groupDAO = groupDAO;
        handler.inboundMatcher = inboundMatcher;
        handler.anyTypeDAO = anyTypeDAO;
        handler.accessTokenManager = accessTokenManager;
        handler.anyUtilsFactory = anyUtilsFactory;
        handler.setProfile(profile);
    }

    @AfterEach
    void clearAuthContext() {
        SecurityContextHolder.clearContext();
    }

    private AnyType anyType(final AnyTypeKind kind) {
        AnyType anyType = mock(AnyType.class);
        when(anyType.getKind()).thenReturn(kind);
        return anyType;
    }

    private User entity(final String key, final AnyType anyType) {
        User user = mock(User.class);
        when(user.getKey()).thenReturn(key);
        when(user.getType()).thenReturn(anyType);
        return user;
    }

    @Test
    void unauthorizedUserManagerPreventsUpdate() {
        AnyType userType = anyType(AnyTypeKind.USER);
        User user = entity("userKey", userType);
        doReturn(Optional.of(user)).when(anyDAO).findById("userKey");

        User manager = mock(User.class);
        when(manager.getKey()).thenReturn("managerKey");
        when(manager.getUsername()).thenReturn("manager");
        Realm managerRealm = realm("/odd");
        when(manager.getRealm()).thenReturn(managerRealm);
        doReturn(Optional.of(manager)).when(userDAO).findById("managerKey");
        when(userDAO.findAllGroupKeys(manager)).thenReturn(List.of());

        when(anyTypeDAO.getUser()).thenReturn(userType);
        when(inboundMatcher.match(any(), eq("remoteManager"), any(), any())).
                thenReturn(Optional.of(new InboundMatch(MatchType.ANY, manager)));

        doThrow(new DelegatedAdministrationException("/odd", "USER", "managerKey")).
                when(userDAO).securityChecks(anySet(), eq("managerKey"), any(), any());

        authenticate(IdRepoEntitlement.USER_UPDATE, "/even");

        handler.uManagers.put(
                "userKey",
                new AbstractPullResultHandler.PendingManager(Optional.of("remoteManager"), AnyEntitlement.UPDATE));

        assertThrows(DelegatedAdministrationException.class, () -> handler.setManagers());
        verify(anyDAO, never()).save(any());
    }

    @Test
    void authorizedUserManagerIsApplied() {
        AnyType userType = anyType(AnyTypeKind.USER);
        User user = entity("userKey", userType);
        doReturn(Optional.of(user)).when(anyDAO).findById("userKey");

        User manager = mock(User.class);
        when(manager.getKey()).thenReturn("managerKey");
        when(manager.getUsername()).thenReturn("manager");
        Realm managerRealm = realm("/even");
        when(manager.getRealm()).thenReturn(managerRealm);
        when(user.getuManager()).thenReturn(manager);
        doReturn(Optional.of(manager)).when(userDAO).findById("managerKey");
        when(userDAO.findAllGroupKeys(manager)).thenReturn(List.of());

        when(anyTypeDAO.getUser()).thenReturn(userType);
        when(inboundMatcher.match(any(), eq("remoteManager"), any(), any())).
                thenReturn(Optional.of(new InboundMatch(MatchType.ANY, manager)));

        authenticate(IdRepoEntitlement.USER_CREATE, "/even");

        handler.uManagers.put(
                "userKey",
                new AbstractPullResultHandler.PendingManager(Optional.of("remoteManager"), AnyEntitlement.CREATE));

        handler.setManagers();

        verify(userDAO).securityChecks(
                eq(Set.of("/even")),
                eq("managerKey"),
                eq("/even"),
                eq(List.of()));
        verify(user).setuManager(manager);
        verify(anyDAO).save(user);
    }

    @Test
    void unauthorizedGroupManagerPreventsUpdate() {
        AnyType userType = anyType(AnyTypeKind.USER);
        User user = entity("userKey", userType);
        doReturn(Optional.of(user)).when(anyDAO).findById("userKey");

        AnyType groupType = anyType(AnyTypeKind.GROUP);
        Group group = mock(Group.class);
        when(group.getKey()).thenReturn("groupKey");
        when(anyTypeDAO.getGroup()).thenReturn(groupType);
        when(inboundMatcher.match(any(), eq("remoteGroup"), any(), any())).
                thenReturn(Optional.of(new InboundMatch(MatchType.ANY, group)));

        doThrow(new DelegatedAdministrationException("/odd", "GROUP", "groupKey")).
                when(groupDAO).securityChecksForMemberships(anySet(), eq(Set.of("groupKey")));

        authenticate(IdRepoEntitlement.USER_UPDATE, "/even");

        handler.gManagers.put(
                "userKey",
                new AbstractPullResultHandler.PendingManager(Optional.of("remoteGroup"), AnyEntitlement.UPDATE));

        assertThrows(DelegatedAdministrationException.class, () -> handler.setManagers());
        verify(anyDAO, never()).save(any());
    }

    @Test
    void managerRemovalDoesNotRequireManagerCheck() {
        AnyType userType = anyType(AnyTypeKind.USER);
        User user = entity("userKey", userType);
        doReturn(Optional.of(user)).when(anyDAO).findById("userKey");

        handler.uManagers.put(
                "userKey",
                new AbstractPullResultHandler.PendingManager(Optional.empty(), AnyEntitlement.UPDATE));

        handler.setManagers();

        verify(userDAO, never()).securityChecks(any(), any(), any(), any());
        verify(user).setuManager(null);
        verify(anyDAO).save(user);
    }
}
