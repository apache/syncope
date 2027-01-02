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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.syncope.common.lib.SyncopeClientCompositeException;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.to.Item;
import org.apache.syncope.common.lib.to.Mapping;
import org.apache.syncope.common.lib.to.Provision;
import org.apache.syncope.common.lib.to.ResourceTO;
import org.apache.syncope.common.lib.types.AnyEntitlement;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.lib.types.IdMEntitlement;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.MappingPurpose;
import org.apache.syncope.core.persistence.api.dao.ConnInstanceDAO;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.api.dao.PlainSchemaDAO;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.ExternalResource;
import org.apache.syncope.core.persistence.api.entity.PlainSchema;
import org.apache.syncope.core.provisioning.api.data.ResourceDataBinder;
import org.apache.syncope.core.provisioning.java.AbstractTest;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.apache.syncope.core.spring.security.SyncopeAuthenticationDetails;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.identityconnectors.framework.common.objects.ObjectClass;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class ResourceDataBinderTest extends AbstractTest {

    @BeforeAll
    public static void setAuthContext() {
        List<GrantedAuthority> authorities = Stream.concat(
                Stream.concat(IdMEntitlement.values().stream(), IdRepoEntitlement.values().stream()),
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

    @Autowired
    private ExternalResourceDAO resourceDAO;

    @Autowired
    private ConnInstanceDAO connInstanceDAO;

    @Autowired
    private ResourceDataBinder binder;

    @Autowired
    private PlainSchemaDAO plainSchemaDAO;

    @Autowired
    private EntityFactory entityFactory;

    private Item item(final String intAttrName, final String extAttrName, final boolean password) {
        Item item = new Item();
        item.setIntAttrName(intAttrName);
        item.setExtAttrName(extAttrName);
        item.setPassword(password);
        item.setPurpose(MappingPurpose.PROPAGATION);
        return item;
    }

    private ResourceTO resourceTO(final String key, final Item... items) {
        return resourceTO(key, AnyTypeKind.USER.name(), items);
    }

    private ResourceTO resourceTO(final String key, final String anyType, final Item... items) {
        ResourceTO resourceTO = new ResourceTO();
        resourceTO.setKey(key);
        resourceTO.setConnector("88a7a819-dab5-46b4-9b90-0b9769eabdb8");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(anyType);
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item connObjectKeyItem = item("key", "id", false);
        connObjectKeyItem.setConnObjectKey(true);
        mapping.setConnObjectKeyItem(connObjectKeyItem);
        for (Item extra : items) {
            mapping.add(extra);
        }

        return resourceTO;
    }

    private ExternalResource newResource() {
        ExternalResource resource = entityFactory.newEntity(ExternalResource.class);
        resource.setConnector(connInstanceDAO.findById("88a7a819-dab5-46b4-9b90-0b9769eabdb8").orElseThrow());
        return resource;
    }

    private SyncopeClientException invalidMapping(final ResourceTO resourceTO) {
        SyncopeClientException e = assertThrows(
                SyncopeClientException.class, () -> binder.update(newResource(), resourceTO));
        if (e instanceof SyncopeClientCompositeException composite) {
            return composite.getException(ClientExceptionType.InvalidMapping).orElseThrow(() -> e);
        }
        return e;
    }

    @Test
    void ownSensitiveFieldsNotAllowed() {
        String[] fields = { "class", "serialVersionUID", "token", "securityAnswer",
            "passwordHistory", "tokenExpireTime", "cipherAlgorithm", "mfa" };
        for (String field : fields) {
            SyncopeClientException e = invalidMapping(resourceTO("resource-" + field, item(field, "ext", false)));
            assertEquals(ClientExceptionType.InvalidMapping, e.getType());
        }
    }

    @Test
    void passwordMappingValidation() {
        SyncopeClientException e = invalidMapping(
                resourceTO("resource-password-noflag", item("password", "__PASSWORD__", false)));
        assertEquals(ClientExceptionType.InvalidMapping, e.getType());

        e = invalidMapping(resourceTO("resource-password-wrongfield", item("username", "__PASSWORD__", true)));
        assertEquals(ClientExceptionType.InvalidMapping, e.getType());

        e = invalidMapping(resourceTO(
                "resource-password-group", AnyTypeKind.GROUP.name(), item("password", "__PASSWORD__", true)));
        assertEquals(ClientExceptionType.InvalidMapping, e.getType());

        assertDoesNotThrow(() -> binder.update(
                newResource(), resourceTO("resource-password-valid", item("password", "__PASSWORD__", true))));
    }

    @Test
    void allowedSchemaCheck() {
        SyncopeClientException e = invalidMapping(resourceTO("resource-icon", item("icon", "icon", false)));
        assertEquals(ClientExceptionType.InvalidMapping, e.getType());
        assertTrue(e.getElements().stream().anyMatch("'icon' not allowed"::equals));
    }

    @Test
    void externalReferencesAuthorization() {
        List<Item> items = List.of(
                item("users[rossini].userId", "extUser", false),
                item("groups[root].icon", "extGroup", false),
                item("anyObjects[HP LJ 1300n].model", "extAny", false),
                item("memberships[root].icon", "extMembership", false),
                item("relationships[inclusion][HP LJ 1300n].location", "extRelationship", false));

        int index = 0;
        for (Item item : items) {
            ResourceTO resourceTO = resourceTO("resource-authorized-" + index++, item);
            assertDoesNotThrow(() -> binder.update(newResource(), resourceTO));
        }

        List<GrantedAuthority> authorities = List.of(
                new SyncopeGrantedAuthority(IdRepoEntitlement.USER_READ, "/odd"));
        for (Item item : items) {
            ResourceTO resourceTO = resourceTO("resource-unauthorized-" + index++, item);
            assertThrows(DelegatedAdministrationException.class, () -> AuthContextUtils.callAs(
                    SyncopeConstants.MASTER_DOMAIN,
                    "verdi",
                    authorities,
                    () -> {
                        binder.update(newResource(), resourceTO);
                        return null;
                    }));
        }
    }

    @Test
    public void issue42() {
        PlainSchema userId = plainSchemaDAO.findById("userId").orElseThrow();

        Set<Item> beforeUserIdMappings = new HashSet<>();
        for (ExternalResource res : resourceDAO.findAll()) {
            if (res.getProvisionByAnyType(AnyTypeKind.USER.name()).isPresent()
                    && res.getProvisionByAnyType(AnyTypeKind.USER.name()).get().getMapping() != null) {

                for (Item mapItem : res.getProvisionByAnyType(AnyTypeKind.USER.name()).get().getMapping().getItems()) {
                    if (userId.getKey().equals(mapItem.getIntAttrName())) {
                        beforeUserIdMappings.add(mapItem);
                    }
                }
            }
        }

        ResourceTO resourceTO = new ResourceTO();
        resourceTO.setKey("resource-issue42");
        resourceTO.setConnector("88a7a819-dab5-46b4-9b90-0b9769eabdb8");
        resourceTO.setEnforceMandatoryCondition(true);

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setIntAttrName("userId");
        item.setExtAttrName("campo1");
        item.setConnObjectKey(true);
        item.setMandatoryCondition("false");
        item.setPurpose(MappingPurpose.BOTH);
        mapping.setConnObjectKeyItem(item);

        ExternalResource resource = binder.create(
                resourceTO, connInstanceDAO.findById("88a7a819-dab5-46b4-9b90-0b9769eabdb8").orElseThrow());
        resource = resourceDAO.save(resource);
        entityManager.flush();
        assertNotNull(resource);
        assertNotNull(resource.getProvisionByAnyType(AnyTypeKind.USER.name()).get().getMapping());
        assertEquals(1, resource.getProvisionByAnyType(AnyTypeKind.USER.name()).get().getMapping().getItems().size());

        ExternalResource actual = resourceDAO.findById("resource-issue42").orElseThrow();
        entityManager.flush();
        assertNotNull(actual);
        assertEquals(resource, actual);

        userId = plainSchemaDAO.findById("userId").orElseThrow();

        Set<Item> afterUserIdMappings = new HashSet<>();
        for (ExternalResource res : resourceDAO.findAll()) {
            if (res.getProvisionByAnyType(AnyTypeKind.USER.name()).isPresent()
                    && res.getProvisionByAnyType(AnyTypeKind.USER.name()).get().getMapping() != null) {

                for (Item mapItem : res.getProvisionByAnyType(AnyTypeKind.USER.name()).get().getMapping().getItems()) {
                    if (userId.getKey().equals(mapItem.getIntAttrName())) {
                        afterUserIdMappings.add(mapItem);
                    }
                }
            }
        }

        assertEquals(beforeUserIdMappings.size(), afterUserIdMappings.size() - 1);
    }

    @Test
    public void updateConnectorNotAllowed() {
        ExternalResource resource = resourceDAO.findById("ws-target-resource-update").orElseThrow();
        ResourceTO resourceTO = binder.getResourceTO(resource);
        resourceTO.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");

        SyncopeClientException e = assertThrows(SyncopeClientException.class,
                () -> binder.update(resource, resourceTO));
        assertEquals(ClientExceptionType.InvalidExternalResource, e.getType());
        assertTrue(e.getElements().iterator().next().contains("Connector cannot be changed"));
    }
}
