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
package org.apache.syncope.core.provisioning.java.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.syncope.common.lib.Attr;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.request.AttrPatch;
import org.apache.syncope.common.lib.request.LinkedAccountUR;
import org.apache.syncope.common.lib.request.MembershipUR;
import org.apache.syncope.common.lib.request.PasswordPatch;
import org.apache.syncope.common.lib.request.RelationshipUR;
import org.apache.syncope.common.lib.request.StringReplacePatchItem;
import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.common.lib.to.LinkedAccountTO;
import org.apache.syncope.common.lib.to.RelationshipTypeTO;
import org.apache.syncope.common.lib.to.TypeExtensionTO;
import org.apache.syncope.common.lib.types.AnyEntitlement;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.ResourceOperation;
import org.apache.syncope.core.persistence.api.EncryptorManager;
import org.apache.syncope.core.persistence.api.attrvalue.InvalidEntityException;
import org.apache.syncope.core.persistence.api.dao.RelationshipTypeDAO;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.RelationshipType;
import org.apache.syncope.core.persistence.api.entity.user.UMembership;
import org.apache.syncope.core.persistence.api.entity.user.URelationship;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.UserWorkflowResult;
import org.apache.syncope.core.provisioning.api.data.RelationshipTypeDataBinder;
import org.apache.syncope.core.provisioning.api.data.UserDataBinder;
import org.apache.syncope.core.provisioning.java.AbstractTest;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.apache.syncope.core.spring.security.SyncopeAuthenticationDetails;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class UserDataBinderTest extends AbstractTest {

    private static final String ROSSINI_KEY = "1417acbe-cbf6-4277-9372-e75e04f97000";

    private static final String VERDI_KEY = "74cd8ece-715a-44a4-a736-e17b46c4e7e6";

    private static final String RESOURCE_LDAP = "resource-ldap";

    @BeforeAll
    public static void setAuthContext() {
        List<GrantedAuthority> authorities = Stream.concat(
                IdRepoEntitlement.values().stream(),
                Stream.of(AnyEntitlement.READ.getFor("PRINTER"))).
                map(entitlement -> new SyncopeGrantedAuthority(entitlement, SyncopeConstants.ROOT_REALM)).
                collect(Collectors.toList());

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                new org.springframework.security.core.userdetails.User(
                        "admin", "FAKE_PASSWORD", authorities), "FAKE_PASSWORD", authorities);
        auth.setDetails(new SyncopeAuthenticationDetails(SyncopeConstants.MASTER_DOMAIN, null));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterAll
    public static void unsetAuthContext() {
        SecurityContextHolder.getContext().setAuthentication(null);
    }

    private static UserUR linkedAccountUpdate(
            final String userKey, final String connObjectKeyValue, final String username) {

        UserUR userUR = new UserUR.Builder(userKey).build();
        userUR.getLinkedAccounts().add(new LinkedAccountUR.Builder().
                linkedAccountTO(new LinkedAccountTO.Builder(RESOURCE_LDAP, connObjectKeyValue).
                        username(username).
                        build()).
                build());
        return userUR;
    }

    @Autowired
    private UserDataBinder binder;

    @Autowired
    private RelationshipTypeDataBinder relationshipTypeDataBinder;

    @Autowired
    private UserDAO userDAO;

    @Autowired
    private RelationshipTypeDAO relationshipTypeDAO;

    @Autowired
    private EncryptorManager encryptorManager;

    @Test
    public void updatePasswordNotOnSyncope() {
        UserUR userUR = new UserUR.Builder(ROSSINI_KEY).
                password(new PasswordPatch.Builder().
                        value("NotStoredPassword123!").
                        onSyncope(false).
                        resources("ws-target-resource-1", "ws-target-resource-2").
                        build()).
                build();

        UserWorkflowResult.PropagationInfo result =
                binder.update(userDAO.findById(ROSSINI_KEY).orElseThrow(), userUR);
        entityManager.flush();

        User actual = userDAO.findById(ROSSINI_KEY).orElseThrow();
        assertTrue(encryptorManager.getInstance().verify(
                "password", actual.getCipherAlgorithm(), actual.getPassword()));
        assertEquals(List.of("ws-target-resource-2"), userUR.getPassword().getResources());
        assertEquals(Set.of("ws-target-resource-2"), result.user().get(ResourceOperation.UPDATE));
    }

    @Test
    public void updatePasswordOnSyncopeUnassignedResourceNotPropagated() {
        UserUR userUR = new UserUR.Builder(ROSSINI_KEY).
                username(new StringReplacePatchItem.Builder().value("rossini2").build()).
                password(new PasswordPatch.Builder().
                        value("NewPassword123!").
                        onSyncope(true).
                        resources("ws-target-resource-1", "ws-target-resource-2").
                        build()).
                build();

        UserWorkflowResult.PropagationInfo result =
                binder.update(userDAO.findById(ROSSINI_KEY).orElseThrow(), userUR);
        entityManager.flush();

        User actual = userDAO.findById(ROSSINI_KEY).orElseThrow();
        assertEquals("rossini2", actual.getUsername());
        assertTrue(encryptorManager.getInstance().verify(
                "NewPassword123!", actual.getCipherAlgorithm(), actual.getPassword()));
        assertEquals(List.of("ws-target-resource-2"), userUR.getPassword().getResources());
        assertFalse(result.user().get(ResourceOperation.UPDATE).contains("ws-target-resource-1"));
        assertTrue(result.user().get(ResourceOperation.UPDATE).contains("ws-target-resource-2"));
    }

    @Test
    public void linkedAccountTakeoverRejectedForUnauthorizedCaller() {
        String connObjectKeyValue = "takeover-" + System.nanoTime();
        User verdi = userDAO.findById(VERDI_KEY).orElseThrow();
        binder.update(verdi, linkedAccountUpdate(VERDI_KEY, connObjectKeyValue, "verdiLinked"));

        User rossini = userDAO.findById(ROSSINI_KEY).orElseThrow();
        List<GrantedAuthority> authorities = List.of(
                new SyncopeGrantedAuthority(IdRepoEntitlement.USER_UPDATE, "/even"));

        assertThrows(DelegatedAdministrationException.class, () -> AuthContextUtils.callAs(
                SyncopeConstants.MASTER_DOMAIN,
                "rossini",
                authorities,
                () -> {
                    binder.update(rossini, linkedAccountUpdate(ROSSINI_KEY, connObjectKeyValue, "rossiniLinked"));
                    return null;
                }));
    }

    @Test
    public void linkedAccountTakeoverNotRejectedForOwnerRealmAdministrator() {
        String connObjectKeyValue = "takeover-admin-" + System.nanoTime();
        User rossini = userDAO.findById(ROSSINI_KEY).orElseThrow();
        binder.update(rossini, linkedAccountUpdate(ROSSINI_KEY, connObjectKeyValue, "rossiniLinked"));

        User verdi = userDAO.findById(VERDI_KEY).orElseThrow();
        List<GrantedAuthority> authorities = List.of(
                new SyncopeGrantedAuthority(IdRepoEntitlement.USER_UPDATE, "/even"));

        RuntimeException e = assertThrows(RuntimeException.class, () -> AuthContextUtils.callAs(
                SyncopeConstants.MASTER_DOMAIN,
                "verdi",
                authorities,
                () -> {
                    binder.update(verdi, linkedAccountUpdate(VERDI_KEY, connObjectKeyValue, "verdiLinked"));
                    return null;
                }));

        assertFalse(e instanceof DelegatedAdministrationException);
    }

    @Test
    public void linkedAccountSameOwnerUpdateAllowed() {
        String connObjectKeyValue = "same-owner-" + System.nanoTime();
        User rossini = userDAO.findById(ROSSINI_KEY).orElseThrow();
        binder.update(rossini, linkedAccountUpdate(ROSSINI_KEY, connObjectKeyValue, "rossiniLinked"));

        List<GrantedAuthority> authorities = List.of(
                new SyncopeGrantedAuthority(IdRepoEntitlement.USER_UPDATE, "/even"));

        User updated = AuthContextUtils.callAs(
                SyncopeConstants.MASTER_DOMAIN,
                "rossini",
                authorities,
                () -> {
                    binder.update(
                            userDAO.findById(ROSSINI_KEY).orElseThrow(),
                            linkedAccountUpdate(ROSSINI_KEY, connObjectKeyValue, "rossiniLinkedUpdated"));
                    return userDAO.findById(ROSSINI_KEY).orElseThrow();
                });

        assertEquals(
                "rossiniLinkedUpdated",
                updated.getLinkedAccount(RESOURCE_LDAP, connObjectKeyValue).orElseThrow().getUsername());
    }

    @Test
    public void membershipWithAttrNotAllowed() {
        UserUR userUR = new UserUR.Builder("1417acbe-cbf6-4277-9372-e75e04f97000").build();

        // add 'obscure' to user (no membership): works because 'obscure' is from 'other', default class for USER
        userUR.getPlainAttrs().
                add(new AttrPatch.Builder(new Attr.Builder("obscure").value("testvalue").build()).build());

        // add 'obscure' to user (via 'artDirector' membership): does not work because 'obscure' is from 'other'
        // but 'artDirector' defines no type extension
        userUR.getMemberships().add(new MembershipUR.Builder("ece66293-8f31-4a84-8e8d-23da36e70846").
                plainAttr(new Attr.Builder("obscure").value("testvalue2").build()).build());

        assertThrows(
                InvalidEntityException.class,
                () -> binder.update(userDAO.findById(userUR.getKey()).orElseThrow(), userUR));
    }

    @Test
    public void membershipWithAttr() {
        UserUR userUR = new UserUR.Builder("1417acbe-cbf6-4277-9372-e75e04f97000").build();

        // add 'obscure' (no membership): works because 'obscure' is from 'other', default class for USER
        userUR.getPlainAttrs().
                add(new AttrPatch.Builder(new Attr.Builder("obscure").value("testvalue").build()).build());

        // add 'obscure' (via 'additional' membership): that group defines type extension with classes 'other' and 'csv'
        userUR.getMemberships().add(new MembershipUR.Builder("034740a9-fa10-453b-af37-dc7897e98fb1").
                plainAttr(new Attr.Builder("obscure").value("testvalue2").build()).build());

        binder.update(userDAO.findById(userUR.getKey()).orElseThrow(), userUR);

        User user = userDAO.findById(userUR.getKey()).orElseThrow();
        UMembership newM = user.getMembership("034740a9-fa10-453b-af37-dc7897e98fb1").orElseThrow();
        assertEquals(1, user.getPlainAttrs(newM).size());

        assertNull(user.getPlainAttr("obscure").orElseThrow().getMembership());
        assertTrue(encryptorManager.getInstance().verify(
                "testvalue2",
                user.getCipherAlgorithm(),
                user.getPlainAttr("obscure", newM).orElseThrow().getValuesAsStrings().getFirst()));
    }

    @Test
    public void relationshipWithAttr() {
        // first add type extension to neighborhood
        RelationshipType relType = relationshipTypeDAO.findById("neighborhood").orElseThrow();
        RelationshipTypeTO relTypeTO = relationshipTypeDataBinder.getRelationshipTypeTO(relType);

        TypeExtensionTO typeExt = new TypeExtensionTO();
        typeExt.setAnyType(AnyTypeKind.USER.name());
        typeExt.getAuxClasses().add("other");
        relTypeTO.getTypeExtensions().add(typeExt);

        relationshipTypeDataBinder.update(relType, relTypeTO);
        relType = relationshipTypeDAO.save(relType);
        relTypeTO = relationshipTypeDataBinder.getRelationshipTypeTO(relType);
        assertEquals("other", relTypeTO.getTypeExtension(AnyTypeKind.USER.name()).get().getAuxClasses().getFirst());

        // then add relationship with attribute
        UserUR userUR = new UserUR.Builder("1417acbe-cbf6-4277-9372-e75e04f97000").
                relationship(new RelationshipUR.Builder("neighborhood").
                        otherEnd("8559d14d-58c2-46eb-a2d4-a7d35161e8f8").
                        plainAttr(new Attr.Builder("obscure").value("testvalue3").build()).
                        build()).
                build();

        binder.update(userDAO.findById(userUR.getKey()).orElseThrow(), userUR);

        User user = userDAO.findById(userUR.getKey()).orElseThrow();
        URelationship newR = user.getRelationship(relType, "8559d14d-58c2-46eb-a2d4-a7d35161e8f8").orElseThrow();
        assertEquals(1, user.getPlainAttrs(newR).size());

        assertTrue(encryptorManager.getInstance().verify(
                "testvalue3",
                user.getCipherAlgorithm(),
                user.getPlainAttr("obscure", newR).orElseThrow().getValuesAsStrings().getFirst()));
    }
}
