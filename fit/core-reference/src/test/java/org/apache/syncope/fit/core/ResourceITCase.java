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
package org.apache.syncope.fit.core;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.ws.rs.core.Response;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.client.lib.SyncopeClient;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.request.AnyObjectCR;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.to.AnyObjectTO;
import org.apache.syncope.common.lib.to.Item;
import org.apache.syncope.common.lib.to.Mapping;
import org.apache.syncope.common.lib.to.OrgUnit;
import org.apache.syncope.common.lib.to.Provision;
import org.apache.syncope.common.lib.to.ResourceTO;
import org.apache.syncope.common.lib.to.RoleTO;
import org.apache.syncope.common.lib.to.UserTO;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.lib.types.ConnConfPropSchema;
import org.apache.syncope.common.lib.types.ConnConfProperty;
import org.apache.syncope.common.lib.types.EntityViolationType;
import org.apache.syncope.common.lib.types.IdMEntitlement;
import org.apache.syncope.common.lib.types.IdMImplementationType;
import org.apache.syncope.common.lib.types.MappingPurpose;
import org.apache.syncope.common.lib.types.TraceLevel;
import org.apache.syncope.common.rest.api.service.ResourceService;
import org.apache.syncope.fit.AbstractITCase;
import org.identityconnectors.framework.common.objects.ObjectClass;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class ResourceITCase extends AbstractITCase {

    private static ResourceTO buildResourceTO(final String resourceKey) {
        ResourceTO resourceTO = new ResourceTO();

        resourceTO.setKey(resourceKey);
        resourceTO.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setExtAttrName("userId");
        item.setIntAttrName("userId");
        item.setPurpose(MappingPurpose.BOTH);
        mapping.add(item);

        item = new Item();
        item.setExtAttrName("username");
        item.setIntAttrName("key");
        item.setPurpose(MappingPurpose.BOTH);
        mapping.setConnObjectKeyItem(item);

        item = new Item();
        item.setExtAttrName("fullname");
        item.setIntAttrName("cn");
        item.setConnObjectKey(false);
        item.setPurpose(MappingPurpose.PROPAGATION);
        mapping.add(item);

        return resourceTO;
    }

    @Test
    public void getPropagationActionsClasses() {
        Set<String> actions = ANONYMOUS_CLIENT.platform().
                getJavaImplInfo(IdMImplementationType.PROPAGATION_ACTIONS).orElseThrow().classes();
        assertNotNull(actions);
        assertFalse(actions.isEmpty());
    }

    @Test
    public void create() {
        String resourceKey = "ws-target-resource-create";
        ResourceTO resourceTO = buildResourceTO(resourceKey);

        Response response = RESOURCE_SERVICE.create(resourceTO);
        resourceTO = getObject(response.getLocation(), ResourceService.class, ResourceTO.class);
        assertNotNull(resourceTO);

        // check for existence
        resourceTO = RESOURCE_SERVICE.read(resourceKey);
        assertNotNull(resourceTO);
    }

    @Test
    public void createOverridingProps() {
        String resourceKey = "overriding-conn-conf-target-resource-create";
        ResourceTO resourceTO = new ResourceTO();

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setExtAttrName("uid");
        item.setIntAttrName("userId");
        item.setPurpose(MappingPurpose.BOTH);
        mapping.add(item);

        item = new Item();
        item.setExtAttrName("username");
        item.setIntAttrName("key");
        item.setConnObjectKey(true);
        item.setPurpose(MappingPurpose.BOTH);
        mapping.setConnObjectKeyItem(item);

        item = new Item();
        item.setExtAttrName("fullname");
        item.setIntAttrName("cn");
        item.setConnObjectKey(false);
        item.setPurpose(MappingPurpose.PROPAGATION);
        mapping.add(item);

        resourceTO.setKey(resourceKey);
        resourceTO.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");

        ConnConfProperty prop = new ConnConfProperty();
        ConnConfPropSchema schema = new ConnConfPropSchema();
        schema.setType("java.lang.String");
        schema.setName("endpoint");
        schema.setRequired(true);
        prop.setSchema(schema);
        prop.getValues().add("http://invalidurl/");

        resourceTO.setConfOverride(Optional.of(List.of(prop)));

        Response response = RESOURCE_SERVICE.create(resourceTO);
        ResourceTO actual = getObject(response.getLocation(), ResourceService.class, ResourceTO.class);
        assertNotNull(actual);

        // check the existence
        actual = RESOURCE_SERVICE.read(resourceKey);
        assertNotNull(actual);
        assertNull(actual.getPropagationPriority());
    }

    @Test
    public void createWithSingleMappingItem() {
        String resourceKey = RESOURCE_NAME_CREATE_SINGLE;
        ResourceTO resourceTO = new ResourceTO();
        resourceTO.setKey(resourceKey);
        resourceTO.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setIntAttrName("key");
        item.setExtAttrName("userId");
        item.setConnObjectKey(true);
        item.setPurpose(MappingPurpose.PROPAGATION);
        mapping.setConnObjectKeyItem(item);

        provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.GROUP.name());
        provisionTO.setObjectClass(ObjectClass.GROUP_NAME);
        resourceTO.getProvisions().add(provisionTO);

        mapping = new Mapping();
        provisionTO.setMapping(mapping);
        item = new Item();
        item.setIntAttrName("key");
        item.setExtAttrName("groupId");
        item.setConnObjectKey(true);
        item.setPurpose(MappingPurpose.PULL);
        mapping.setConnObjectKeyItem(item);

        Response response = RESOURCE_SERVICE.create(resourceTO);
        ResourceTO actual = getObject(response.getLocation(), ResourceService.class, ResourceTO.class);

        assertNotNull(actual);
        assertNotNull(actual.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping());
        assertNotNull(actual.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping().getItems());
        assertNotNull(actual.getProvision(AnyTypeKind.GROUP.name()).orElseThrow().getMapping());
        assertNotNull(actual.getProvision(AnyTypeKind.GROUP.name()).orElseThrow().getMapping().getItems());
        assertEquals(
                MappingPurpose.PULL,
                actual.getProvision(AnyTypeKind.GROUP.name()).orElseThrow().getMapping().
                        getConnObjectKeyItem().orElseThrow().getPurpose());
        assertEquals(
                MappingPurpose.PROPAGATION,
                actual.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping().
                        getConnObjectKeyItem().orElseThrow().getPurpose());
    }

    @Test
    public void createWithInvalidMapping() {
        String resourceKey = RESOURCE_NAME_CREATE_WRONG;
        ResourceTO resourceTO = new ResourceTO();
        resourceTO.setKey(resourceKey);
        resourceTO.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setIntAttrName("key");
        item.setExtAttrName("userId");
        item.setConnObjectKey(true);
        mapping.setConnObjectKeyItem(item);

        item = new Item();
        item.setExtAttrName("email");
        // missing intAttrName ...
        mapping.add(item);

        try {
            createResource(resourceTO);
            fail("Create should not have worked");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.RequiredValuesMissing, e.getType());
            assertEquals("intAttrName", e.getElements().iterator().next());
        }
    }

    @Test
    public void createWithoutExtAttr() {
        ResourceTO resourceTO = new ResourceTO();
        resourceTO.setKey(RESOURCE_NAME_CREATE_WRONG);
        resourceTO.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setIntAttrName("key");
        item.setExtAttrName("userId");
        item.setConnObjectKey(true);
        mapping.setConnObjectKeyItem(item);

        item = new Item();
        item.setIntAttrName("usernane");
        // missing extAttrName ...
        mapping.add(item);

        assertThrows(SyncopeClientException.class, () -> createResource(resourceTO));
    }

    @Test
    public void createWithPasswordPolicy() {
        String resourceKey = "res-with-password-policy";
        ResourceTO resourceTO = new ResourceTO();
        resourceTO.setKey(resourceKey);
        resourceTO.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");
        resourceTO.setPasswordPolicy("986d1236-3ac5-4a19-810c-5ab21d79cba1");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setExtAttrName("userId");
        item.setIntAttrName("userId");
        item.setConnObjectKey(true);
        item.setPurpose(MappingPurpose.BOTH);
        mapping.setConnObjectKeyItem(item);

        Response response = RESOURCE_SERVICE.create(resourceTO);
        ResourceTO actual = getObject(response.getLocation(), ResourceService.class, ResourceTO.class);
        assertNotNull(actual);

        // check the existence
        actual = RESOURCE_SERVICE.read(resourceKey);
        assertNotNull(actual);
        assertNotNull(actual.getPasswordPolicy());
        assertEquals("986d1236-3ac5-4a19-810c-5ab21d79cba1", actual.getPasswordPolicy());
    }

    @Test
    public void updateWithException() {
        try {
            ResourceTO resourceTO = new ResourceTO();
            resourceTO.setKey("resourcenotfound");
            RESOURCE_SERVICE.update(resourceTO);

            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(Response.Status.NOT_FOUND, e.getType().getResponseStatus());
        }
    }

    @Test
    public void update() {
        String resourceKey = RESOURCE_NAME_UPDATE;
        ResourceTO resourceTO = new ResourceTO();
        resourceTO.setKey(resourceKey);
        resourceTO.setConnector("88a7a819-dab5-46b4-9b90-0b9769eabdb8");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        // Update with an existing and already assigned mapping
        Item item = new Item();
        item.setExtAttrName("test3");
        item.setIntAttrName("fullname");
        item.setPurpose(MappingPurpose.BOTH);
        mapping.add(item);

        // Update defining new mappings
        for (int i = 4; i < 6; i++) {
            item = new Item();
            item.setExtAttrName("test" + i);
            item.setIntAttrName("fullname");
            item.setPurpose(MappingPurpose.BOTH);
            mapping.add(item);
        }
        item = new Item();
        item.setExtAttrName("username");
        item.setIntAttrName("key");
        item.setConnObjectKey(true);
        item.setPurpose(MappingPurpose.BOTH);
        mapping.setConnObjectKeyItem(item);

        RESOURCE_SERVICE.update(resourceTO);
        ResourceTO actual = RESOURCE_SERVICE.read(resourceTO.getKey());
        assertNotNull(actual);

        // check for existence
        Collection<Item> mapItems = actual.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping().getItems();
        assertNotNull(mapItems);
        assertEquals(4, mapItems.size());
    }

    @Test
    public void deleteWithException() {
        try {
            RESOURCE_SERVICE.delete("resourcenotfound");
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(Response.Status.NOT_FOUND, e.getType().getResponseStatus());
        }
    }

    @Test
    public void syncToken() {
        ResourceTO resource = RESOURCE_SERVICE.read(RESOURCE_NAME_DBSCRIPTED);
        resource.setKey(resource.getKey() + getUUIDString());

        AnyObjectCR anyObjectCR = AnyObjectITCase.getSample("syncToken");
        anyObjectCR.getResources().clear();
        anyObjectCR.getResources().add(resource.getKey());

        AnyObjectTO anyObject = null;
        try {
            // create a new resource
            resource = createResource(resource);
            assertNull(resource.getProvision(PRINTER).orElseThrow().getSyncToken());

            // create some object on the new resource
            anyObject = createAnyObject(anyObjectCR).getEntity();

            // update sync token
            RESOURCE_SERVICE.setLatestSyncToken(resource.getKey(), PRINTER);

            resource = RESOURCE_SERVICE.read(resource.getKey());
            assertNotNull(resource.getProvision(PRINTER).orElseThrow().getSyncToken());

            // remove sync token
            RESOURCE_SERVICE.removeSyncToken(resource.getKey(), PRINTER);

            resource = RESOURCE_SERVICE.read(resource.getKey());
            assertNull(resource.getProvision(PRINTER).orElseThrow().getSyncToken());
        } finally {
            if (anyObject != null) {
                ANY_OBJECT_SERVICE.delete(anyObject.getKey());
            }
            RESOURCE_SERVICE.delete(resource.getKey());
        }
    }

    @Test
    public void delete() {
        String resourceKey = "tobedeleted";

        ResourceTO resource = buildResourceTO(resourceKey);
        Response response = RESOURCE_SERVICE.create(resource);
        ResourceTO actual = getObject(response.getLocation(), ResourceService.class, ResourceTO.class);
        assertNotNull(actual);

        RESOURCE_SERVICE.delete(resourceKey);

        try {
            RESOURCE_SERVICE.read(resourceKey);
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(Response.Status.NOT_FOUND, e.getType().getResponseStatus());
        }
    }

    @Test
    public void orgUnit() {
        String resourceKey = "ws-orgunit";
        ResourceTO resourceTO = buildResourceTO(resourceKey);
        assertNull(resourceTO.getOrgUnit());
        assertNull(resourceTO.getPropagationPriority());

        Response response = RESOURCE_SERVICE.create(resourceTO);
        resourceTO = getObject(response.getLocation(), ResourceService.class, ResourceTO.class);
        assertNotNull(resourceTO);
        assertNull(resourceTO.getOrgUnit());

        OrgUnit orgUnit = new OrgUnit();
        orgUnit.setConnObjectLink("'ou=' + name + ',o=isp'");
        orgUnit.setObjectClass("organizationalUnit");

        Item item = new Item();
        item.setIntAttrName("name");
        item.setExtAttrName("ou");
        item.setMandatoryCondition("true");
        item.setPurpose(MappingPurpose.BOTH);
        orgUnit.setConnObjectKeyItem(item);

        resourceTO.setOrgUnit(orgUnit);
        RESOURCE_SERVICE.update(resourceTO);
        assertNull(resourceTO.getPropagationPriority());

        resourceTO = RESOURCE_SERVICE.read(resourceKey);
        assertNotNull(resourceTO.getOrgUnit());

        resourceTO.setOrgUnit(null);
        resourceTO.setPropagationPriority(11);
        RESOURCE_SERVICE.update(resourceTO);

        resourceTO = RESOURCE_SERVICE.read(resourceKey);
        assertNull(resourceTO.getOrgUnit());
        assertEquals(11, resourceTO.getPropagationPriority());
    }

    @Test
    public void list() {
        List<ResourceTO> actuals = RESOURCE_SERVICE.list();
        assertNotNull(actuals);
        assertFalse(actuals.isEmpty());
        actuals.forEach(Assertions::assertNotNull);
    }

    @Test
    public void read() {
        ResourceTO resource = RESOURCE_SERVICE.read(RESOURCE_NAME_DBPULL);
        assertNotNull(resource);

        Provision provision = resource.getProvision(AnyTypeKind.USER.name()).orElseThrow();
        assertFalse(provision.getMapping().getItems().isEmpty());
    }

    @Test
    public void authorizations() {
        SyncopeClient puccini = CLIENT_FACTORY.create("puccini", ADMIN_PWD);
        ResourceService prs = puccini.getService(ResourceService.class);

        // 1. attempt to read a resource for a connector with a different admin realm: fail
        try {
            prs.read(RESOURCE_NAME_WS1);
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.DelegatedAdministration, e.getType());
        }

        // 2. read and upate a resource for a connector in the realm for which entitlements are owned: succeed
        try {
            ResourceTO scriptedsql = prs.read(RESOURCE_NAME_DBSCRIPTED);
            assertEquals(TraceLevel.ALL, scriptedsql.getCreateTraceLevel());

            scriptedsql.setCreateTraceLevel(TraceLevel.FAILURES);
            prs.update(scriptedsql);

            scriptedsql = prs.read(RESOURCE_NAME_DBSCRIPTED);
            assertEquals(TraceLevel.FAILURES, scriptedsql.getCreateTraceLevel());
        } finally {
            ResourceTO scriptedsql = RESOURCE_SERVICE.read(RESOURCE_NAME_DBSCRIPTED);
            scriptedsql.setCreateTraceLevel(TraceLevel.ALL);
            RESOURCE_SERVICE.update(scriptedsql);
        }
    }

    @Test
    public void checkDelegatedAdministration() {
        RoleTO readRole = new RoleTO();
        readRole.setKey("resourceCheckRead_" + getUUIDString());
        readRole.getEntitlements().add(IdMEntitlement.CONNECTOR_READ);
        readRole.getRealms().add("/even/two");
        readRole = createRole(readRole);

        RoleTO createEntitlementRole = new RoleTO();
        createEntitlementRole.setKey("resourceCheckCreate_" + getUUIDString());
        createEntitlementRole.getEntitlements().add(IdMEntitlement.CONNECTOR_CREATE);
        createEntitlementRole.getRealms().add("/even/two");
        createEntitlementRole = createRole(createEntitlementRole);

        RoleTO updateEntitlementRole = new RoleTO();
        updateEntitlementRole.setKey("resourceCheckUpdate_" + getUUIDString());
        updateEntitlementRole.getEntitlements().add(IdMEntitlement.CONNECTOR_UPDATE);
        updateEntitlementRole.getRealms().add("/even/two");
        updateEntitlementRole = createRole(updateEntitlementRole);

        UserCR userCR = UserITCase.getUniqueSample("resourceChecker@syncope.apache.org");
        userCR.setRealm("/even/two");
        userCR.getRoles().add(readRole.getKey());
        userCR.getRoles().add(createEntitlementRole.getKey());
        userCR.getRoles().add(updateEntitlementRole.getKey());
        UserTO user = createUser(userCR).getEntity();

        try {
            ResourceService userService = CLIENT_FACTORY.create(user.getUsername(), DEFAULT_PASSWORD).
                    getService(ResourceService.class);

            ResourceTO victim = buildResourceTO("connector-check-victim");
            victim.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");

            SyncopeClientException e = assertThrows(SyncopeClientException.class,
                    () -> userService.check(victim));
            assertEquals(ClientExceptionType.DelegatedAdministration, e.getType());
        } finally {
            USER_SERVICE.delete(user.getKey());
            ROLE_SERVICE.delete(readRole.getKey());
            ROLE_SERVICE.delete(createEntitlementRole.getKey());
            ROLE_SERVICE.delete(updateEntitlementRole.getKey());
        }
    }

    @Test
    public void updateConnectorNotAllowed() {
        RoleTO readRole = new RoleTO();
        readRole.setKey("resourceRead_" + getUUIDString());
        readRole.getEntitlements().add(IdMEntitlement.RESOURCE_READ);
        readRole.getRealms().add("/even/two");
        readRole = createRole(readRole);

        RoleTO updateRole = new RoleTO();
        updateRole.setKey("resourceUpdate_" + getUUIDString());
        updateRole.getEntitlements().add(IdMEntitlement.RESOURCE_UPDATE);
        updateRole.getRealms().add("/even/two");
        updateRole = createRole(updateRole);

        RoleTO connectorReadRole = new RoleTO();
        connectorReadRole.setKey("connectorRead_" + getUUIDString());
        connectorReadRole.getEntitlements().add(IdMEntitlement.CONNECTOR_READ);
        connectorReadRole.getRealms().add(SyncopeConstants.ROOT_REALM);
        connectorReadRole = createRole(connectorReadRole);

        UserCR userCR = UserITCase.getUniqueSample("resourceAdmin@syncope.apache.org");
        userCR.setRealm("/even/two");
        userCR.getRoles().add(readRole.getKey());
        userCR.getRoles().add(updateRole.getKey());
        userCR.getRoles().add(connectorReadRole.getKey());
        UserTO user = createUser(userCR).getEntity();

        Integer originalPriority = RESOURCE_SERVICE.read(RESOURCE_NAME_REST).getPropagationPriority();

        try {
            ResourceService userService = CLIENT_FACTORY.create(user.getUsername(), DEFAULT_PASSWORD).
                    getService(ResourceService.class);

            // 1. attempt to change the connector of a resource: fail
            ResourceTO resource = userService.read(RESOURCE_NAME_REST);
            resource.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");
            resource.setPropagationPriority(1);

            SyncopeClientException e = assertThrows(SyncopeClientException.class,
                    () -> userService.update(resource));
            assertEquals(ClientExceptionType.InvalidExternalResource, e.getType());
            assertTrue(e.getElements().iterator().next().contains("Connector cannot be changed"));

            ResourceTO unchanged = RESOURCE_SERVICE.read(RESOURCE_NAME_REST);
            assertEquals("44c02549-19c3-483c-8025-4919c3283c37", unchanged.getConnector());
            assertEquals(originalPriority, unchanged.getPropagationPriority());

            // 2. update without changing the connector: succeed
            ResourceTO allowed = userService.read(RESOURCE_NAME_REST);
            allowed.setPropagationPriority(1);
            assertDoesNotThrow(() -> userService.update(allowed));
            assertEquals(1, RESOURCE_SERVICE.read(RESOURCE_NAME_REST).getPropagationPriority());
        } finally {
            ResourceTO rest = RESOURCE_SERVICE.read(RESOURCE_NAME_REST);
            rest.setPropagationPriority(originalPriority);
            RESOURCE_SERVICE.update(rest);

            USER_SERVICE.delete(user.getKey());
            ROLE_SERVICE.delete(readRole.getKey());
            ROLE_SERVICE.delete(updateRole.getKey());
            ROLE_SERVICE.delete(connectorReadRole.getKey());
        }
    }

    @Test
    public void issueSYNCOPE323() {
        ResourceTO actual = RESOURCE_SERVICE.read(RESOURCE_NAME_TESTDB);
        assertNotNull(actual);

        try {
            createResource(actual);
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(Response.Status.CONFLICT, e.getType().getResponseStatus());
            assertEquals(ClientExceptionType.EntityExists, e.getType());
        }

        actual.setKey(null);
        try {
            createResource(actual);
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(Response.Status.BAD_REQUEST, e.getType().getResponseStatus());
            assertEquals(ClientExceptionType.RequiredValuesMissing, e.getType());
        }
    }

    @Test
    public void issueSYNCOPE360() {
        final String name = "SYNCOPE360-" + getUUIDString();
        RESOURCE_SERVICE.create(buildResourceTO(name));

        ResourceTO resource = RESOURCE_SERVICE.read(name);
        assertNotNull(resource);
        assertNotNull(resource.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping());

        resource.getProvision(AnyTypeKind.USER.name()).orElseThrow().setMapping(null);
        RESOURCE_SERVICE.update(resource);

        resource = RESOURCE_SERVICE.read(name);
        assertNotNull(resource);
        assertNull(resource.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping());
    }

    @Test
    public void issueSYNCOPE368() {
        final String name = "SYNCOPE368-" + getUUIDString();

        ResourceTO resourceTO = new ResourceTO();

        resourceTO.setKey(name);
        resourceTO.setConnector("74141a3b-0762-4720-a4aa-fc3e374ef3ef");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.GROUP.name());
        provisionTO.setObjectClass(ObjectClass.GROUP_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setIntAttrName("name");
        item.setExtAttrName("cn");
        item.setPurpose(MappingPurpose.BOTH);
        mapping.setConnObjectKeyItem(item);

        item = new Item();
        item.setIntAttrName("uManager");
        item.setExtAttrName("owner");
        item.setPurpose(MappingPurpose.BOTH);
        mapping.add(item);

        resourceTO = createResource(resourceTO);
        assertNotNull(resourceTO);
        assertEquals(2, resourceTO.getProvision(AnyTypeKind.GROUP.name()).orElseThrow().getMapping().getItems().size());
    }

    @Test
    public void issueSYNCOPE418() {
        try {
            RESOURCE_SERVICE.create(
                    buildResourceTO("http://schemas.examples.org/security/authorization/organizationUnit"));
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.InvalidExternalResource, e.getType());
            assertTrue(e.getElements().iterator().next().contains(EntityViolationType.InvalidKey.name()));
        }
    }

    @Test
    public void issueSYNCOPE493() {
        // create resource with attribute mapping set to NONE and check its propagation
        String resourceKey = RESOURCE_NAME_CREATE_NONE;
        ResourceTO resourceTO = new ResourceTO();
        resourceTO.setKey(resourceKey);
        resourceTO.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setIntAttrName("key");
        item.setExtAttrName("userId");
        item.setConnObjectKey(true);
        item.setPurpose(MappingPurpose.PROPAGATION);
        mapping.setConnObjectKeyItem(item);

        Item item2 = new Item();
        item2.setConnObjectKey(false);
        item2.setIntAttrName("gender");
        item2.setExtAttrName("gender");
        item2.setPurpose(MappingPurpose.NONE);
        mapping.add(item2);

        Response response = RESOURCE_SERVICE.create(resourceTO);
        ResourceTO actual = getObject(response.getLocation(), ResourceService.class, ResourceTO.class);

        assertNotNull(actual);
        assertNotNull(actual.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping());
        assertNotNull(actual.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping().getItems());
        assertEquals(
                MappingPurpose.PROPAGATION,
                actual.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping().
                        getConnObjectKeyItem().orElseThrow().getPurpose());
        actual.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping().getItems().stream().
                filter(itemTO -> ("gender".equals(itemTO.getIntAttrName()))).
                forEach(itemTO -> assertEquals(MappingPurpose.NONE, itemTO.getPurpose()));
    }

    public static void issueSYNCOPE645() {
        ResourceTO resource = new ResourceTO();
        resource.setKey("ws-target-resource-basic-save-invalid");

        String connector = RESOURCE_SERVICE.read("ws-target-resource-1").getConnector();
        resource.setConnector(connector);

        Provision provision = new Provision();
        provision.setAnyType(AnyTypeKind.USER.name());
        provision.setObjectClass("__ACCOUNT__");
        resource.getProvisions().add(provision);

        Mapping mapping = new Mapping();
        provision.setMapping(mapping);

        Item item = new Item();
        item.setIntAttrName("icon");
        item.setExtAttrName("icon");
        item.setPurpose(MappingPurpose.BOTH);
        mapping.setConnObjectKeyItem(item);

        // save the resource
        try {
            RESOURCE_SERVICE.create(resource);
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.InvalidMapping, e.getType());
        }
    }

    @Test
    public void issueSYNCOPE888() {
        String resourceKey = RESOURCE_NAME_CREATE_WRONG;
        ResourceTO resourceTO = new ResourceTO();
        resourceTO.setKey(resourceKey);
        resourceTO.setConnector("5ffbb4ac-a8c3-4b44-b699-11b398a1ba08");

        Provision provisionTO = new Provision();
        provisionTO.setAnyType(AnyTypeKind.USER.name());
        provisionTO.setObjectClass(ObjectClass.ACCOUNT_NAME);
        resourceTO.getProvisions().add(provisionTO);

        Mapping mapping = new Mapping();
        provisionTO.setMapping(mapping);

        Item item = new Item();
        item.setIntAttrName("key");
        item.setExtAttrName("userId");
        item.setConnObjectKey(true);
        item.setPurpose(MappingPurpose.BOTH);
        mapping.setConnObjectKeyItem(item);

        // Add mapping for a not existing internal attribute
        item = new Item();
        item.setIntAttrName("locatio");
        item.setExtAttrName("location");
        item.setPurpose(MappingPurpose.BOTH);
        mapping.add(item);

        try {
            createResource(resourceTO);
            fail("Create should not have worked");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.InvalidMapping, e.getType());
            assertEquals(1, e.getElements().size());
            assertEquals("'locatio' not existing", e.getElements().iterator().next());
        }
    }
}
