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

import dev.samstevens.totp.code.CodeVerifier;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.security.auth.login.AccountNotFoundException;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.commons.lang3.mutable.Mutable;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableObject;
import org.apache.syncope.common.keymaster.client.api.ConfParamOps;
import org.apache.syncope.common.keymaster.client.api.StandardConfParams;
import org.apache.syncope.common.keymaster.client.api.model.Domain;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.to.Provision;
import org.apache.syncope.common.lib.types.AnyEntitlement;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.CipherAlgorithm;
import org.apache.syncope.common.lib.types.EntitlementsHolder;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.Mfa;
import org.apache.syncope.common.lib.types.OpEvent;
import org.apache.syncope.core.persistence.api.EncryptorManager;
import org.apache.syncope.core.persistence.api.dao.AccessTokenDAO;
import org.apache.syncope.core.persistence.api.dao.AnySearchDAO;
import org.apache.syncope.core.persistence.api.dao.DelegationDAO;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.RealmSearchDAO;
import org.apache.syncope.core.persistence.api.dao.RoleDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.dao.search.AttrCond;
import org.apache.syncope.core.persistence.api.dao.search.SearchCond;
import org.apache.syncope.core.persistence.api.entity.AccessToken;
import org.apache.syncope.core.persistence.api.entity.Delegation;
import org.apache.syncope.core.persistence.api.entity.ExternalResource;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.Role;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.persistence.api.utils.RealmUtils;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.ConnectorManager;
import org.apache.syncope.core.provisioning.api.MappingManager;
import org.identityconnectors.framework.common.objects.Uid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.session.SessionAuthenticationException;
import org.springframework.transaction.annotation.Transactional;

/**
 * Domain-sensible (via {@code @Transactional}) access to authentication / authorization data.
 *
 * @see JWTAuthenticationFilter
 * @see UsernamePasswordAuthenticationProvider
 * @see SyncopeAuthenticationDetails
 */
public class AuthDataAccessor {

    public record UsernamePasswordAuthResult(
            User user,
            boolean passwordVerified,
            Boolean otpVerified,
            String delegationKey,
            Set<SyncopeGrantedAuthority> authorities) {

        public boolean isSuccess() {
            return passwordVerified && BooleanUtils.isNotFalse(otpVerified);
        }
    }

    public record JWTAuthResult(String username, Set<SyncopeGrantedAuthority> authorities) {

    }

    protected static final Logger LOG = LoggerFactory.getLogger(AuthDataAccessor.class);

    protected static final Set<SyncopeGrantedAuthority> ANONYMOUS_AUTHORITIES =
            Set.of(new SyncopeGrantedAuthority(IdRepoEntitlement.ANONYMOUS));

    protected static final Set<SyncopeGrantedAuthority> MUST_CHANGE_PASSWORD_AUTHORITIES =
            Set.of(new SyncopeGrantedAuthority(IdRepoEntitlement.MUST_CHANGE_PASSWORD));

    protected static final Set<SyncopeGrantedAuthority> MFA_ENROLL_AUTHORITIES =
            Set.of(new SyncopeGrantedAuthority(IdRepoEntitlement.MFA_ENROLL));

    protected static final Set<String> ROLE_ENTITLEMENTS_TO_BE_EXCLUDED = Set.of(IdRepoEntitlement.KEYMASTER);

    protected static final Set<String> BASE_MANAGER_ENTITLEMENTS = Set.of(
            IdRepoEntitlement.ANYTYPE_READ,
            IdRepoEntitlement.ANYTYPE_LIST,
            IdRepoEntitlement.ANYTYPECLASS_READ,
            IdRepoEntitlement.ANYTYPECLASS_LIST,
            IdRepoEntitlement.RELATIONSHIPTYPE_LIST,
            IdRepoEntitlement.REALM_SEARCH);

    protected static final Set<String> USER_MANAGER_ENTITLEMENTS = Set.of(
            IdRepoEntitlement.USER_READ,
            IdRepoEntitlement.USER_UPDATE,
            IdRepoEntitlement.USER_DELETE,
            IdRepoEntitlement.USER_SEARCH);

