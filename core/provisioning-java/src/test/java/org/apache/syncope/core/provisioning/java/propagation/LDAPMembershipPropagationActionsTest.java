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
package org.apache.syncope.core.provisioning.java.propagation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.common.lib.request.MembershipUR;
import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.common.lib.to.Mapping;
import org.apache.syncope.common.lib.to.Provision;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.PatchOperation;
import org.apache.syncope.common.lib.types.ResourceOperation;
import org.apache.syncope.core.persistence.api.dao.GroupDAO;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.dao.UserDAO;
import org.apache.syncope.core.persistence.api.entity.ExternalResource;
import org.apache.syncope.core.persistence.api.entity.group.Group;
import org.apache.syncope.core.persistence.api.entity.task.PropagationData;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.DerAttrHandler;
import org.apache.syncope.core.provisioning.api.jexl.JexlTools;
import org.apache.syncope.core.provisioning.api.propagation.PropagationTaskInfo;
import org.apache.syncope.core.provisioning.java.AbstractTest;
import org.identityconnectors.framework.common.objects.Attribute;
import org.identityconnectors.framework.common.objects.AttributeBuilder;
import org.identityconnectors.framework.common.objects.AttributeDelta;
import org.identityconnectors.framework.common.objects.AttributeDeltaBuilder;
import org.identityconnectors.framework.common.objects.AttributeDeltaUtil;
import org.identityconnectors.framework.common.objects.AttributeUtil;
import org.identityconnectors.framework.common.objects.ConnectorObject;
import org.identityconnectors.framework.common.objects.ConnectorObjectBuilder;
import org.identityconnectors.framework.common.objects.ObjectClass;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;

public class LDAPMembershipPropagationActionsTest extends AbstractTest {

    private static final String USER_KEY = "user-key";

    private static final String LDAP_GROUPS = "ldapGroups";

    private static final String LINK = "groupDN";

    private static final String EMPLOYEES = "cn=employees,ou=groups,dc=example,dc=com";

    private static final String ADMINS = "cn=admins,ou=groups,dc=example,dc=com";

    private static final String EXTERNAL = "cn=external,ou=groups,dc=example,dc=com";

    @Autowired
    private JexlTools jexlTools;

    @InjectMocks
    private LDAPMembershipPropagationActions ldapMembershipPropagationActions;

    @Mock
    private UserDAO userDAO;

    @Mock
    private GroupDAO groupDAO;

    @Mock
    private ExternalResource resource;

    @Mock
    private User user;

    @Mock
    private DerAttrHandler derAttrHandler;

    private Provision provision;

    private Mapping mapping;

    private final Map<String, Group> groups = new HashMap<>();

    @BeforeEach
    public void initTest() {
        ReflectionTestUtils.setField(ldapMembershipPropagationActions, "jexlTools", jexlTools);
        groups.clear();

        mapping = new Mapping();
        mapping.setConnObjectLink(LINK);
        provision = new Provision();
        provision.setAnyType(AnyTypeKind.GROUP.name());
        provision.setMapping(mapping);

        lenient().when(resource.getProvisionByAnyType(AnyTypeKind.GROUP.name())).thenReturn(Optional.of(provision));
        lenient().when(userDAO.findById(USER_KEY)).thenAnswer(ic -> Optional.of(user));
        lenient().when(groupDAO.findByKeys(anyList())).thenAnswer(invocation -> {
            List<String> keys = invocation.getArgument(0);
            return keys.stream().filter(groups::containsKey).map(groups::get).toList();
        });
    }

    private Group group(final String key, final String dn, final boolean assigned) {
        Group group = mock(Group.class);
        lenient().when(group.getKey()).thenReturn(key);
        lenient().when(group.getResources()).thenAnswer(ic -> assigned ? List.of(resource) : List.of());
        lenient().when(derAttrHandler.getValues(group)).thenReturn(Map.of(LINK, dn));
        groups.put(key, group);
        return group;
    }

    private PropagationTaskInfo task(final AnyTypeKind kind, final ResourceOperation operation) {
        return new PropagationTaskInfo(
                resource,
                operation,
                kind == AnyTypeKind.GROUP ? new ObjectClass("__GROUP__") : ObjectClass.ACCOUNT,
                kind,
                kind.name(),
                USER_KEY,
                "test-user",
                new PropagationData(new HashSet<>()));
    }

    private PropagationTaskInfo userTask() {
        return task(AnyTypeKind.USER, ResourceOperation.UPDATE);
    }

