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
package org.apache.syncope.core.spring.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.lang.reflect.Constructor;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.syncope.common.keymaster.client.api.ConfParamOps;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.types.EntitlementsHolder;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.AccessTokenDAO;
import org.apache.syncope.core.persistence.api.dao.DelegationDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.AccessToken;
import org.apache.syncope.core.persistence.api.entity.Delegation;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.Role;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.spring.security.jws.AccessTokenJWSSigner;
import org.apache.syncope.core.spring.security.jws.AccessTokenJWSVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.DisabledException;

class AuthDataAccessorTest {

    private static final String LOW_PRIVILEGE_JTI = "low-privilege-users-valid-token-id";

    private static final String LOW_PRIVILEGE_USER = "low-priv-user";

    private SecurityProperties securityProperties;

    private AccessTokenDAO accessTokenDAO;

    private DelegationDAO delegationDAO;

    private UserDAO userDAO;

    private ConfParamOps confParamOps;

    private AuthDataAccessor authDataAccessor;

    @BeforeEach
    void setUp() throws Exception {
        securityProperties = new SecurityProperties();
        securityProperties.setJwtIssuer("ApacheSyncope");
        securityProperties.setJwsAlgorithm("HS512");
        securityProperties.setJwsKey(SecureRandomUtils.generateRandomLetters(64));
        securityProperties.setAdminUser("admin");
        securityProperties.setAnonymousUser("anonymous");

        EntitlementsHolder.getInstance().addAll(IdRepoEntitlement.values());

        AccessToken lowPrivilegeToken = mock(AccessToken.class);
        when(lowPrivilegeToken.getOwner()).thenReturn(LOW_PRIVILEGE_USER);
        accessTokenDAO = mock(AccessTokenDAO.class);
        doReturn(Optional.of(lowPrivilegeToken)).when(accessTokenDAO).findById(LOW_PRIVILEGE_JTI);

        Constructor<?> constructor = Arrays.stream(AuthDataAccessor.class.getConstructors()).
                findFirst().orElseThrow();
        Object[] arguments = Arrays.stream(constructor.getParameterTypes()).map(type -> {
            if (type == SecurityProperties.class) {
                return securityProperties;
            }
            if (type == AccessTokenDAO.class) {
                return accessTokenDAO;
            }
            if (type == DelegationDAO.class) {
                delegationDAO = mock(DelegationDAO.class);
                return delegationDAO;
            }
            if (type == UserDAO.class) {
                userDAO = mock(UserDAO.class);
                return userDAO;
            }
            if (type == ConfParamOps.class) {
                confParamOps = mock(ConfParamOps.class);
                return confParamOps;
            }
            if (type == List.class) {
                return List.of();
            }
            return mock(type);
        }).toArray();

        authDataAccessor = (AuthDataAccessor) constructor.newInstance(arguments);
    }

    private User user(final String username) {
        User user = mock(User.class);
        when(user.getUsername()).thenReturn(username);
        when(user.getKey()).thenReturn(username + "-key");
        when(user.getStatus()).thenReturn("active");
        return user;
    }

    @Test
    void lowPrivilegeTokenIdCanBeReboundToAdminWithDefaultSigningKey() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder().
                issuer(securityProperties.getJwtIssuer()).
                subject(securityProperties.getAdminUser()).
                jwtID(LOW_PRIVILEGE_JTI).
                issueTime(new Date()).
                notBeforeTime(new Date()).
                expirationTime(Date.from(OffsetDateTime.now().plusMinutes(10).toInstant())).
                build();
        SignedJWT forged = new SignedJWT(new JWSHeader(JWSAlgorithm.HS512), claims);
        forged.sign(new AccessTokenJWSSigner(JWSAlgorithm.HS512, securityProperties.getJwsKey()));

        assertTrue(forged.verify(new AccessTokenJWSVerifier(JWSAlgorithm.HS512, securityProperties.getJwsKey())));

        JWTAuthentication authentication = new JWTAuthentication(
                forged.getJWTClaimsSet(),
                new SyncopeAuthenticationDetails(SyncopeConstants.MASTER_DOMAIN, null));