    protected static final Set<String> GROUP_MANAGER_ENTITLEMENTS = Set.of(
            IdRepoEntitlement.GROUP_READ,
            IdRepoEntitlement.GROUP_UPDATE,
            IdRepoEntitlement.GROUP_DELETE,
            IdRepoEntitlement.GROUP_SEARCH);

    protected static final Function<String, Set<String>> ANYOBJECT_MANAGER_ENTITLEMENTS = anyType -> {
        Set<String> entitlements = new HashSet<>();
        for (AnyEntitlement anyEntitlement : AnyEntitlement.values()) {
            if (AnyEntitlement.CREATE != anyEntitlement) {
                entitlements.add(anyEntitlement.getFor(anyType));
            }
        }
        return entitlements;
    };

    protected static Set<SyncopeGrantedAuthority> getAdminAuthorities() {
        return EntitlementsHolder.getInstance().getValues().stream().
                map(entitlement -> new SyncopeGrantedAuthority(entitlement, SyncopeConstants.ROOT_REALM)).
                collect(Collectors.toSet());
    }

    protected static Set<SyncopeGrantedAuthority> buildAuthorities(final Map<String, Set<String>> entForRealms) {
        Set<SyncopeGrantedAuthority> authorities = new HashSet<>();

        entForRealms.forEach((entitlement, realms) -> {
            RealmUtils.NormalizedRealms normalized = RealmUtils.NormalizedRealms.of(realms);

            SyncopeGrantedAuthority authority = new SyncopeGrantedAuthority(entitlement);
            authority.addRealms(normalized.realms());
            authority.addRealms(normalized.managerRealms());
            authorities.add(authority);
        });

        return authorities;
    }

    protected static void populateEntForRealms(
            final Map<String, Set<String>> entForRealms,
            final String entitlement,
            final Collection<String> toAdd) {

        Set<String> realms = Optional.ofNullable(entForRealms.get(entitlement)).orElseGet(() -> {
            Set<String> r = new HashSet<>();
            entForRealms.put(entitlement, r);
            return r;
        });

        realms.addAll(toAdd);
    }

    protected static Set<SyncopeGrantedAuthority> getDelegatedAuthorities(
            final Delegation delegation, final User delegating) {

        Map<String, Set<String>> entForRealms = new HashMap<>();

        // Roles can be removed from the delegating user after the delegation has been saved:
        // only roles currently assigned to the delegating user can still be exercised.
        List<? extends Role> delegatingRoles = delegating.getRoles();
        delegation.getRoles().stream().filter(delegatingRoles::contains).forEach(role -> role.getEntitlements().
                stream().filter(entitlement -> !ROLE_ENTITLEMENTS_TO_BE_EXCLUDED.contains(entitlement)).
                forEach(entitlement -> populateEntForRealms(
                        entForRealms, entitlement, role.getRealms().stream().map(Realm::getFullPath).toList())));

        return buildAuthorities(entForRealms);
    }

    protected final SecurityProperties securityProperties;

    protected final EncryptorManager encryptorManager;

    protected final CodeVerifier totpCodeVerifier;

    protected final RealmSearchDAO realmSearchDAO;

    protected final UserDAO userDAO;

    protected final GroupDAO groupDAO;

    protected final AnySearchDAO anySearchDAO;

    protected final AccessTokenDAO accessTokenDAO;

    protected final ConfParamOps confParamOps;

    protected final RoleDAO roleDAO;

    protected final DelegationDAO delegationDAO;

    protected final ExternalResourceDAO resourceDAO;

    protected final ConnectorManager connectorManager;

    protected final AuditManager auditManager;

    protected final MappingManager mappingManager;

    protected final DefaultCredentialChecker credentialChecker;

    private final List<JWTSSOProvider> jwtSSOProviders;