    private ConnectorObject beforeObject(final String... dns) {
        return new ConnectorObjectBuilder().
                setUid("test-user").
                setName("test-user").
                addAttribute(AttributeBuilder.build(LDAP_GROUPS, List.of(dns))).
                build();
    }

    private void assertMemberships(final PropagationTaskInfo task, final String... expected) {
        Attribute attr = AttributeUtil.find(LDAP_GROUPS, task.getPropagationData().getAttributes());
        assertNotNull(attr);
        assertEquals(Set.of(expected), new HashSet<>(attr.getValue()));
        assertEquals(expected.length, attr.getValue().size());
    }

    private void assertDeltas(final PropagationTaskInfo task, final Set<String> add, final Set<String> remove) {
        AttributeDelta delta = AttributeDeltaUtil.find(LDAP_GROUPS, task.getPropagationData().getAttributeDeltas());
        assertNotNull(delta);
        assertEquals(add, new HashSet<>(delta.getValuesToAdd()));
        assertEquals(remove, new HashSet<>(delta.getValuesToRemove()));
        assertEquals(add.size(), delta.getValuesToAdd().size());
        assertEquals(remove.size(), delta.getValuesToRemove().size());
    }

    private void update(final PropagationTaskInfo task, final MembershipUR... memberships) {
        task.setUpdateRequest(new UserUR.Builder(USER_KEY).memberships(memberships).build());
        task.getPropagationData().setAttributeDeltas(new HashSet<>());
    }

    @Test
    public void moreAttrsToGet() {
        assertEquals(Set.of(LDAP_GROUPS), ldapMembershipPropagationActions.moreAttrsToGet(Optional.empty(), provision));
    }