        AuthenticationCredentialsNotFoundException ex = assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> authDataAccessor.authenticate(authentication));
        assertEquals("Access Token owner does not match JWT subject", ex.getMessage());
    }

    @Test
    void delegatedAuthoritiesFollowDelegatingRoles() {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(SyncopeConstants.ROOT_REALM);

        Role read = mock(Role.class);
        when(read.getEntitlements()).thenReturn(Set.of(IdRepoEntitlement.USER_READ));
        doReturn(List.of(realm)).when(read).getRealms();

        Role search = mock(Role.class);
        when(search.getEntitlements()).thenReturn(Set.of(IdRepoEntitlement.USER_SEARCH));
        doReturn(List.of(realm)).when(search).getRealms();

        User delegating = mock(User.class);
        Delegation delegation = mock(Delegation.class);
        doReturn(Set.of(read, search)).when(delegation).getRoles();

        // both roles are still assigned to the delegating user
        doReturn(List.of(read, search)).when(delegating).getRoles();
        assertEquals(
                Set.of(IdRepoEntitlement.USER_READ, IdRepoEntitlement.USER_SEARCH),
                AuthDataAccessor.getDelegatedAuthorities(delegation, delegating).stream().
                        map(SyncopeGrantedAuthority::getAuthority).collect(Collectors.toSet()));

        // USER_SEARCH was removed from the delegating user after the delegation was saved
        doReturn(List.of(read)).when(delegating).getRoles();
        assertEquals(
                Set.of(IdRepoEntitlement.USER_READ),
                AuthDataAccessor.getDelegatedAuthorities(delegation, delegating).stream().
                        map(SyncopeGrantedAuthority::getAuthority).collect(Collectors.toSet()));

        // no role left on the delegating user
        doReturn(List.of()).when(delegating).getRoles();
        assertTrue(AuthDataAccessor.getDelegatedAuthorities(delegation, delegating).isEmpty());
    }

    @Test
    void delegatedAuthoritiesUseCurrentDelegatingUser() {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(SyncopeConstants.ROOT_REALM);

        Role read = mock(Role.class);
        when(read.getEntitlements()).thenReturn(Set.of(IdRepoEntitlement.USER_READ));
        doReturn(List.of(realm)).when(read).getRealms();

        Role search = mock(Role.class);
        when(search.getEntitlements()).thenReturn(Set.of(IdRepoEntitlement.USER_SEARCH));
        doReturn(List.of(realm)).when(search).getRealms();

        User cachedDelegating = mock(User.class);
        User currentDelegating = mock(User.class);
        when(cachedDelegating.getKey()).thenReturn("delegating-key");

        Delegation delegation = mock(Delegation.class);
        when(delegation.getDelegating()).thenReturn(cachedDelegating);
        doReturn(Set.of()).when(delegation).getRoles();

        doReturn(Optional.of(delegation)).when(delegationDAO).findById("delegation-key");
        doReturn(Optional.of(currentDelegating)).when(userDAO).findById("delegating-key");
        when(userDAO.findAllRoles(currentDelegating)).thenReturn(List.of(read));
        when(userDAO.findAllRoles(cachedDelegating)).thenReturn(List.of(search));

        assertEquals(
                Set.of(IdRepoEntitlement.USER_READ),
                authDataAccessor.getAuthorities("delegated", "delegation-key").stream().
                        map(SyncopeGrantedAuthority::getAuthority).collect(Collectors.toSet()));
    }

    @Test
    void keymasterEntitlementIsOnlyGrantedToAdminUser() {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(SyncopeConstants.ROOT_REALM);

        Role role = mock(Role.class);
        when(role.getEntitlements()).thenReturn(
                Set.of(IdRepoEntitlement.KEYMASTER, IdRepoEntitlement.USER_READ));
        doReturn(List.of(realm)).when(role).getRealms();

        User user = user("mallory");
        when(userDAO.findAllRoles(user)).thenReturn(List.of(role));

        Set<String> userEntitlements = authDataAccessor.getUserAuthorities(user).stream().
                map(SyncopeGrantedAuthority::getAuthority).collect(Collectors.toSet());
        assertFalse(userEntitlements.contains(IdRepoEntitlement.KEYMASTER));
        assertTrue(userEntitlements.contains(IdRepoEntitlement.USER_READ));

        User delegating = mock(User.class);
        Delegation delegation = mock(Delegation.class);
        doReturn(Set.of(role)).when(delegation).getRoles();
        doReturn(List.of(role)).when(delegating).getRoles();

        Set<String> delegatedEntitlements = AuthDataAccessor.getDelegatedAuthorities(delegation, delegating).
                stream().map(SyncopeGrantedAuthority::getAuthority).collect(Collectors.toSet());
        assertFalse(delegatedEntitlements.contains(IdRepoEntitlement.KEYMASTER));
        assertTrue(delegatedEntitlements.contains(IdRepoEntitlement.USER_READ));

        Set<String> adminEntitlements = authDataAccessor.getAuthorities("admin", null).stream().
                map(SyncopeGrantedAuthority::getAuthority).collect(Collectors.toSet());
        assertTrue(adminEntitlements.contains(IdRepoEntitlement.KEYMASTER));
    }

    @Test
    void delegationToActiveUserIsAccepted() {
        doReturn(new String[] { "active" }).when(confParamOps).get(any(), any(), any(), any());

        User delegating = user("delegator");
        when(userDAO.findKey("delegator")).thenReturn(Optional.of("delegator-key"));
        doReturn(Optional.of(delegating)).when(userDAO).findById("delegator-key");
        when(delegationDAO.findValidFor(eq("delegator-key"), eq("delegated-key"), any())).
                thenReturn(Optional.of("delegation-key"));

        assertEquals(
                "delegation-key",
                authDataAccessor.getDelegationKey(
                        SyncopeConstants.MASTER_DOMAIN,
                        new SyncopeAuthenticationDetails(SyncopeConstants.MASTER_DOMAIN, "delegator"),
                        "delegated-key"));
    }

    @Test
    void delegationToSuspendedUserIsRejected() {
        doReturn(new String[] { "active" }).when(confParamOps).get(any(), any(), any(), any());

        User delegating = user("delegator");
        when(delegating.isSuspended()).thenReturn(true);
        when(userDAO.findKey("delegator")).thenReturn(Optional.of("delegator-key"));
        doReturn(Optional.of(delegating)).when(userDAO).findById("delegator-key");
        when(delegationDAO.findValidFor(eq("delegator-key"), eq("delegated-key"), any())).
                thenReturn(Optional.of("delegation-key"));

        DisabledException ex = assertThrows(
                DisabledException.class,
                () -> authDataAccessor.getDelegationKey(
                        SyncopeConstants.MASTER_DOMAIN,
                        new SyncopeAuthenticationDetails(SyncopeConstants.MASTER_DOMAIN, "delegator"),
                        "delegated-key"));
        assertEquals("Delegating user delegator is suspended", ex.getMessage());
    }

    @Test
    void delegationToUserWithDisallowedStatusIsRejected() {
        doReturn(new String[] { "active" }).when(confParamOps).get(any(), any(), any(), any());

        User delegating = user("delegator");
        when(delegating.getStatus()).thenReturn("suspended");
        when(userDAO.findKey("delegator")).thenReturn(Optional.of("delegator-key"));
        doReturn(Optional.of(delegating)).when(userDAO).findById("delegator-key");
        when(delegationDAO.findValidFor(eq("delegator-key"), eq("delegated-key"), any())).
                thenReturn(Optional.of("delegation-key"));

        DisabledException ex = assertThrows(
                DisabledException.class,
                () -> authDataAccessor.getDelegationKey(
                        SyncopeConstants.MASTER_DOMAIN,
                        new SyncopeAuthenticationDetails(SyncopeConstants.MASTER_DOMAIN, "delegator"),
                        "delegated-key"));
        assertEquals("Delegating user delegator not allowed to authenticate", ex.getMessage());
    }
}