    public AuthDataAccessor(
            final SecurityProperties securityProperties,
            final EncryptorManager encryptorManager,
            final CodeVerifier totpCodeVerifier,
            final RealmSearchDAO realmSearchDAO,
            final UserDAO userDAO,
            final GroupDAO groupDAO,
            final AnySearchDAO anySearchDAO,
            final AccessTokenDAO accessTokenDAO,
            final ConfParamOps confParamOps,
            final RoleDAO roleDAO,
            final DelegationDAO delegationDAO,
            final ExternalResourceDAO resourceDAO,
            final ConnectorManager connectorManager,
            final AuditManager auditManager,
            final MappingManager mappingManager,
            final DefaultCredentialChecker credentialChecker,
            final List<JWTSSOProvider> jwtSSOProviders) {

        this.securityProperties = securityProperties;
        this.encryptorManager = encryptorManager;
        this.totpCodeVerifier = totpCodeVerifier;
        this.realmSearchDAO = realmSearchDAO;
        this.userDAO = userDAO;
        this.groupDAO = groupDAO;
        this.anySearchDAO = anySearchDAO;
        this.accessTokenDAO = accessTokenDAO;
        this.confParamOps = confParamOps;
        this.roleDAO = roleDAO;
        this.delegationDAO = delegationDAO;
        this.resourceDAO = resourceDAO;
        this.connectorManager = connectorManager;
        this.auditManager = auditManager;
        this.mappingManager = mappingManager;
        this.credentialChecker = credentialChecker;
        this.jwtSSOProviders = jwtSSOProviders;
    }

    public JWTSSOProvider getJWTSSOProvider(final String issuer) {
        if (issuer == null) {
            throw new AuthenticationCredentialsNotFoundException("A null issuer is not permitted");
        }

        return jwtSSOProviders.stream().filter(provider -> issuer.equals(provider.getIssuer())).findFirst().
                orElseThrow(() -> new AuthenticationCredentialsNotFoundException(
                        "Could not find any registered JWTSSOProvider for issuer " + issuer));
    }

    protected String getDelegationKey(
            final String domain, final SyncopeAuthenticationDetails details, final String delegatedKey) {
        if (details.getDelegatedBy() == null) {
            return null;
        }

        String delegatingKey = SyncopeConstants.UUID_PATTERN.matcher(details.getDelegatedBy()).matches()
                ? details.getDelegatedBy()
                : userDAO.findKey(details.getDelegatedBy()).orElse(null);
        if (delegatingKey == null) {
            throw new SessionAuthenticationException(
                    "Delegating user " + details.getDelegatedBy() + " cannot be found");
        }

        String delegationKey = delegationDAO.findValidFor(delegatingKey, delegatedKey, OffsetDateTime.now()).
                orElseThrow(() -> new SessionAuthenticationException(
                        "Delegation by " + delegatingKey + " was requested but none found"));

        // A suspended delegating user must not be able to grant authorities through an existing delegation.
        User delegating = userDAO.findById(delegatingKey).
                orElseThrow(() -> new SessionAuthenticationException(
                        "Delegating user " + delegatingKey + " cannot be found"));
        if (BooleanUtils.isTrue(delegating.isSuspended())) {
            throw new DisabledException("Delegating user " + delegating.getUsername() + " is suspended");
        }

        String[] authStatuses = confParamOps.get(
                domain, StandardConfParams.AUTHENTICATION_STATUSES, new String[] {}, String[].class);
        if (!ArrayUtils.contains(authStatuses, delegating.getStatus())) {
            throw new DisabledException(
                    "Delegating user " + delegating.getUsername() + " not allowed to authenticate");
        }

        LOG.debug("Delegation request: delegating:{}, delegated:{}", delegatingKey, delegatedKey);

        return delegationKey;
    }

    protected UsernamePasswordAuthResult authenticateAnonymous(final Authentication authentication) {
        credentialChecker.checkIsDefaultAnonymousKeyInUse();

        boolean passwordVerified = authentication.getCredentials().toString().equals(
                securityProperties.getAnonymousKey());

        return new UsernamePasswordAuthResult(null, passwordVerified, null, null, ANONYMOUS_AUTHORITIES);
    }