    @Test
    public void loadMembershipGroupsInOneBatch() {
        group("employees", EMPLOYEES, true);
        group("admins", ADMINS, true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("employees", "admins"));
        PropagationTaskInfo task = userTask();

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task, EMPLOYEES, ADMINS);
        verify(groupDAO).findByKeys(List.of("employees", "admins"));
        verifyNoMoreInteractions(groupDAO);
    }

    @Test
    public void deduplicateKeysAndIgnoreNullKeys() {
        group("employees", EMPLOYEES, true);
        group("admins", ADMINS, true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(Arrays.asList("employees", null, "employees", "admins"));
        PropagationTaskInfo task = userTask();

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task, EMPLOYEES, ADMINS);
        verify(groupDAO).findByKeys(List.of("employees", "admins"));
        verifyNoMoreInteractions(groupDAO);
    }

    @Test
    public void ignoreMissingUnassignedAndBlankGroups() {
        group("employees", EMPLOYEES, true);
        group("admins", ADMINS, false);
        group("blank", " ", true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("employees", "admins", "blank", "missing"));
        PropagationTaskInfo task = userTask();

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task, EMPLOYEES);
        verify(groupDAO).findByKeys(List.of("employees", "admins", "blank", "missing"));
        verifyNoMoreInteractions(groupDAO);
    }

    @Test
    public void noBatchForEmptyMemberships() {
        PropagationTaskInfo task = userTask();

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task);
        verifyNoInteractions(groupDAO);
    }

    @Test
    public void mergeMappedMembershipsWithoutDuplicates() {
        group("employees", EMPLOYEES, true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("employees"));
        PropagationTaskInfo task = userTask();
        Attribute mail = AttributeBuilder.build("mail", "user@example.com");
        task.getPropagationData().getAttributes().add(mail);
        task.getPropagationData().getAttributes().add(AttributeBuilder.build(LDAP_GROUPS, List.of(EMPLOYEES, ADMINS)));

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task, EMPLOYEES, ADMINS);
        assertTrue(task.getPropagationData().getAttributes().contains(mail));
        assertEquals(2, task.getPropagationData().getAttributes().size());
    }

    @Test
    public void skipManagedGroupLookupWhenAllRemoteMembershipsAlreadyKnown() {
        group("employees", EMPLOYEES, true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("employees"));
        PropagationTaskInfo task = userTask();
        task.getPropagationData().getAttributes().add(AttributeBuilder.build(LDAP_GROUPS, ADMINS));
        task.setBeforeObj(Optional.of(beforeObject(EMPLOYEES, ADMINS)));

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task, EMPLOYEES, ADMINS);
        verify(groupDAO).findByKeys(List.of("employees"));
        verify(groupDAO, never()).findByResourcesContaining(resource);
        verifyNoMoreInteractions(groupDAO);
    }

    @Test
    public void skipManagedGroupLookupForEmptyRemoteMemberships() {
        PropagationTaskInfo task = userTask();
        task.setBeforeObj(Optional.of(beforeObject()));

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task);
        verifyNoInteractions(groupDAO);
    }

    @Test
    public void skipManagedGroupLookupWhenRemoteAttributeMissing() {
        PropagationTaskInfo task = userTask();
        task.setBeforeObj(Optional.of(new ConnectorObjectBuilder().
                setUid("test-user").setName("test-user").build()));

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task);
        verifyNoInteractions(groupDAO);
    }

    @Test
    public void preserveExternalAndRemoveRevokedMembershipsIgnoringCase() {
        Group employees = group("employees", EMPLOYEES, true);
        Group admins = group("admins", ADMINS, true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("employees"));
        when(groupDAO.findByResourcesContaining(resource)).thenReturn(List.of(employees, admins));
        PropagationTaskInfo task = userTask();
        task.setBeforeObj(Optional.of(beforeObject(EMPLOYEES, "CN=ADMINS,OU=GROUPS,DC=EXAMPLE,DC=COM", EXTERNAL)));

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task, EMPLOYEES, EXTERNAL);
        verify(groupDAO).findByKeys(List.of("employees"));
        verify(groupDAO).findByResourcesContaining(resource);
        verifyNoMoreInteractions(groupDAO);
    }

    @Test
    public void classifyRemoteMembershipWithDifferentCase() {
        Group employees = group("employees", EMPLOYEES, true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("employees"));
        when(groupDAO.findByResourcesContaining(resource)).thenReturn(List.of(employees));
        PropagationTaskInfo task = userTask();
        task.setBeforeObj(Optional.of(beforeObject("CN=EMPLOYEES,OU=GROUPS,DC=EXAMPLE,DC=COM")));

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task, EMPLOYEES);
        verify(groupDAO).findByResourcesContaining(resource);
    }

    @Test
    public void preserveHistoricalNullRemoteValueFailure() {
        Attribute remote = mock(Attribute.class);
        when(remote.getValue()).thenReturn(null);
        ConnectorObject before = mock(ConnectorObject.class);
        when(before.getAttributeByName(LDAP_GROUPS)).thenReturn(remote);
        PropagationTaskInfo task = userTask();
        task.setBeforeObj(Optional.of(before));

        assertThrows(NullPointerException.class, () -> ldapMembershipPropagationActions.before(task));
        verify(groupDAO).findByResourcesContaining(resource);
    }

    @Test
    public void reuseLoadedGroupForDeltaAndLoadOnlyMissingKeys() {
        group("employees", EMPLOYEES, true);
        group("admins", ADMINS, true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("employees"));
        PropagationTaskInfo task = userTask();
        update(task,
                new MembershipUR.Builder("employees").operation(PatchOperation.ADD_REPLACE).build(),
                new MembershipUR.Builder("admins").operation(PatchOperation.DELETE).build());

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task, EMPLOYEES);
        assertDeltas(task, Set.of(EMPLOYEES), Set.of(ADMINS));
        verify(groupDAO).findByKeys(List.of("employees"));
        verify(groupDAO).findByKeys(List.of("admins"));
        verifyNoMoreInteractions(groupDAO);
    }

    @Test
    public void loadMultipleMissingDeltaGroupsInOneBatch() {
        group("employees", EMPLOYEES, true);
        group("admins", ADMINS, true);
        PropagationTaskInfo task = userTask();
        update(task,
                new MembershipUR.Builder("employees").operation(PatchOperation.ADD_REPLACE).build(),
                new MembershipUR.Builder("admins").operation(PatchOperation.DELETE).build());

        ldapMembershipPropagationActions.before(task);

        assertDeltas(task, Set.of(EMPLOYEES), Set.of(ADMINS));
        verify(groupDAO).findByKeys(argThat(keys -> keys.size() == 2
                && new HashSet<>(keys).equals(Set.of("employees", "admins"))));
        verifyNoMoreInteractions(groupDAO);
    }

    @Test
    public void skipSecondBatchWhenAllDeltaGroupsAlreadyLoaded() {
        group("employees", EMPLOYEES, true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("employees"));
        PropagationTaskInfo task = userTask();
        update(task, new MembershipUR.Builder("employees").operation(PatchOperation.ADD_REPLACE).build());

        ldapMembershipPropagationActions.before(task);

        AttributeDelta delta = AttributeDeltaUtil.find(LDAP_GROUPS, task.getPropagationData().getAttributeDeltas());
        assertNotNull(delta);
        assertEquals(List.of(EMPLOYEES), delta.getValuesToAdd());
        verify(groupDAO).findByKeys(List.of("employees"));
        verifyNoMoreInteractions(groupDAO);
    }

    @Test
    public void mergeExistingMembershipDeltas() {
        group("employees", EMPLOYEES, true);
        group("admins", ADMINS, true);
        when(userDAO.findAllGroupKeys(user)).thenReturn(List.of("employees"));
        PropagationTaskInfo task = userTask();
        update(task,
                new MembershipUR.Builder("employees").operation(PatchOperation.ADD_REPLACE).build(),
                new MembershipUR.Builder("admins").operation(PatchOperation.DELETE).build());
        task.getPropagationData().getAttributeDeltas().add(
                AttributeDeltaBuilder.build(LDAP_GROUPS, Set.of(EMPLOYEES, EXTERNAL), Set.of(ADMINS)));
        AttributeDelta unrelated = AttributeDeltaBuilder.build(
                "mail", Set.of("new@example.com"), Set.of("old@example.com"));
        task.getPropagationData().getAttributeDeltas().add(unrelated);

        ldapMembershipPropagationActions.before(task);

        assertDeltas(task, Set.of(EMPLOYEES, EXTERNAL), Set.of(ADMINS));
        assertTrue(task.getPropagationData().getAttributeDeltas().contains(unrelated));
        assertEquals(2, task.getPropagationData().getAttributeDeltas().size());
    }

    @Test
    public void missingDeltaGroupThrows() {
        PropagationTaskInfo task = userTask();
        update(task, new MembershipUR.Builder("missing").operation(PatchOperation.DELETE).build());

        assertThrows(NotFoundException.class, () -> ldapMembershipPropagationActions.before(task));
        verify(groupDAO).findByKeys(List.of("missing"));
        verifyNoMoreInteractions(groupDAO);
    }

    @Test
    public void emptyUpdateDoesNotLoadGroupsOrGenerateDelta() {
        PropagationTaskInfo task = userTask();
        update(task);

        ldapMembershipPropagationActions.before(task);

        assertMemberships(task);
        assertTrue(task.getPropagationData().getAttributeDeltas().isEmpty());
        verifyNoInteractions(groupDAO);
    }

    @Test
    public void ignoreGroupPropagation() {
        PropagationTaskInfo task = task(AnyTypeKind.GROUP, ResourceOperation.UPDATE);

        ldapMembershipPropagationActions.before(task);

        assertTrue(task.getPropagationData().getAttributes().isEmpty());
        verifyNoInteractions(userDAO, groupDAO);
    }

    @Test
    public void ignoreUserDeletion() {
        PropagationTaskInfo task = task(AnyTypeKind.USER, ResourceOperation.DELETE);

        ldapMembershipPropagationActions.before(task);

        assertTrue(task.getPropagationData().getAttributes().isEmpty());
        verifyNoInteractions(userDAO, groupDAO);
    }

    @Test
    public void ignoreMissingProvision() {
        when(resource.getProvisionByAnyType(AnyTypeKind.GROUP.name())).thenReturn(Optional.empty());
        PropagationTaskInfo task = userTask();

        ldapMembershipPropagationActions.before(task);

        assertTrue(task.getPropagationData().getAttributes().isEmpty());
        verifyNoInteractions(userDAO, groupDAO);
    }

    @Test
    public void ignoreMissingMapping() {
        provision.setMapping(null);
        PropagationTaskInfo task = userTask();

        ldapMembershipPropagationActions.before(task);

        assertTrue(task.getPropagationData().getAttributes().isEmpty());
        verifyNoInteractions(userDAO, groupDAO);
    }

    @Test
    public void ignoreBlankMappingLink() {
        mapping.setConnObjectLink(" ");
        PropagationTaskInfo task = userTask();

        ldapMembershipPropagationActions.before(task);

        assertTrue(task.getPropagationData().getAttributes().isEmpty());
        verifyNoInteractions(userDAO, groupDAO);
    }

    @Test
    public void missingUserThrows() {
        when(userDAO.findById(USER_KEY)).thenReturn(Optional.empty());
        PropagationTaskInfo task = userTask();

        assertThrows(NotFoundException.class, () -> ldapMembershipPropagationActions.before(task));
        verifyNoInteractions(groupDAO);
    }
}
