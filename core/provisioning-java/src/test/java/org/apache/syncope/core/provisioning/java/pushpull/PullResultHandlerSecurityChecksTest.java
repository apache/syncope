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

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.to.MembershipTO;
import org.apache.syncope.common.lib.types.AnyEntitlement;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.AnyType;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.identityconnectors.framework.common.objects.SyncDelta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class PullResultHandlerSecurityChecksTest {

    private static Realm realm(final String fullPath) {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(fullPath);
        return realm;
    }

    private static void authenticate(final String entitlement, final String realm) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "user",
                        "password",
                        List.of(new SyncopeGrantedAuthority(entitlement, realm))));
    }

    private UserDAO userDAO;

    private DefaultUserPullResultHandler handler;

    @BeforeEach
    void setUp() {
        userDAO = mock(UserDAO.class);
        handler = new DefaultUserPullResultHandler();
        handler.userDAO = userDAO;
    }

    @AfterEach
    void clearAuthContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void updateChecksUseEffectiveRealmsAndGroups() {
        User user = mock(User.class);
        AnyType anyType = mock(AnyType.class);
        when(anyType.getKind()).thenReturn(AnyTypeKind.USER);
        when(user.getType()).thenReturn(anyType);
        when(user.getKey()).thenReturn("userKey");
        Realm realm = realm("/even/two");
        when(user.getRealm()).thenReturn(realm);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("groupKey"));

        authenticate(IdRepoEntitlement.USER_UPDATE, "/even");

        handler.securityChecks(user, AnyEntitlement.UPDATE);

        verify(userDAO).securityChecks(Set.of("/even/two"), "userKey", "/even/two", List.of("groupKey"));
    }

    @Test
    void createChecksUseMembershipGroups() {
        UserCR userCR = new UserCR();
        userCR.setRealm("/even");
        userCR.getMemberships().add(new MembershipTO.Builder("groupKey").build());

        authenticate(IdRepoEntitlement.USER_CREATE, "/even");

        handler.securityChecks(userCR, AnyTypeKind.USER, AnyTypeKind.USER.name());

        verify(userDAO).securityChecks(Set.of("/even"), null, "/even", Set.of("groupKey"));
    }

    @Test
    void delegatedAdministrationIsNotMaskedByInboundActions() {
        DelegatedAdministrationException denial =
                new DelegatedAdministrationException("/odd", "USER", "userKey");

        DelegatedAdministrationException thrown = assertThrows(
                DelegatedAdministrationException.class,
                () -> handler.throwIgnoreProvisionException(mock(SyncDelta.class), denial));
        assertSame(denial, thrown);
    }

    @Test
    void realmChecksUseRealmEntitlement() {
        DefaultRealmPullResultHandler realmHandler = new DefaultRealmPullResultHandler();

        authenticate(IdRepoEntitlement.REALM_UPDATE, "/even");
        assertThrows(
                DelegatedAdministrationException.class,
                () -> realmHandler.securityChecks(IdRepoEntitlement.REALM_UPDATE, "/odd"));
    }
}