    protected UsernamePasswordAuthResult doAuthenticateAdmin(
            final String domainKey,
            final boolean mfaEnabled,
            final String password,
            final String otp,
            final CipherAlgorithm cipherAlgorithm,
            final String encoded,
            final String mfaSecret) {

        boolean passwordVerified = encryptorManager.getInstance().verify(password, cipherAlgorithm, encoded);

        Boolean otpVerified = null;
        Set<SyncopeGrantedAuthority> authorities = Set.of();
        if (passwordVerified && mfaEnabled) {
            if (mfaSecret == null) {
                authorities = MFA_ENROLL_AUTHORITIES;
            } else {
                try {
                    otpVerified = totpCodeVerifier.isValidCode(
                            encryptorManager.getInstance().decode(mfaSecret, CipherAlgorithm.AES),
                            otp);
                } catch (Exception e) {
                    throw new BadCredentialsException("Could not decode admin MFA secret for " + domainKey, e);
                }
            }
        }
        if (passwordVerified && BooleanUtils.isNotFalse(otpVerified) && authorities.isEmpty()) {
            authorities = getAdminAuthorities();
        }

        return new UsernamePasswordAuthResult(null, passwordVerified, otpVerified, null, authorities);
    }

    protected UsernamePasswordAuthResult authenticateAdmin(
            final Optional<Domain> domain,
            final Authentication authentication,
            final boolean mfaEnabled) {

        String password;
        Mutable<String> otp = new MutableObject<>();
        if (mfaEnabled) {
            String credentials = authentication.getCredentials().toString();
            password = StringUtils.substringBeforeLast(credentials, ":");
            otp.setValue(StringUtils.substringAfterLast(credentials, ":"));
        } else {
            password = authentication.getCredentials().toString();
        }

        return domain.map(d -> doAuthenticateAdmin(
                d.getKey(),
                mfaEnabled,
                password,
                otp.get(),
                d.getAdminCipherAlgorithm(),
                d.getAdminPassword(),
                d.getAdminMfaSecret())).
                orElseGet(() -> {
                    credentialChecker.checkIsDefaultAdminPasswordInUse();

                    return doAuthenticateAdmin(
                            SyncopeConstants.MASTER_DOMAIN,
                            mfaEnabled,
                            password,
                            otp.get(),
                            securityProperties.getAdminPasswordAlgorithm(),
                            securityProperties.getAdminPassword(),
                            securityProperties.getAdminMfaSecret());
                });
    }

    protected Set<ExternalResource> getPassthroughResources(final User user) {
        Set<ExternalResource> result = new HashSet<>();

        // 1. look for assigned resources, pick the ones whose account policy has authentication resources
        userDAO.findAllResources(user).stream().
                filter(r -> r.getAccountPolicy() != null).forEach(resource -> {

            if (result.isEmpty()) {
                result.addAll(resourceDAO.findByPolicy(resource.getAccountPolicy()));
            } else {
                result.retainAll(resourceDAO.findByPolicy(resource.getAccountPolicy()));
            }
        });

        // 2. look for realms, pick the ones whose account policy has authentication resources
        realmSearchDAO.findAncestors(user.getRealm()).stream().
                filter(r -> r.getAccountPolicy() != null).forEach(realm -> {

            if (result.isEmpty()) {
                result.addAll(resourceDAO.findByPolicy(realm.getAccountPolicy()));
            } else {
                result.retainAll(resourceDAO.findByPolicy(realm.getAccountPolicy()));
            }
        });

        return result;
    }

    protected UsernamePasswordAuthResult authenticateUser(
            final String domain,
            final Authentication authentication,
            final boolean mfaEnabled,
            final User user) {

        if (BooleanUtils.isTrue(user.isSuspended())) {
            throw new DisabledException("User " + user.getUsername() + " is suspended");
        }

        String[] authStatuses = confParamOps.get(
                domain, StandardConfParams.AUTHENTICATION_STATUSES, new String[] {}, String[].class);
        if (!ArrayUtils.contains(authStatuses, user.getStatus())) {
            throw new DisabledException("User " + user.getUsername() + " not allowed to authenticate");
        }

        String password;
        Mutable<String> otp = new MutableObject<>();
        if (mfaEnabled) {
            String credentials = authentication.getCredentials().toString();
            password = StringUtils.substringBeforeLast(credentials, ":");
            otp.setValue(StringUtils.substringAfterLast(credentials, ":"));
        } else {
            password = authentication.getCredentials().toString();
        }

        boolean passwordVerified = encryptorManager.getInstance().
                verify(password, user.getCipherAlgorithm(), user.getPassword());
        LOG.debug("{} authentication on internal storage: {}", user.getUsername(), passwordVerified);

        for (Iterator<? extends ExternalResource> itor = getPassthroughResources(user).iterator();
                itor.hasNext() && !passwordVerified;) {

            ExternalResource resource = itor.next();
            String connObjectKey = null;
            try {
                Provision provision = resource.getProvisionByAnyType(AnyTypeKind.USER.name()).
                        orElseThrow(() -> new AccountNotFoundException(
                                "Unable to locate provision for user type " + AnyTypeKind.USER.name()));
                connObjectKey = mappingManager.getConnObjectKeyValue(user, resource, provision).
                        orElseThrow(() -> new AccountNotFoundException(
                                "Unable to locate conn object key value for " + AnyTypeKind.USER.name()));
                Uid uid = connectorManager.getConnector(resource).authenticate(connObjectKey, password, null);
                if (uid != null) {
                    passwordVerified = true;
                }
            } catch (Exception e) {
                LOG.debug("Could not authenticate {} on {}", user.getUsername(), resource.getKey(), e);
            }

            LOG.debug("{} authentication on {} as {}: {}",
                    user.getUsername(), resource.getKey(), connObjectKey, passwordVerified);
        }

        Boolean otpVerified = null;
        boolean userModified = false;
        Set<SyncopeGrantedAuthority> authorities = Set.of();
        if (passwordVerified && mfaEnabled) {
            if (user.getMfa() == null) {
                authorities = MFA_ENROLL_AUTHORITIES;
            } else {
                if (NumberUtils.isDigits(otp.get())) {
                    otpVerified = totpCodeVerifier.isValidCode(user.getMfa().secret(), otp.get());
                    LOG.debug("{} MFA validation with TOTP: {}", user.getUsername(), otpVerified);
                } else {
                    Mfa mfa = user.getMfa();
                    if (mfa.recoveryCodes().remove(otp.get())) {
                        user.setMfa(mfa);
                        userModified = true;

                        otpVerified = true;
                    } else {
                        otpVerified = false;
                    }
                    LOG.debug("{} MFA validation with recovery code: {}", user.getUsername(), otpVerified);
                }
            }
        }

        String delegationKey = null;
        if (passwordVerified && BooleanUtils.isNotFalse(otpVerified)) {
            delegationKey = getDelegationKey(
                    domain,
                    SyncopeAuthenticationDetails.class.cast(authentication.getDetails()),
                    user.getKey());

            if (authorities.isEmpty()) {
                authorities = getUserAuthorities(user);
            }

            if (confParamOps.get(domain, StandardConfParams.LOG_LAST_LOGIN_DATE, true, boolean.class)) {
                user.setLastLoginDate(OffsetDateTime.now());
                userModified = true;
            }

            if (user.getFailedLogins() != 0) {
                user.setFailedLogins(0);
                userModified = true;
            }
        } else {
            user.setFailedLogins(user.getFailedLogins() + 1);
            userModified = true;
        }

        return new UsernamePasswordAuthResult(
                userModified ? userDAO.save(user) : user,
                passwordVerified,
                otpVerified,
                delegationKey,
                authorities);
    }

    /**
     * Attempts to authenticate the given credentials against internal storage and pass-through resources (if
     * configured): the first succeeding causes global success.
     *
     * @param domain domain
     * @param authentication given credentials
     * @return authentication result
     */
    @Transactional(noRollbackFor = DisabledException.class)
    public UsernamePasswordAuthResult authenticate(final Optional<Domain> domain, final Authentication authentication) {
        String domainKey = domain.map(Domain::getKey).orElse(SyncopeConstants.MASTER_DOMAIN);
        boolean mfaEnabled = confParamOps.get(domainKey, StandardConfParams.MFA_ENABLED, false, boolean.class);

        if (securityProperties.getAnonymousUser().equals(authentication.getName())) {
            return authenticateAnonymous(authentication);
        }
        if (securityProperties.getAdminUser().equals(authentication.getName())) {
            return authenticateAdmin(domain, authentication, mfaEnabled);
        }

        User user = null;

        String[] authAttrValues = confParamOps.get(
                domainKey, StandardConfParams.AUTHENTICATION_ATTRIBUTES, new String[] { "username" }, String[].class);
        for (int i = 0; user == null && i < authAttrValues.length; i++) {
            if ("username".equals(authAttrValues[i])) {
                user = userDAO.findByUsername(authentication.getName()).orElse(null);
            } else {
                AttrCond attrCond = new AttrCond(AttrCond.Type.EQ);
                attrCond.setSchema(authAttrValues[i]);
                attrCond.setExpression(authentication.getName());
                try {
                    List<User> users = anySearchDAO.search(SearchCond.of(attrCond), AnyTypeKind.USER);
                    if (users.size() == 1) {
                        user = users.getFirst();
                    } else {
                        LOG.warn("Search condition {} does not uniquely match a user", attrCond);
                    }
                } catch (IllegalArgumentException e) {
                    LOG.error("While searching user for authentication via {}", attrCond, e);
                }
            }
        }

        if (user == null) {
            throw new UsernameNotFoundException(authentication.getName());
        }

        return authenticateUser(domainKey, authentication, mfaEnabled, user);
    }

    protected Set<SyncopeGrantedAuthority> getUserAuthorities(final User user) {
        if (BooleanUtils.isTrue(user.isMustChangePassword())) {
            return MUST_CHANGE_PASSWORD_AUTHORITIES;
        }

        Map<String, Set<String>> entForRealms = new HashMap<>();

        // Give role entitlements
        userDAO.findAllRoles(user).forEach(role -> role.getEntitlements().
                stream().filter(e -> !ROLE_ENTITLEMENTS_TO_BE_EXCLUDED.contains(e)).
                forEach(e -> populateEntForRealms(
                        entForRealms, e, role.getRealms().stream().map(Realm::getFullPath).toList())));

        // Give manager entitlements
        MutableBoolean manager = new MutableBoolean(false);
        userDAO.findManagedUsers(user.getKey()).forEach(managedUser -> {
            USER_MANAGER_ENTITLEMENTS.forEach(e -> populateEntForRealms(
                    entForRealms, e, Set.of(new RealmUtils.ManagerRealm(
                            managedUser.getRealm().getFullPath(),
                            AnyTypeKind.USER,
                            managedUser.getKey()).output())));
            manager.setTrue();
        });

        userDAO.findManagedGroups(user.getKey()).forEach(group -> {
            GROUP_MANAGER_ENTITLEMENTS.forEach(e -> populateEntForRealms(
                    entForRealms, e, Set.of(new RealmUtils.ManagerRealm(
                            group.getRealm().getFullPath(),
                            AnyTypeKind.GROUP,
                            group.getKey()).output())));
            manager.setTrue();
        });

        userDAO.findManagedAnyObjects(user.getKey()).forEach(anyObject -> {
            ANYOBJECT_MANAGER_ENTITLEMENTS.apply(anyObject.getType().getKey()).forEach(e -> populateEntForRealms(
                    entForRealms, e, Set.of(
                            new RealmUtils.ManagerRealm(
                                    anyObject.getRealm().getFullPath(),
                                    AnyTypeKind.ANY_OBJECT,
                                    anyObject.getKey()).output())));
            manager.setTrue();
        });

        if (manager.isTrue()) {
            BASE_MANAGER_ENTITLEMENTS.forEach(e -> populateEntForRealms(
                    entForRealms, e, SyncopeConstants.FULL_ADMIN_REALMS));
        }

        return buildAuthorities(entForRealms);
    }

    @Transactional
    public Set<SyncopeGrantedAuthority> getAuthorities(final String username, final String delegationKey) {
        Set<SyncopeGrantedAuthority> authorities;

        if (securityProperties.getAnonymousUser().equals(username)) {
            authorities = ANONYMOUS_AUTHORITIES;
        } else if (securityProperties.getAdminUser().equals(username)) {
            authorities = getAdminAuthorities();
        } else if (delegationKey != null) {
            Delegation delegation = delegationDAO.findById(delegationKey).
                    orElseThrow(() -> new UsernameNotFoundException(
                            "Could not find delegation " + delegationKey));

            // Resolve the delegating user from the database, as the one embedded in the cached delegation
            // might still expose roles which were removed in the meantime.
            User delegating = userDAO.findById(delegation.getDelegating().getKey()).
                    orElseThrow(() -> new UsernameNotFoundException(
                            "Could not find delegating user for delegation " + delegationKey));

            authorities = delegation.getRoles().isEmpty()
                    ? getUserAuthorities(delegating)
                    : getDelegatedAuthorities(delegation, delegating);
        } else {
            User user = userDAO.findByUsername(username).
                    orElseThrow(() -> new UsernameNotFoundException(
                            "Could not find any user with username " + username));

            authorities = getUserAuthorities(user);
        }

        return authorities;
    }

    @Transactional
    public JWTAuthResult authenticate(final JWTAuthentication authentication) {
        String username;
        Set<SyncopeGrantedAuthority> authorities;

        if (securityProperties.getAdminUser().equals(authentication.getClaims().getSubject())) {
            AccessToken accessToken = accessTokenDAO.findById(authentication.getClaims().getJWTID()).
                    orElseThrow(() -> new AuthenticationCredentialsNotFoundException(
                            "Could not find an Access Token for JWT " + authentication.getClaims().getJWTID()));
            if (!securityProperties.getAdminUser().equals(accessToken.getOwner())) {
                throw new AuthenticationCredentialsNotFoundException("Access Token owner does not match JWT subject");
            }

            username = securityProperties.getAdminUser();
            authorities = getAdminAuthorities();
        } else {
            JWTSSOProvider jwtSSOProvider = getJWTSSOProvider(authentication.getClaims().getIssuer());
            JWTSSOProvider.ResolvedClaims resolved = jwtSSOProvider.resolve(authentication.getClaims()).
                    orElseThrow(() -> new AuthenticationCredentialsNotFoundException(
                            "Could not find User " + authentication.getClaims().getSubject()
                            + " for JWT " + authentication.getClaims().getJWTID()));

            User user = resolved.user();
            String delegationKey = getDelegationKey(
                    authentication.getDetails().getDomain(), authentication.getDetails(), user.getKey());
            username = user.getUsername();
            authorities = resolved.authorities() == null
                    ? Set.of()
                    : delegationKey == null
                            ? resolved.authorities()
                            : getAuthorities(username, delegationKey);
            LOG.debug("JWT {} issued by {} resolved to User {} with authorities {}",
                    authentication.getClaims().getJWTID(),
                    authentication.getClaims().getIssuer(),
                    username + Optional.ofNullable(delegationKey).
                            map(d -> " [under delegation " + delegationKey + "]").orElse(StringUtils.EMPTY),
                    authorities);

            if (BooleanUtils.isTrue(user.isSuspended())) {
                throw new DisabledException("User " + username + " is suspended");
            }

            List<String> authStatuses = List.of(confParamOps.get(authentication.getDetails().getDomain(),
                    StandardConfParams.AUTHENTICATION_STATUSES, new String[] {}, String[].class));
            if (!authStatuses.contains(user.getStatus())) {
                throw new DisabledException("User " + username + " not allowed to authenticate");
            }

            if (BooleanUtils.isTrue(user.isMustChangePassword())) {
                LOG.debug("User {} must change password, resetting authorities", username);
                authorities = MUST_CHANGE_PASSWORD_AUTHORITIES;
            }
        }

        return new JWTAuthResult(username, authorities);
    }

    @Transactional
    public void removeExpired(final String tokenKey) {
        accessTokenDAO.deleteById(tokenKey);
    }

    @Transactional(readOnly = true)
    public void audit(
            final String domain,
            final String username,
            final String delegationKey,
            final OpEvent.Outcome outcome,
            final Object output,
            final Object... input) {

        auditManager.audit(
                domain,
                username + Optional.ofNullable(delegationKey).
                        map(d -> " [under delegation " + delegationKey + "]").orElse(StringUtils.EMPTY),
                OpEvent.CategoryType.LOGIC,
                OpEvent.AUTHENTICATION_CATEGORY,
                null,
                OpEvent.LOGIN_OP,
                outcome,
                null,
                output,
                input);
    }
}
