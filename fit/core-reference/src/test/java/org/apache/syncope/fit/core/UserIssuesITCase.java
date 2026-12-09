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

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.ws.rs.HttpMethod;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.apache.cxf.jaxrs.client.WebClient;
import org.apache.syncope.client.lib.SyncopeClient;
import org.apache.syncope.common.keymaster.client.api.StandardConfParams;
import org.apache.syncope.common.lib.Attr;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.policy.DefaultPasswordRuleConf;
import org.apache.syncope.common.lib.policy.PasswordPolicyTO;
import org.apache.syncope.common.lib.request.AttrPatch;
import org.apache.syncope.common.lib.request.GroupCR;
import org.apache.syncope.common.lib.request.MembershipUR;
import org.apache.syncope.common.lib.request.PasswordPatch;
import org.apache.syncope.common.lib.request.ResourceAR;
import org.apache.syncope.common.lib.request.ResourceDR;
import org.apache.syncope.common.lib.request.StatusR;
import org.apache.syncope.common.lib.request.StringPatchItem;
import org.apache.syncope.common.lib.request.StringReplacePatchItem;
import org.apache.syncope.common.lib.request.UserCR;
import org.apache.syncope.common.lib.request.UserUR;
import org.apache.syncope.common.lib.to.AnyTypeClassTO;
import org.apache.syncope.common.lib.to.ConnObject;
import org.apache.syncope.common.lib.to.ExecTO;
import org.apache.syncope.common.lib.to.GroupTO;
import org.apache.syncope.common.lib.to.ImplementationTO;
import org.apache.syncope.common.lib.to.Item;
import org.apache.syncope.common.lib.to.Mapping;
import org.apache.syncope.common.lib.to.MembershipTO;
import org.apache.syncope.common.lib.to.PlainSchemaTO;
import org.apache.syncope.common.lib.to.PropagationStatus;
import org.apache.syncope.common.lib.to.PropagationTaskTO;
import org.apache.syncope.common.lib.to.Provision;
import org.apache.syncope.common.lib.to.ProvisioningResult;
import org.apache.syncope.common.lib.to.PullTaskTO;
import org.apache.syncope.common.lib.to.PushTaskTO;
import org.apache.syncope.common.lib.to.RealmTO;
import org.apache.syncope.common.lib.to.ReconStatus;
import org.apache.syncope.common.lib.to.ResourceTO;
import org.apache.syncope.common.lib.to.RoleTO;
import org.apache.syncope.common.lib.to.SchemaTO;
import org.apache.syncope.common.lib.to.UserTO;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.common.lib.types.AttrSchemaType;
import org.apache.syncope.common.lib.types.CipherAlgorithm;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.lib.types.ExecStatus;
import org.apache.syncope.common.lib.types.IdMImplementationType;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.IdRepoImplementationType;
import org.apache.syncope.common.lib.types.ImplementationEngine;
import org.apache.syncope.common.lib.types.MappingPurpose;
import org.apache.syncope.common.lib.types.MatchingRule;
import org.apache.syncope.common.lib.types.PatchOperation;
import org.apache.syncope.common.lib.types.PolicyType;
import org.apache.syncope.common.lib.types.ResourceAssociationAction;
import org.apache.syncope.common.lib.types.ResourceDeassociationAction;
import org.apache.syncope.common.lib.types.ResourceOperation;
import org.apache.syncope.common.lib.types.SchemaType;
import org.apache.syncope.common.lib.types.StatusRType;
import org.apache.syncope.common.lib.types.TaskType;
import org.apache.syncope.common.lib.types.UnmatchingRule;
import org.apache.syncope.common.rest.api.RESTHeaders;
import org.apache.syncope.common.rest.api.batch.BatchResponseItem;
import org.apache.syncope.common.rest.api.beans.AnyQuery;
import org.apache.syncope.common.rest.api.beans.RealmQuery;
import org.apache.syncope.common.rest.api.beans.ReconQuery;
import org.apache.syncope.common.rest.api.beans.TaskQuery;
import org.apache.syncope.common.rest.api.service.UserService;
import org.apache.syncope.core.provisioning.api.serialization.POJOHelper;
import org.apache.syncope.core.provisioning.java.propagation.DBPasswordPropagationActions;
import org.apache.syncope.core.provisioning.java.propagation.GenerateRandomPasswordPropagationActions;
import org.apache.syncope.core.provisioning.java.propagation.LDAPPasswordPropagationActions;
import org.apache.syncope.fit.AbstractITCase;
import org.identityconnectors.framework.common.objects.Name;
import org.identityconnectors.framework.common.objects.OperationalAttributes;
import org.identityconnectors.framework.common.objects.Uid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

public class UserIssuesITCase extends AbstractITCase {

    @BeforeAll
    public static void testPropagationActionsSetup() {
        ImplementationTO propagationActions = null;
        try {
            propagationActions = IMPLEMENTATION_SERVICE.read(
                    IdMImplementationType.PROPAGATION_ACTIONS, LDAPPasswordPropagationActions.class.getSimpleName());
        } catch (SyncopeClientException e) {
            if (e.getType().getResponseStatus() == Response.Status.NOT_FOUND) {
                propagationActions = new ImplementationTO();
                propagationActions.setKey(LDAPPasswordPropagationActions.class.getSimpleName());
                propagationActions.setEngine(ImplementationEngine.JAVA);
                propagationActions.setType(IdMImplementationType.PROPAGATION_ACTIONS);
                propagationActions.setBody(LDAPPasswordPropagationActions.class.getName());
                Response response = IMPLEMENTATION_SERVICE.create(propagationActions);
                propagationActions = IMPLEMENTATION_SERVICE.read(
                        propagationActions.getType(), response.getHeaderString(RESTHeaders.RESOURCE_KEY));
            }
        }
        assertNotNull(propagationActions);
    }

    @Test
    public void issue186() {
        // 1. create an user with strict mandatory attributes only
        UserCR userCR = new UserCR();
        userCR.setRealm(SyncopeConstants.ROOT_REALM);
        String userId = getUUIDString() + "issue186@syncope.apache.org";
        userCR.setUsername(userId);
        userCR.setPassword(DEFAULT_PASSWORD);

        userCR.getPlainAttrs().add(attr("userId", userId));
        userCR.getPlainAttrs().add(attr("fullname", userId));
        userCR.getPlainAttrs().add(attr("surname", userId));

        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);
        assertTrue(userTO.getResources().isEmpty());

        // 2. update assigning a resource forcing mandatory constraints: must fail with RequiredValuesMissing
        UserUR userUR = new UserUR.Builder(userTO.getKey()).
                password(new PasswordPatch.Builder().value("newPassword123").build()).
                resource(new StringPatchItem.Builder().
                        operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_WS2).build()).
                build();

        try {
            userTO = updateUser(userUR).getEntity();
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.RequiredValuesMissing, e.getType());
        }

        // 3. update assigning a resource NOT forcing mandatory constraints
        // AND priority: must fail with PropagationException
        userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(new PasswordPatch.Builder().value("newPassword123").build());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_WS1).build());

        ProvisioningResult<UserTO> result = updateUser(userUR);
        assertNotNull(result.getPropagationStatuses().getFirst().getFailureReason());
        userTO = result.getEntity();

        // 4. update assigning a resource NOT forcing mandatory constraints
        // BUT not priority: must succeed
        userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(new PasswordPatch.Builder().value("newPassword123456").build());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_CSV).build());

        updateUser(userUR);
    }

    @Test
    public void issue213() {
        UserCR userCR = UserITCase.getUniqueSample("issue213@syncope.apache.org");
        userCR.getResources().add(RESOURCE_NAME_TESTDB);

        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);
        assertEquals(1, userTO.getResources().size());

        JdbcTemplate jdbcTemplate = new JdbcTemplate(testDataSource);
        String username = queryForObject(
                jdbcTemplate, MAX_WAIT_SECONDS, "SELECT id FROM test WHERE id=?", String.class, userTO.getUsername());
        assertEquals(userTO.getUsername(), username);

        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.getResources().add(
                new StringPatchItem.Builder().operation(PatchOperation.DELETE).value(RESOURCE_NAME_TESTDB).build());

        userTO = updateUser(userUR).getEntity();
        assertTrue(userTO.getResources().isEmpty());

        Exception exception = null;
        try {
            jdbcTemplate.queryForObject("SELECT id FROM test WHERE id=?", String.class, userTO.getUsername());
        } catch (EmptyResultDataAccessException e) {
            exception = e;
        }
        assertNotNull(exception);
    }

    @Test
    public void issue234() {
        UserCR inUserTO = UserITCase.getUniqueSample("issue234@syncope.apache.org");
        inUserTO.getResources().add(RESOURCE_NAME_LDAP);

        UserTO userTO = createUser(inUserTO).getEntity();
        assertNotNull(userTO);

        UserUR userUR = new UserUR();

        userUR.setKey(userTO.getKey());
        userUR.setUsername(new StringReplacePatchItem.Builder().value('1' + userTO.getUsername()).build());

        userTO = updateUser(userUR).getEntity();
        assertNotNull(userTO);
        assertEquals('1' + inUserTO.getUsername(), userTO.getUsername());
    }

    @Test
    public void issue280() {
        UserCR userCR = UserITCase.getUniqueSample("issue280@syncope.apache.org");
        userCR.getResources().clear();
        userCR.getMemberships().clear();

        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(new PasswordPatch.Builder().onSyncope(false).
                resource(RESOURCE_NAME_TESTDB).value("123password").build());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_TESTDB).build());

        ProvisioningResult<UserTO> result = updateUser(userUR);
        assertNotNull(result);

        List<PropagationStatus> propagations = result.getPropagationStatuses();
        assertNotNull(propagations);
        assertEquals(1, propagations.size());

        assertEquals(ExecStatus.SUCCESS, propagations.getFirst().getStatus());

        String resource = propagations.getFirst().getResource();
        assertEquals(RESOURCE_NAME_TESTDB, resource);
    }

    @Test
    public void issue281() {
        UserCR userCR = UserITCase.getUniqueSample("issue281@syncope.apache.org");
        userCR.getResources().clear();
        userCR.getMemberships().clear();
        userCR.getResources().add(RESOURCE_NAME_CSV);

        ProvisioningResult<UserTO> result = createUser(userCR);
        assertNotNull(result);

        List<PropagationStatus> propagations = result.getPropagationStatuses();
        assertNotNull(propagations);
        assertEquals(1, propagations.size());
        assertNotEquals(ExecStatus.SUCCESS, propagations.getFirst().getStatus());

        String resource = propagations.getFirst().getResource();
        assertEquals(RESOURCE_NAME_CSV, resource);
    }

    @Test
    public void issue288() {
        UserCR userTO = UserITCase.getSample("issue288@syncope.apache.org");
        userTO.getPlainAttrs().add(attr("aLong", "STRING"));

        try {
            createUser(userTO);
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.InvalidValues, e.getType());
        }
    }

    @Test
    public void issueSYNCOPE108() {
        UserCR userCR = UserITCase.getUniqueSample("syncope108@syncope.apache.org");
        userCR.getResources().clear();
        userCR.getMemberships().clear();
        userCR.getAuxClasses().add("csv");

        userCR.getMemberships().add(new MembershipTO.Builder("0626100b-a4ba-4e00-9971-86fad52a6216").build());
        userCR.getMemberships().add(new MembershipTO.Builder("ba9ed509-b1f5-48ab-a334-c8530a6422dc").build());

        userCR.getResources().add(RESOURCE_NAME_CSV);

        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);
        assertEquals(2, userTO.getMemberships().size());
        assertEquals(1, userTO.getResources().size());

        ConnObject connObjectTO =
                RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_CSV, AnyTypeKind.USER.name(), userTO.getKey());
        assertNotNull(connObjectTO);

        // -----------------------------------
        // Remove the first membership: de-provisioning shouldn't happen
        // -----------------------------------
        UserUR userUR = new UserUR.Builder(userTO.getKey()).
                membership(new MembershipUR.Builder(userTO.getMemberships().getFirst().getGroupKey()).
                        operation(PatchOperation.DELETE).build()).
                build();

        userTO = updateUser(userUR).getEntity();
        assertNotNull(userTO);
        assertEquals(1, userTO.getMemberships().size());

        connObjectTO = RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_CSV, AnyTypeKind.USER.name(), userTO.getKey());
        assertNotNull(connObjectTO);
        // -----------------------------------

        // -----------------------------------
        // Remove the resource assigned directly: de-provisioning shouldn't happen
        // -----------------------------------
        userUR = new UserUR();
        userUR.setKey(userTO.getKey());

        userUR.getResources().add(new StringPatchItem.Builder().operation(PatchOperation.DELETE).
                value(userTO.getResources().iterator().next()).build());

        userTO = updateUser(userUR).getEntity();
        assertNotNull(userTO);
        assertEquals(1, userTO.getMemberships().size());
        assertFalse(userTO.getResources().isEmpty());

        connObjectTO = RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_CSV, AnyTypeKind.USER.name(), userTO.getKey());
        assertNotNull(connObjectTO);
        // -----------------------------------

        // -----------------------------------
        // Remove the first membership: de-provisioning should happen
        // -----------------------------------
        userUR = new UserUR.Builder(userTO.getKey()).
                membership(new MembershipUR.Builder(userTO.getMemberships().getFirst().getGroupKey()).
                        operation(PatchOperation.DELETE).build()).
                build();

        userTO = updateUser(userUR).getEntity();
        assertNotNull(userTO);
        assertTrue(userTO.getMemberships().isEmpty());
        assertTrue(userTO.getResources().isEmpty());

        try {
            RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_CSV, AnyTypeKind.USER.name(), userTO.getKey());
            fail("Read should not succeed");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.NotFound, e.getType());
        }
    }

    @Test
    public void issueSYNCOPE185() {
        // 1. create user with LDAP resource, successfully propagated
        UserCR userCR = UserITCase.getSample("syncope185@syncope.apache.org");
        userCR.getResources().add(RESOURCE_NAME_LDAP);

        ProvisioningResult<UserTO> result = createUser(userCR);
        assertNotNull(result);
        assertFalse(result.getPropagationStatuses().isEmpty());
        assertEquals(RESOURCE_NAME_LDAP, result.getPropagationStatuses().getFirst().getResource());
        assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
        UserTO userTO = result.getEntity();

        // 2. delete this user
        USER_SERVICE.delete(userTO.getKey());

        // 3. try (and fail) to find this user on the external LDAP resource
        try {
            RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), userTO.getKey());
            fail("This entry should not be present on this resource");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.NotFound, e.getType());
        }
    }

    @Test()
    public void issueSYNCOPE51() {
        String originalCA = confParamOps.get(SyncopeConstants.MASTER_DOMAIN,
                StandardConfParams.PASSWORD_CIPHER_ALGORITHM, null, String.class);
        confParamOps.set(SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_CIPHER_ALGORITHM, "MD5");

        UserCR userCR = UserITCase.getSample("syncope51@syncope.apache.org");
        userCR.setPassword("password");

        try {
            createUser(userCR);
            fail("Create user should not succeed");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.NotFound, e.getType());
            assertTrue(e.getElements().iterator().next().contains("MD5"));
        } finally {
            confParamOps.set(SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_CIPHER_ALGORITHM, originalCA);
        }
    }

    @Test
    public void issueSYNCOPE266() {
        UserCR userCR = UserITCase.getUniqueSample("syncope266@apache.org");
        userCR.getResources().clear();

        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());

        // this resource has not a mapping for Password
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_UPDATE).build());

        userTO = updateUser(userUR).getEntity();
        assertNotNull(userTO);
    }

    @Test
    public void issueSYNCOPE279() {
        UserCR userCR = UserITCase.getUniqueSample("syncope279@apache.org");
        userCR.getResources().clear();
        userCR.getResources().add(RESOURCE_NAME_TIMEOUT);
        ProvisioningResult<UserTO> result = createUser(userCR);
        assertEquals(RESOURCE_NAME_TIMEOUT, result.getPropagationStatuses().getFirst().getResource());
        assertNotNull(result.getPropagationStatuses().getFirst().getFailureReason());
        assertEquals(ExecStatus.FAILURE, result.getPropagationStatuses().getFirst().getStatus());
    }

    @Test
    public void issueSYNCOPE122() throws JsonProcessingException {
        // 1. create user on testdb and testdb2
        UserCR userCR = UserITCase.getUniqueSample("syncope122@apache.org");
        userCR.getResources().clear();

        userCR.getResources().add(RESOURCE_NAME_TESTDB);
        userCR.getResources().add(RESOURCE_NAME_TESTDB2);

        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);
        assertTrue(userTO.getResources().contains(RESOURCE_NAME_TESTDB));
        assertTrue(userTO.getResources().contains(RESOURCE_NAME_TESTDB2));

        String pwdOnSyncope = getPassword(userTO.getKey());

        ConnObject userOnDb = RESOURCE_SERVICE.readConnObject(
                RESOURCE_NAME_TESTDB, AnyTypeKind.USER.name(), userTO.getKey());
        Attr pwdOnTestDbAttr = userOnDb.getAttr(OperationalAttributes.PASSWORD_NAME).orElseThrow();
        assertNotNull(pwdOnTestDbAttr);
        assertNotNull(pwdOnTestDbAttr.getValues());
        assertFalse(pwdOnTestDbAttr.getValues().isEmpty());
        String pwdOnTestDb = pwdOnTestDbAttr.getValues().getFirst();

        ConnObject userOnDb2 = RESOURCE_SERVICE.readConnObject(
                RESOURCE_NAME_TESTDB2, AnyTypeKind.USER.name(), userTO.getKey());
        Attr pwdOnTestDb2Attr = userOnDb2.getAttr(OperationalAttributes.PASSWORD_NAME).orElseThrow();
        assertNotNull(pwdOnTestDb2Attr);
        assertNotNull(pwdOnTestDb2Attr.getValues());
        assertFalse(pwdOnTestDb2Attr.getValues().isEmpty());
        String pwdOnTestDb2 = pwdOnTestDb2Attr.getValues().getFirst();

        // 2. request to change password only on testdb (no Syncope, no testdb2)
        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(new PasswordPatch.Builder().value(UUID.randomUUID().toString()).onSyncope(false).
                resource(RESOURCE_NAME_TESTDB).build());

        ProvisioningResult<UserTO> result = updateUser(userUR);
        userTO = result.getEntity();

        // 3a. Chech that only a single propagation took place
        assertNotNull(result.getPropagationStatuses());
        assertEquals(1, result.getPropagationStatuses().size());
        assertEquals(RESOURCE_NAME_TESTDB, result.getPropagationStatuses().getFirst().getResource());

        // 3b. verify that password hasn't changed on Syncope
        assertEquals(pwdOnSyncope, getPassword(userTO.getKey()));

        // 3c. verify that password *has* changed on testdb
        userOnDb = RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_TESTDB, AnyTypeKind.USER.name(), userTO.getKey());
        Attr pwdOnTestDbAttrAfter = userOnDb.getAttr(OperationalAttributes.PASSWORD_NAME).orElseThrow();
        assertNotNull(pwdOnTestDbAttrAfter);
        assertNotNull(pwdOnTestDbAttrAfter.getValues());
        assertFalse(pwdOnTestDbAttrAfter.getValues().isEmpty());
        assertNotEquals(pwdOnTestDb, pwdOnTestDbAttrAfter.getValues().getFirst());

        // 3d. verify that password hasn't changed on testdb2
        userOnDb2 = RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_TESTDB2, AnyTypeKind.USER.name(), userTO.getKey());
        Attr pwdOnTestDb2AttrAfter = userOnDb2.getAttr(OperationalAttributes.PASSWORD_NAME).orElseThrow();
        assertNotNull(pwdOnTestDb2AttrAfter);
        assertNotNull(pwdOnTestDb2AttrAfter.getValues());
        assertFalse(pwdOnTestDb2AttrAfter.getValues().isEmpty());
        assertEquals(pwdOnTestDb2, pwdOnTestDb2AttrAfter.getValues().getFirst());
    }

    @Test
    public void issueSYNCOPE136AES() {
        // 1. read configured cipher algorithm in order to be able to restore it at the end of test
        String origpwdCipherAlgo = confParamOps.get(SyncopeConstants.MASTER_DOMAIN,
                StandardConfParams.PASSWORD_CIPHER_ALGORITHM, null, String.class);

        // 2. set AES password cipher algorithm
        confParamOps.set(SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_CIPHER_ALGORITHM, "AES");

        UserTO userTO = null;
        try {
            // 3. create user with no resources
            UserCR userCR = UserITCase.getUniqueSample("syncope136_AES@apache.org");
            userCR.getResources().clear();

            userTO = createUser(userCR).getEntity();
            assertNotNull(userTO);

            // 4. update user, assign a propagation priority resource but don't provide any password
            UserUR userUR = new UserUR();
            userUR.setKey(userTO.getKey());
            userUR.getResources().add(new StringPatchItem.Builder().
                    operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_LDAP).build());
            userUR.setPassword(new PasswordPatch.Builder().onSyncope(false).resource(RESOURCE_NAME_LDAP).build());

            ProvisioningResult<UserTO> result = updateUser(userUR);
            assertNotNull(result);
            userTO = result.getEntity();
            assertNotNull(userTO);

            // 5. verify that propagation was successful
            List<PropagationStatus> props = result.getPropagationStatuses();
            assertNotNull(props);
            assertEquals(1, props.size());
            PropagationStatus prop = props.getFirst();
            assertNotNull(prop);
            assertEquals(RESOURCE_NAME_LDAP, prop.getResource());
            assertEquals(ExecStatus.SUCCESS, prop.getStatus());
        } finally {
            // restore initial cipher algorithm
            confParamOps.set(
                    SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_CIPHER_ALGORITHM, origpwdCipherAlgo);

            if (userTO != null) {
                deleteUser(userTO.getKey());
            }
        }
    }

    @Test
    public void issueSYNCOPE136Random() {
        // 1. create user with no resources
        UserCR userCR = UserITCase.getUniqueSample("syncope136_Random@apache.org");
        userCR.getResources().clear();
        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        // 2. update user, assign a propagation priority resource but don't provide any password
        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_LDAP).build());
        userUR.setPassword(new PasswordPatch.Builder().onSyncope(false).resource(RESOURCE_NAME_LDAP).build());

        ProvisioningResult<UserTO> result = updateUser(userUR);
        assertNotNull(result);

        // 3. verify that propagation was successful
        List<PropagationStatus> props = result.getPropagationStatuses();
        assertNotNull(props);
        assertEquals(1, props.size());
        PropagationStatus prop = props.getFirst();
        assertNotNull(prop);
        assertEquals(RESOURCE_NAME_LDAP, prop.getResource());
        assertEquals(ExecStatus.SUCCESS, prop.getStatus());
    }

    @Test
    public void issueSYNCOPE265() {
        String[] userKeys = {
            "1417acbe-cbf6-4277-9372-e75e04f97000",
            "74cd8ece-715a-44a4-a736-e17b46c4e7e6",
            "b3cbc78d-32e6-4bd4-92e0-bbe07566a2ee",
            "c9b2dec2-00a7-4855-97c0-d854842b4b24",
            "823074dc-d280-436d-a7dd-07399fae48ec" };

        for (String userKey : userKeys) {
            UserUR userUR = new UserUR();
            userUR.setKey(userKey);
            userUR.getPlainAttrs().add(attrAddReplacePatch("ctype", "a type"));
            UserTO userTO = updateUser(userUR).getEntity();
            assertEquals("a type", userTO.getPlainAttr("ctype").orElseThrow().getValues().getFirst());
        }
    }

    @Test
    public void issueSYNCOPE354() {
        // change resource-ldap group mapping for including uniqueMember (need for assertions below)
        ResourceTO ldap = RESOURCE_SERVICE.read(RESOURCE_NAME_LDAP);
        ldap.getProvision(AnyTypeKind.GROUP.name()).orElseThrow().getMapping().getItems().stream().
                filter(item -> ("description".equals(item.getExtAttrName()))).
                forEach(item -> item.setExtAttrName("uniqueMember"));
        RESOURCE_SERVICE.update(ldap);

        // 1. create group with LDAP resource
        GroupCR groupCR = new GroupCR();
        groupCR.setName("SYNCOPE354-" + getUUIDString());
        groupCR.setRealm("/");
        groupCR.getResources().add(RESOURCE_NAME_LDAP);

        GroupTO groupTO = createGroup(groupCR).getEntity();
        assertNotNull(groupTO);

        // 2. create user with LDAP resource and membership of the above group
        UserCR userCR = UserITCase.getUniqueSample("syncope354@syncope.apache.org");
        userCR.getResources().add(RESOURCE_NAME_LDAP);
        userCR.getMemberships().add(new MembershipTO.Builder(groupTO.getKey()).build());

        UserTO userTO = createUser(userCR).getEntity();
        assertTrue(userTO.getResources().contains(RESOURCE_NAME_LDAP));
        assertNotNull(RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), userTO.getKey()));

        // 3. read group on resource, check that user DN is included in uniqueMember
        ConnObject connObj = RESOURCE_SERVICE.readConnObject(
                RESOURCE_NAME_LDAP, AnyTypeKind.GROUP.name(), groupTO.getKey());
        assertNotNull(connObj);
        assertTrue(connObj.getAttr("uniqueMember").orElseThrow().getValues().
                contains("uid=" + userTO.getUsername() + ",ou=people,o=isp"));

        // 4. remove membership
        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.getMemberships().add(new MembershipUR.Builder(userTO.getMemberships().getFirst().getGroupKey()).
                operation(PatchOperation.DELETE).build());

        userTO = updateUser(userUR).getEntity();
        assertTrue(userTO.getResources().contains(RESOURCE_NAME_LDAP));

        // 5. read group on resource, check that user DN was removed from uniqueMember
        connObj = RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.GROUP.name(), groupTO.getKey());
        assertNotNull(connObj);
        assertFalse(connObj.getAttr("uniqueMember").orElseThrow().getValues().
                contains("uid=" + userTO.getUsername() + ",ou=people,o=isp"));

        // 6. user has still the LDAP resource assigned - SYNCOPE-1222
        userTO = USER_SERVICE.read(userTO.getKey());
        assertTrue(userTO.getResources().contains(RESOURCE_NAME_LDAP));
        assertNotNull(RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), userTO.getKey()));

        // 7. restore original resource-ldap group mapping
        ldap.getProvision(AnyTypeKind.GROUP.name()).orElseThrow().getMapping().getItems().stream().
                filter(item -> "uniqueMember".equals(item.getExtAttrName())).
                forEach(item -> item.setExtAttrName("description"));
        RESOURCE_SERVICE.update(ldap);
    }

    @Test
    public void issueSYNCOPE357() throws IOException {
        // 1. create group with LDAP resource
        GroupCR groupCR = new GroupCR();
        groupCR.setName("SYNCOPE357-" + getUUIDString());
        groupCR.setRealm(SyncopeConstants.ROOT_REALM);
        groupCR.getResources().add(RESOURCE_NAME_LDAP);

        GroupTO groupTO = createGroup(groupCR).getEntity();
        assertNotNull(groupTO);

        // 2. create user with membership of the above group
        UserCR userCR = UserITCase.getUniqueSample("syncope357@syncope.apache.org");
        userCR.getPlainAttrs().add(attr("obscure", "valueToBeObscured"));
        userCR.getPlainAttrs().add(attr("photo", Base64.getEncoder().encodeToString(
                getClass().getResourceAsStream("/favicon.jpg").readAllBytes())));
        userCR.getMemberships().add(new MembershipTO.Builder(groupTO.getKey()).build());

        UserTO userTO = createUser(userCR).getEntity();
        assertTrue(userTO.getResources().contains(RESOURCE_NAME_LDAP));
        assertNotNull(userTO.getPlainAttr("obscure"));
        assertNotNull(userTO.getPlainAttr("photo"));

        // 3. read user on resource
        ConnObject connObj = RESOURCE_SERVICE.readConnObject(
                RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), userTO.getKey());
        assertNotNull(connObj);
        Attr registeredAddress = connObj.getAttr("registeredAddress").orElseThrow();
        assertEquals(userTO.getPlainAttr("obscure").orElseThrow().getValues(), registeredAddress.getValues());
        Attr jpegPhoto = connObj.getAttr("jpegPhoto").orElseThrow();
        assertEquals(
                userTO.getPlainAttr("photo").orElseThrow().getValues().getFirst(),
                jpegPhoto.getValues().getFirst());

        // 4. remove group
        GROUP_SERVICE.delete(groupTO.getKey());

        // 5. try to read user on resource: fail
        try {
            RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), userTO.getKey());
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.NotFound, e.getType());
        }
    }

    @Test
    public void issueSYNCOPE383() {
        // 1. create user without resources
        UserCR userCR = UserITCase.getUniqueSample("syncope383@apache.org");
        userCR.getResources().clear();
        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        // 2. assign resource without specifying a new pwd and check propagation failure
        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_TESTDB).build());

        ProvisioningResult<UserTO> result = updateUser(userUR);
        assertNotNull(result);
        userTO = result.getEntity();
        assertEquals(RESOURCE_NAME_TESTDB, userTO.getResources().iterator().next());
        assertNotEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
        assertNotNull(result.getPropagationStatuses().getFirst().getFailureReason());
        userTO = result.getEntity();

        // 3. request to change password only on testdb
        userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(
                new PasswordPatch.Builder().value(getUUIDString() + "abbcbcbddd123").resource(RESOURCE_NAME_TESTDB).
                        build());

        result = updateUser(userUR);
        assertEquals(RESOURCE_NAME_TESTDB, userTO.getResources().iterator().next());
        assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
    }

    @Test
    public void issueSYNCOPE402() {
        // 1. create an user with strict mandatory attributes only
        UserCR userCR = new UserCR();
        userCR.setRealm(SyncopeConstants.ROOT_REALM);
        String userId = getUUIDString() + "syncope402@syncope.apache.org";
        userCR.setUsername(userId);
        userCR.setPassword(DEFAULT_PASSWORD);

        userCR.getPlainAttrs().add(attr("userId", userId));
        userCR.getPlainAttrs().add(attr("fullname", userId));
        userCR.getPlainAttrs().add(attr("surname", userId));

        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);
        assertTrue(userTO.getResources().isEmpty());

        // 2. update assigning a resource NOT forcing mandatory constraints
        // AND priority: must fail with PropagationException
        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(new PasswordPatch.Builder().value("newPassword123").build());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_WS1).build());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_TESTDB).build());
        ProvisioningResult<UserTO> result = updateUser(userUR);

        PropagationStatus ws1PropagationStatus = result.getPropagationStatuses().stream().
                filter(propStatus -> RESOURCE_NAME_WS1.equals(propStatus.getResource())).
                findFirst().orElse(null);
        assertNotNull(ws1PropagationStatus);
        assertEquals(RESOURCE_NAME_WS1, ws1PropagationStatus.getResource());
        assertNotNull(ws1PropagationStatus.getFailureReason());
        assertEquals(ExecStatus.FAILURE, ws1PropagationStatus.getStatus());
    }

    @Test
    public void issueSYNCOPE420() throws IOException {
        ImplementationTO logicActions;
        try {
            logicActions = IMPLEMENTATION_SERVICE.read(
                    IdRepoImplementationType.LOGIC_ACTIONS, "DoubleValueLogicActions");
        } catch (SyncopeClientException e) {
            logicActions = new ImplementationTO();
            logicActions.setKey("DoubleValueLogicActions");
            logicActions.setEngine(ImplementationEngine.GROOVY);
            logicActions.setType(IdRepoImplementationType.LOGIC_ACTIONS);
            logicActions.setBody(new String(
                    getClass().getResourceAsStream("/DoubleValueLogicActions.groovy").readAllBytes(),
                    StandardCharsets.UTF_8));
            Response response = IMPLEMENTATION_SERVICE.create(logicActions);
            logicActions = IMPLEMENTATION_SERVICE.read(
                    logicActions.getType(), response.getHeaderString(RESTHeaders.RESOURCE_KEY));
        }
        assertNotNull(logicActions);

        RealmTO realm = REALM_SERVICE.search(new RealmQuery.Builder().fiql("name==two").build()).getResult().getFirst();
        assertNotNull(realm);
        realm.getActions().add(logicActions.getKey());
        REALM_SERVICE.update(realm);

        UserCR userCR = UserITCase.getUniqueSample("syncope420@syncope.apache.org");
        userCR.setRealm(realm.getFullPath());
        userCR.getPlainAttrs().add(attr("makeItDouble", "3"));

        UserTO userTO = createUser(userCR).getEntity();
        assertEquals("6", userTO.getPlainAttr("makeItDouble").orElseThrow().getValues().getFirst());

        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.getPlainAttrs().add(attrAddReplacePatch("makeItDouble", "7"));

        userTO = updateUser(userUR).getEntity();
        assertEquals("14", userTO.getPlainAttr("makeItDouble").orElseThrow().getValues().getFirst());
    }

    @Test
    public void issueSYNCOPE426() {
        UserCR userCR = UserITCase.getUniqueSample("syncope426@syncope.apache.org");
        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(new PasswordPatch.Builder().value("anotherPassword123").build());
        userTO = USER_SERVICE.update(userUR).readEntity(new GenericType<ProvisioningResult<UserTO>>() {
        }).getEntity();
        assertNotNull(userTO);
    }

    @Test
    public void issueSYNCOPE435() {
        // 1. create user without password
        UserCR userCR = UserITCase.getUniqueSample("syncope435@syncope.apache.org");
        userCR.setPassword(null);
        userCR.setStorePassword(false);
        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        // 2. try to update user by subscribing a resource - works but propagation is not even attempted
        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_WS1).build());

        ProvisioningResult<UserTO> result = updateUser(userUR);
        assertNotNull(result);
        userTO = result.getEntity();
        assertEquals(Set.of(RESOURCE_NAME_WS1), userTO.getResources());
        assertNotEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
        assertTrue(result.getPropagationStatuses().getFirst().getFailureReason().
                startsWith("Not attempted because there are mandatory attributes without value(s): [__PASSWORD__]"));
    }

    @Test
    public void issueSYNCOPE454() {
        // 1. create user with LDAP resource (with 'Generate password if missing' enabled)
        UserCR userCR = UserITCase.getUniqueSample("syncope454@syncope.apache.org");
        userCR.getResources().add(RESOURCE_NAME_LDAP);
        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        // 2. read resource configuration for LDAP binding
        ConnObject connObject =
                RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), userTO.getKey());

        // 3. try (and succeed) to perform simple LDAP binding with provided password ('password123')
        assertNotNull(getLdapRemoteObject(
                connObject.getAttr(Name.NAME).orElseThrow().getValues().getFirst(),
                DEFAULT_PASSWORD,
                connObject.getAttr(Name.NAME).orElseThrow().getValues().getFirst()));

        // 4. update user without any password change request
        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(new PasswordPatch());
        userUR.getPlainAttrs().add(attrAddReplacePatch("surname", "surname2"));

        USER_SERVICE.update(userUR);

        // 5. try (and succeed again) to perform simple LDAP binding: password has not changed
        assertNotNull(getLdapRemoteObject(
                connObject.getAttr(Name.NAME).orElseThrow().getValues().getFirst(),
                DEFAULT_PASSWORD,
                connObject.getAttr(Name.NAME).orElseThrow().getValues().getFirst()));
    }

    @Test
    public void issueSYNCOPE493() {
        // 1.  create user and check that firstname is not propagated on resource with mapping for firstname set to NONE
        UserCR userCR = UserITCase.getUniqueSample("493@test.org");
        userCR.getResources().add(RESOURCE_NAME_WS1);
        ProvisioningResult<UserTO> result = createUser(userCR);
        assertNotNull(result);
        assertEquals(1, result.getPropagationStatuses().size());
        assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
        UserTO userTO = result.getEntity();

        ConnObject actual =
                RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_WS1, AnyTypeKind.USER.name(), userTO.getKey());
        assertNotNull(actual);
        // check if mapping attribute with purpose NONE really hasn't been propagated
        assertFalse(actual.getAttr("NAME").isPresent());

        // 2.  update resource ws-target-resource-1
        ResourceTO ws1 = RESOURCE_SERVICE.read(RESOURCE_NAME_WS1);
        assertNotNull(ws1);

        Mapping ws1NewUMapping = ws1.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping();
        // change purpose from NONE to BOTH
        ws1NewUMapping.getItems().stream().
                filter(itemTO -> "firstname".equals(itemTO.getIntAttrName())).
                forEach(itemTO -> itemTO.setPurpose(MappingPurpose.BOTH));

        ws1.getProvision(AnyTypeKind.USER.name()).orElseThrow().setMapping(ws1NewUMapping);

        RESOURCE_SERVICE.update(ws1);
        ResourceTO newWs1 = RESOURCE_SERVICE.read(ws1.getKey());
        assertNotNull(newWs1);

        // check for existence
        Collection<Item> mapItems = newWs1.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping().getItems();
        assertNotNull(mapItems);
        assertEquals(7, mapItems.size());

        // 3.  update user and check firstname propagation
        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(new PasswordPatch());
        userUR.getPlainAttrs().add(attrAddReplacePatch("firstname", "firstnameNew"));

        result = updateUser(userUR);
        assertNotNull(userTO);
        assertEquals(1, result.getPropagationStatuses().size());
        assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
        userTO = result.getEntity();

        ConnObject newUser =
                RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_WS1, AnyTypeKind.USER.name(), userTO.getKey());

        assertNotNull(newUser.getAttr("NAME"));
        assertEquals("firstnameNew", newUser.getAttr("NAME").orElseThrow().getValues().getFirst());

        // 4.  restore resource ws-target-resource-1 mapping
        ws1NewUMapping = newWs1.getProvision(AnyTypeKind.USER.name()).orElseThrow().getMapping();
        // restore purpose from BOTH to NONE
        for (Item itemTO : ws1NewUMapping.getItems()) {
            if ("firstname".equals(itemTO.getIntAttrName())) {
                itemTO.setPurpose(MappingPurpose.NONE);
            }
        }

        newWs1.getProvision(AnyTypeKind.USER.name()).orElseThrow().setMapping(ws1NewUMapping);

        RESOURCE_SERVICE.update(newWs1);
    }

    @Test
    public void issueSYNCOPE505DB() throws Exception {
        // 1. create user
        UserCR userCR = UserITCase.getUniqueSample("syncope505-db@syncope.apache.org");
        userCR.setPassword("security123");
        UserTO user = createUser(userCR).getEntity();
        assertNotNull(user);
        assertTrue(user.getResources().isEmpty());

        // 2. Add DBPasswordPropagationActions
        ImplementationTO propagationActions = new ImplementationTO();
        propagationActions.setKey(DBPasswordPropagationActions.class.getSimpleName());
        propagationActions.setEngine(ImplementationEngine.JAVA);
        propagationActions.setType(IdMImplementationType.PROPAGATION_ACTIONS);
        propagationActions.setBody(DBPasswordPropagationActions.class.getName());
        Response response = IMPLEMENTATION_SERVICE.create(propagationActions);
        propagationActions = IMPLEMENTATION_SERVICE.read(
                propagationActions.getType(), response.getHeaderString(RESTHeaders.RESOURCE_KEY));
        assertNotNull(propagationActions);

        ResourceTO resourceTO = RESOURCE_SERVICE.read(RESOURCE_NAME_TESTDB);
        assertNotNull(resourceTO);
        resourceTO.getPropagationActions().add(propagationActions.getKey());
        RESOURCE_SERVICE.update(resourceTO);

        // 3. Add a db resource to the User
        UserUR userUR = new UserUR();
        userUR.setKey(user.getKey());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_TESTDB).build());

        userUR.setPassword(new PasswordPatch.Builder().onSyncope(false).resource(RESOURCE_NAME_TESTDB).build());

        user = updateUser(userUR).getEntity();
        assertNotNull(user);
        assertEquals(1, user.getResources().size());

        // 4. Check that the DB resource has the correct password
        JdbcTemplate jdbcTemplate = new JdbcTemplate(testDataSource);
        String value = jdbcTemplate.queryForObject(
                "SELECT PASSWORD FROM test WHERE ID=?", String.class, user.getUsername());
        assertEquals(encryptorManager.getInstance().encode("security123", CipherAlgorithm.SHA1), value.toUpperCase());

        // 5. Remove DBPasswordPropagationActions
        resourceTO = RESOURCE_SERVICE.read(RESOURCE_NAME_TESTDB);
        assertNotNull(resourceTO);
        resourceTO.getPropagationActions().remove(propagationActions.getKey());
        RESOURCE_SERVICE.update(resourceTO);
    }

    @Test
    public void issueSYNCOPE505LDAP() throws Exception {
        // 1. create user
        UserCR userCR = UserITCase.getUniqueSample("syncope505-ldap@syncope.apache.org");
        userCR.setPassword("security123");
        UserTO user = createUser(userCR).getEntity();
        assertNotNull(user);
        assertTrue(user.getResources().isEmpty());

        // 2. Add LDAPPasswordPropagationActions
        ResourceTO resourceTO = RESOURCE_SERVICE.read(RESOURCE_NAME_LDAP);
        assertNotNull(resourceTO);
        resourceTO.getPropagationActions().add(LDAPPasswordPropagationActions.class.getSimpleName());
        resourceTO.getPropagationActions().remove(GenerateRandomPasswordPropagationActions.class.getSimpleName());
        RESOURCE_SERVICE.update(resourceTO);

        // 3. Add a resource to the User
        UserUR userUR = new UserUR();
        userUR.setKey(user.getKey());
        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_LDAP).build());

        userUR.setPassword(new PasswordPatch.Builder().onSyncope(false).resource(RESOURCE_NAME_LDAP).build());

        user = updateUser(userUR).getEntity();
        assertNotNull(user);
        assertEquals(1, user.getResources().size());

        // 4. Check that the LDAP resource has the correct password
        ConnObject connObject =
                RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), user.getKey());

        assertNotNull(getLdapRemoteObject(
                connObject.getAttr(Name.NAME).orElseThrow().getValues().getFirst(),
                "security123",
                connObject.getAttr(Name.NAME).orElseThrow().getValues().getFirst()));

        // 5. Remove LDAPPasswordPropagationActions
        resourceTO = RESOURCE_SERVICE.read(RESOURCE_NAME_LDAP);
        assertNotNull(resourceTO);
        resourceTO.getPropagationActions().remove(LDAPPasswordPropagationActions.class.getSimpleName());
        resourceTO.getPropagationActions().addFirst(GenerateRandomPasswordPropagationActions.class.getSimpleName());
        RESOURCE_SERVICE.update(resourceTO);
    }

    @Test
    public void issueSYNCOPE391() throws JsonProcessingException {
        assumeFalse(IS_EXT_SEARCH_ENABLED);

        // 1. create user on Syncope with null password
        UserCR userCR = UserITCase.getUniqueSample("syncope391@syncope.apache.org");
        userCR.setPassword(null);
        userCR.setStorePassword(false);

        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);
        assertNull(getPassword(userTO.getKey()));

        // 2. create existing user on csv and check that password on Syncope is null and that password on resource
        // doesn't change
        userCR = new UserCR();
        userCR.setRealm(SyncopeConstants.ROOT_REALM);
        userCR.setPassword(null);
        userCR.setStorePassword(false);
        userCR.setUsername("syncope391@syncope.apache.org");
        userCR.getPlainAttrs().add(attr("fullname", "fullname"));
        userCR.getPlainAttrs().add(attr("firstname", "nome0"));
        userCR.getPlainAttrs().add(attr("surname", "cognome0"));
        userCR.getPlainAttrs().add(attr("userId", "syncope391@syncope.apache.org"));
        userCR.getPlainAttrs().add(attr("email", "syncope391@syncope.apache.org"));
        userCR.getAuxClasses().add("csv");
        userCR.getResources().add(RESOURCE_NAME_CSV);

        userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        ConnObject connObjectTO =
                RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_CSV, AnyTypeKind.USER.name(), userTO.getKey());
        assertNotNull(connObjectTO);

        // check if password has not changed
        assertEquals(
                "password0",
                connObjectTO.getAttr(OperationalAttributes.PASSWORD_NAME).orElseThrow().getValues().getFirst());
        assertNull(getPassword(userTO.getKey()));

        // 3. create user with not null password and propagate onto resource-csv, specify not to save password on
        // Syncope local storage
        userCR = UserITCase.getUniqueSample("syncope391@syncope.apache.org");
        userCR.setPassword("passwordTESTNULL1");
        userCR.setStorePassword(false);
        userCR.getAuxClasses().add("csv");
        userCR.getResources().add(RESOURCE_NAME_CSV);

        userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        connObjectTO =
                RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_CSV, AnyTypeKind.USER.name(), userTO.getKey());
        assertNotNull(connObjectTO);

        // check if password has been propagated and that saved user's password is null
        assertEquals(
                "passwordTESTNULL1",
                connObjectTO.getAttr(OperationalAttributes.PASSWORD_NAME).orElseThrow().getValues().getFirst());
        assertNull(getPassword(userTO.getKey()));

        // 4. create user and propagate password on resource-csv and on Syncope local storage
        userCR = UserITCase.getUniqueSample("syncope391@syncope.apache.org");
        userCR.setPassword("passwordTESTNULL1");
        userCR.getAuxClasses().add("csv");
        userCR.getResources().add(RESOURCE_NAME_CSV);

        // storePassword true by default
        userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        connObjectTO = RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_CSV, AnyTypeKind.USER.name(), userTO.getKey());
        assertNotNull(connObjectTO);

        // check if password has been correctly propagated on Syncope and resource-csv as usual
        assertEquals(
                "passwordTESTNULL1",
                connObjectTO.getAttr(OperationalAttributes.PASSWORD_NAME).orElseThrow().getValues().getFirst());
        SyncopeClient.Self self = CLIENT_FACTORY.create(userTO.getUsername(), "passwordTESTNULL1").self();
        assertNotNull(self);

        // 4. add password policy to resource with passwordNotStore to false --> must store password
        ResourceTO csv = RESOURCE_SERVICE.read(RESOURCE_NAME_CSV);
        assertNotNull(csv);
        try {
            csv.setPasswordPolicy("55e5de0b-c79c-4e66-adda-251b6fb8579a");
            RESOURCE_SERVICE.update(csv);
            csv = RESOURCE_SERVICE.read(RESOURCE_NAME_CSV);
            assertEquals("55e5de0b-c79c-4e66-adda-251b6fb8579a", csv.getPasswordPolicy());

            userCR = UserITCase.getUniqueSample("syncope391@syncope.apache.org");
            userCR.setPassword(null);
            userCR.setStorePassword(false);
            userCR.getAuxClasses().add("csv");
            userCR.getResources().add(RESOURCE_NAME_CSV);

            createUser(userCR);
            fail("This should not happen");
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.InvalidUser, e.getType());
            assertTrue(e.getMessage().contains("Password mandatory"));
        } finally {
            // resource csv with null password policy
            csv.setPasswordPolicy(null);
            RESOURCE_SERVICE.update(csv);
        }
    }

    @Test
    public void issueSYNCOPE647() {
        UserCR userCR = UserITCase.getUniqueSample("syncope647@syncope.apache.org");
        userCR.getResources().clear();
        userCR.getMemberships().clear();
        userCR.getAuxClasses().add("csv");

        userCR.getAuxClasses().add("generic membership");
        userCR.getPlainAttrs().add(attr("postalAddress", "postalAddress"));

        userCR.getResources().add(RESOURCE_NAME_LDAP);

        UserTO actual = createUser(userCR).getEntity();
        assertNotNull(actual);
        assertNotNull(actual.getDerAttr("csvuserid"));

        ConnObject connObjectTO =
                RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), actual.getKey());
        assertNotNull(connObjectTO);
        assertEquals("postalAddress", connObjectTO.getAttr("postalAddress").orElseThrow().getValues().getFirst());

        UserUR userUR = new UserUR();
        userUR.setKey(actual.getKey());
        userUR.getPlainAttrs().add(attrAddReplacePatch("postalAddress", "newPostalAddress"));

        actual = updateUser(userUR).getEntity();

        connObjectTO = RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), actual.getKey());
        assertNotNull(connObjectTO);
        assertEquals("newPostalAddress", connObjectTO.getAttr("postalAddress").orElseThrow().getValues().getFirst());
    }

    @Test
    public void issueSYNCOPE626() {
        DefaultPasswordRuleConf ruleConf = new DefaultPasswordRuleConf();
        ruleConf.setUsernameAllowed(false);

        ImplementationTO rule = new ImplementationTO();
        rule.setKey("DefaultPasswordRuleConf" + getUUIDString());
        rule.setEngine(ImplementationEngine.JAVA);
        rule.setType(IdRepoImplementationType.PASSWORD_RULE);
        rule.setBody(POJOHelper.serialize(ruleConf));
        Response response = IMPLEMENTATION_SERVICE.create(rule);
        rule.setKey(response.getHeaderString(RESTHeaders.RESOURCE_KEY));

        PasswordPolicyTO passwordPolicy = new PasswordPolicyTO();
        passwordPolicy.setName("Password Policy for SYNCOPE-626");
        passwordPolicy.getRules().add(rule.getKey());

        passwordPolicy = createPolicy(PolicyType.PASSWORD, passwordPolicy);
        assertNotNull(passwordPolicy);

        RealmTO realm = REALM_SERVICE.search(new RealmQuery.Builder().fiql("name==two").build()).getResult().getFirst();
        String oldPasswordPolicy = realm.getPasswordPolicy();
        realm.setPasswordPolicy(passwordPolicy.getKey());
        REALM_SERVICE.update(realm);

        try {
            UserCR userCR = UserITCase.getUniqueSample("syncope626@syncope.apache.org");
            userCR.setRealm(realm.getFullPath());
            userCR.setPassword(userCR.getUsername());
            try {
                createUser(userCR);
                fail("This should not happen");
            } catch (SyncopeClientException e) {
                assertEquals(ClientExceptionType.InvalidUser, e.getType());
                assertTrue(e.getElements().iterator().next().startsWith("InvalidPassword"));
            }

            userCR.setPassword(DEFAULT_PASSWORD);
            UserTO user = createUser(userCR).getEntity();
            assertNotNull(user);
        } finally {
            realm.setPasswordPolicy(oldPasswordPolicy);
            REALM_SERVICE.update(realm);

            POLICY_SERVICE.delete(PolicyType.PASSWORD, passwordPolicy.getKey());
        }

    }

    @Test
    public void issueSYNCOPE686() {
        // 1. read configured cipher algorithm in order to be able to restore it at the end of test
        String origpwdCipherAlgo = confParamOps.get(SyncopeConstants.MASTER_DOMAIN,
                StandardConfParams.PASSWORD_CIPHER_ALGORITHM, null, String.class);

        // 2. set AES password cipher algorithm
        confParamOps.set(SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_CIPHER_ALGORITHM, "AES");

        try {
            // 3. create group with LDAP resource assigned
            GroupCR groupCR = GroupITCase.getBasicSample("syncope686");
            groupCR.getResources().add(RESOURCE_NAME_LDAP);
            GroupTO group = createGroup(groupCR).getEntity();
            assertNotNull(group);

            // 4. create user with no resources
            UserCR userCR = UserITCase.getUniqueSample("syncope686@apache.org");
            userCR.getResources().clear();

            UserTO userTO = createUser(userCR).getEntity();
            assertNotNull(userTO);

            // 5. update user with the new group, and don't provide any password
            UserUR userUR = new UserUR();
            userUR.setKey(userTO.getKey());
            userUR.getMemberships().add(new MembershipUR.Builder(group.getKey()).
                    operation(PatchOperation.ADD_REPLACE).build());

            ProvisioningResult<UserTO> result = updateUser(userUR);
            assertNotNull(result);

            // 5. verify that propagation was successful
            List<PropagationStatus> props = result.getPropagationStatuses();
            assertNotNull(props);
            assertEquals(1, props.size());
            PropagationStatus prop = props.getFirst();
            assertNotNull(prop);
            assertEquals(RESOURCE_NAME_LDAP, prop.getResource());
            assertEquals(ExecStatus.SUCCESS, prop.getStatus());
        } finally {
            // restore initial cipher algorithm
            confParamOps.set(SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_CIPHER_ALGORITHM,
                    origpwdCipherAlgo);
        }
    }

    @Test
    public void issueSYNCOPE710() {
        assumeFalse(IS_NEO4J_PERSISTENCE);

        // 1. create groups for indirect resource assignment
        GroupCR ldapGroupCR = GroupITCase.getBasicSample("syncope710.ldap");
        ldapGroupCR.getResources().add(RESOURCE_NAME_LDAP);
        GroupTO ldapGroup = createGroup(ldapGroupCR).getEntity();

        GroupCR dbGroupCR = GroupITCase.getBasicSample("syncope710.db");
        dbGroupCR.getResources().add(RESOURCE_NAME_TESTDB);
        GroupTO dbGroup = createGroup(dbGroupCR).getEntity();

        // 2. create user with memberships for the groups created above
        UserCR userCR = UserITCase.getUniqueSample("syncope710@syncope.apache.org");
        userCR.getResources().clear();
        userCR.getMemberships().clear();
        userCR.getMemberships().add(new MembershipTO.Builder(ldapGroup.getKey()).build());
        userCR.getMemberships().add(new MembershipTO.Builder(dbGroup.getKey()).build());

        ProvisioningResult<UserTO> result = createUser(userCR);
        assertEquals(2, result.getPropagationStatuses().size());
        UserTO userTO = result.getEntity();

        // 3. request to propagate password only to db
        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        userUR.setPassword(new PasswordPatch.Builder().
                onSyncope(false).resource(RESOURCE_NAME_TESTDB).value("newpassword123").build());

        result = updateUser(userUR);
        assertEquals(1, result.getPropagationStatuses().size());
        assertEquals(RESOURCE_NAME_TESTDB, result.getPropagationStatuses().getFirst().getResource());
    }

    @Test
    public void issueSYNCOPE881() {
        // 1. create group and assign LDAP
        GroupTO group = createGroup(GroupITCase.getSample("syncope881G")).getEntity();
        assertNotNull(group);
        assertNotNull(RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.GROUP.name(), group.getKey()));

        // 2. create user and assign such group
        UserCR userCR = UserITCase.getUniqueSample("syncope881U@apache.org");
        userCR.getMemberships().clear();
        userCR.getMemberships().add(new MembershipTO.Builder(group.getKey()).build());

        UserTO user = createUser(userCR).getEntity();
        assertNotNull(user);

        // 3. verify that user is in LDAP
        ConnObject connObject =
                RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_LDAP, AnyTypeKind.USER.name(), user.getKey());
        assertNotNull(connObject);
        Attr userDn = connObject.getAttr(Name.NAME).orElseThrow();
        assertNotNull(userDn);
        assertEquals(1, userDn.getValues().size());
        assertNotNull(getLdapRemoteObject(userDn.getValues().getFirst()));

        // 4. remove user
        USER_SERVICE.delete(user.getKey());

        // 5. verify that user is not in LDAP anymore
        assertNull(getLdapRemoteObject(userDn.getValues().getFirst()));
    }

    @Test
    public void issueSYNCOPE1166() {
        assumeFalse(IS_NEO4J_PERSISTENCE);

        UserCR userCR = UserITCase.getUniqueSample("syncope1166@apache.org");
        UserTO userTO = createUser(userCR).getEntity();
        assertNotNull(userTO);

        UserUR userUR = new UserUR();
        userUR.setKey(userTO.getKey());
        // resource-ldap has password mapped
        userUR.setPassword(new PasswordPatch.Builder().
                onSyncope(true).
                resource(RESOURCE_NAME_LDAP).
                value("new2Password").build());

        userUR.getResources().add(new StringPatchItem.Builder().
                operation(PatchOperation.ADD_REPLACE).value(RESOURCE_NAME_LDAP).build());

        ProvisioningResult<UserTO> result = updateUser(userUR);
        assertNotNull(result);
        assertEquals(1, result.getPropagationStatuses().size());
        assertEquals(RESOURCE_NAME_LDAP, result.getPropagationStatuses().getFirst().getResource());
        assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
    }

    @Test
    public void issueSYNCOPE1337() {
        // 0. save current cipher algorithm and set it to something salted
        String original = confParamOps.get(
                SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_CIPHER_ALGORITHM, null, String.class);

        confParamOps.set(
                SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_CIPHER_ALGORITHM,
                CipherAlgorithm.SSHA512.name());

        // 1. ensure that password policy is properly set for /even/two
        PasswordPolicyTO pwdPolicy = POLICY_SERVICE.read(PolicyType.PASSWORD, "ce93fcda-dc3a-4369-a7b0-a6108c261c85");
        assertEquals(1, pwdPolicy.getHistoryLength());

        RealmTO evenTwo = REALM_SERVICE.search(new RealmQuery.Builder().fiql("name==two").build())
                .getResult().getFirst();
        evenTwo.setPasswordPolicy(pwdPolicy.getKey());
        REALM_SERVICE.update(evenTwo);

        try {
            // 2. create user under /even/two to get password policy with history length 1
            UserCR userCR = UserITCase.getUniqueSample("syncope1337@apache.org");
            userCR.setPassword(DEFAULT_PASSWORD);
            userCR.setRealm("/even/two");
            UserTO userTO = createUser(userCR).getEntity();
            assertNotNull(userTO);

            // 3. attempt to set the same password value: fails
            UserUR req = new UserUR();
            req.setKey(userTO.getKey());
            req.setPassword(new PasswordPatch.Builder().onSyncope(true).value(DEFAULT_PASSWORD).build());
            try {
                updateUser(req);
                fail("Password update should not work");
            } catch (SyncopeClientException e) {
                assertEquals(ClientExceptionType.InvalidUser, e.getType());
                assertTrue(e.getMessage().contains("InvalidPassword"));
            }

            // 4. set another password value: works
            req.setPassword(new PasswordPatch.Builder().onSyncope(true).value("Password124").build());
            userTO = updateUser(req).getEntity();
            assertNotNull(userTO);

            // 5. set the original password value: works (history length is 1)
            req.setPassword(new PasswordPatch.Builder().onSyncope(true).value(DEFAULT_PASSWORD).build());
            userTO = updateUser(req).getEntity();
            assertNotNull(userTO);
        } finally {
            // finally revert the cipher algorithm
            confParamOps.set(SyncopeConstants.MASTER_DOMAIN, StandardConfParams.PASSWORD_CIPHER_ALGORITHM, original);
        }
    }

    @Test
    public void issueSYNCOPE1472() {
        // 1. update user rossini by assigning twice resource-testdb2 and auxiliary class csv
        UserUR userUR = new UserUR();
        userUR.setKey("1417acbe-cbf6-4277-9372-e75e04f97000");
        userUR.setPassword(new PasswordPatch.Builder()
                .onSyncope(false)
                .resource(RESOURCE_NAME_TESTDB)
                .value(DEFAULT_PASSWORD)
                .build());
        userUR.getResources().add(new StringPatchItem.Builder()
                .value(RESOURCE_NAME_TESTDB)
                .operation(PatchOperation.ADD_REPLACE)
                .build());
        userUR.getAuxClasses().add(new StringPatchItem.Builder()
                .operation(PatchOperation.ADD_REPLACE)
                .value("csv")
                .build());
        userUR.getRoles().add(new StringPatchItem.Builder()
                .operation(PatchOperation.ADD_REPLACE)
                .value("Other")
                .build());

        updateUser(userUR);
        updateUser(userUR);

        // 2. remove resources, auxiliary classes and roles
        userUR.getResources().clear();
        userUR.getResources().add(new StringPatchItem.Builder()
                .value(RESOURCE_NAME_TESTDB)
                .operation(PatchOperation.DELETE)
                .build());
        userUR.getAuxClasses().clear();
        userUR.getAuxClasses().add(new StringPatchItem.Builder()
                .value("csv")
                .operation(PatchOperation.DELETE)
                .build());
        userUR.getRoles().clear();
        userUR.getRoles().add(new StringPatchItem.Builder()
                .value("Other")
                .operation(PatchOperation.DELETE)
                .build());
        updateUser(userUR);

        UserTO userTO = USER_SERVICE.read("1417acbe-cbf6-4277-9372-e75e04f97000");
        assertFalse(userTO.getResources().contains(RESOURCE_NAME_TESTDB), "Should not contain removed resources");
        assertFalse(userTO.getAuxClasses().contains("csv"), "Should not contain removed auxiliary classes");
        assertFalse(userTO.getRoles().contains("Other"), "Should not contain removed roles");
    }

    @Test
    public void issueSYNCOPE1699() throws Exception {
        UserTO userTO = createUser(UserITCase.getUniqueSample("syncope1669@apache.org")).getEntity();

        UserUR req = new UserUR();
        req.setUsername(new StringReplacePatchItem.Builder().value("newUsername" + getUUIDString()).build());

        WebClient webClient = WebClient.create(ADDRESS + "/users/" + userTO.getKey(), ADMIN_UNAME, ADMIN_PWD, null).
                accept(MediaType.APPLICATION_JSON_TYPE).
                type(MediaType.APPLICATION_JSON_TYPE);

        Response response = webClient.invoke(HttpMethod.PATCH, MAPPER.writeValueAsString(req));
        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());

        // Key is mismatched in the path parameter and the request body.
        req.setKey(UUID.randomUUID().toString());
        response = webClient.invoke(HttpMethod.PATCH, MAPPER.writeValueAsString(req));
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), response.getStatus());

        // reading user by its username still works
        userTO = USER_SERVICE.read(req.getUsername().getValue());
        assertNotNull(userTO);
    }

    @Test
    public void issueSYNCOPE1750() {
        UserCR userCR = UserITCase.getUniqueSample("syncope1750@apache.org");
        userCR.getResources().add(RESOURCE_NAME_NOPROPAGATION);
        UserTO userTO = createUser(userCR).getEntity();

        UserUR req = new UserUR.Builder(userTO.getKey()).password(new PasswordPatch.Builder().
                onSyncope(false).resource(RESOURCE_NAME_NOPROPAGATION).value("short").build()).build();

        try {
            USER_SERVICE.update(req);
            fail();
        } catch (SyncopeClientException e) {
            assertEquals(ClientExceptionType.InvalidUser, e.getType());
            assertTrue(e.getMessage().contains("InvalidPassword: Password must be 10 or more characters in length."));
        }
    }

    @Test
    public void issueSYNCOPE1793() {
        assumeTrue(IS_FLOWABLE_ENABLED);

        RoleTO role = new RoleTO();
        role.setKey("syncope1793" + getUUIDString());
        role.getRealms().add(SyncopeConstants.ROOT_REALM);
        role.getEntitlements().add(IdRepoEntitlement.USER_UPDATE);
        role = createRole(role);

        UserCR userCR = UserITCase.getUniqueSample("syncope1793@apache.org");
        userCR.getRoles().add(role.getKey());
        UserTO userTO = createUser(userCR).getEntity();

        UserService userService = CLIENT_FACTORY.create(userTO.getUsername(), DEFAULT_PASSWORD).
                getService(UserService.class);
        Response response = userService.associate(new ResourceAR.Builder().key(userTO.getKey()).
                resource(RESOURCE_NAME_NOPROPAGATION).action(ResourceAssociationAction.ASSIGN).build());
        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
    }

    @Test
    public void issueSYNCOPE1809() throws IOException {
        // 1. add a new schema externalKey and update provision accordingly
        PlainSchemaTO externalKeySchemaTO = new PlainSchemaTO();
        externalKeySchemaTO.setKey("externalKey");
        externalKeySchemaTO.setType(AttrSchemaType.String);
        externalKeySchemaTO.setReadonly(true);
        SCHEMA_SERVICE.create(SchemaType.PLAIN, externalKeySchemaTO);
        try {
            AnyTypeClassTO minimalUser = ANY_TYPE_CLASS_SERVICE.read("minimal user");
            minimalUser.getPlainSchemas().add(externalKeySchemaTO.getKey());
            ANY_TYPE_CLASS_SERVICE.update(minimalUser);
            ResourceTO restResourceTO = RESOURCE_SERVICE.read(RESOURCE_NAME_REST);
            restResourceTO.getProvision(AnyTypeKind.USER.name())
                    .ifPresent(p -> p.setUidOnCreate(externalKeySchemaTO.getKey()));
            RESOURCE_SERVICE.update(restResourceTO);
            UserCR userCR = UserITCase.getUniqueSample("rest@syncope.apache.org");
            userCR.getResources().clear();
            userCR.getResources().add(RESOURCE_NAME_REST);

            // 2. create
            ProvisioningResult<UserTO> result = createUser(userCR);
            assertEquals(1, result.getPropagationStatuses().size());
            assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
            assertEquals(RESOURCE_NAME_REST, result.getPropagationStatuses().getFirst().getResource());
            assertEquals("surname", result.getEntity().getPlainAttr("surname").orElseThrow().getValues().getFirst());
            // externalKey is going to be populated on create
            assertTrue(result.getEntity().getPlainAttr("externalKey").isPresent());
            assertEquals(result.getEntity().getKey(),
                    result.getEntity().getPlainAttr("externalKey").orElseThrow().getValues().getFirst());
            // 3. remove resource from the user
            result = updateUser(new UserUR.Builder(result.getEntity()
                    .getKey()).resource(new StringPatchItem.Builder().value(RESOURCE_NAME_REST)
                    .operation(PatchOperation.DELETE)
                    .build()).build());
            assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
            // externalKey is going to be removed on resource unassignment
            assertFalse(result.getEntity().getPlainAttr("externalKey").isPresent());

            // 4. create a new user and deprovision, attribute is cleared
            userCR = UserITCase.getUniqueSample("rest@syncope.apache.org");
            userCR.getResources().clear();
            userCR.getResources().add(RESOURCE_NAME_REST);
            result = createUser(userCR);
            assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
            // this time fire a deprovision
            assertNotNull(parseBatchResponse(USER_SERVICE.deassociate(new ResourceDR.Builder().key(result.getEntity()
                    .getKey()).action(ResourceDeassociationAction.DEPROVISION).resource(RESOURCE_NAME_REST).build())));
            UserTO restUserTO = USER_SERVICE.read(result.getEntity().getKey());
            assertFalse(restUserTO.getPlainAttr("externalKey").isPresent());

            // 5. create a new user and unlink, attribute is not cleared since provisioning hasn't been fired
            userCR = UserITCase.getUniqueSample("rest@syncope.apache.org");
            userCR.getResources().clear();
            userCR.getResources().add(RESOURCE_NAME_REST);
            result = createUser(userCR);
            assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
            // this time deprovision
            assertNotNull(parseBatchResponse(USER_SERVICE.deassociate(new ResourceDR.Builder().key(result.getEntity()
                    .getKey()).action(ResourceDeassociationAction.UNLINK).resource(RESOURCE_NAME_REST).build())));
            restUserTO = USER_SERVICE.read(result.getEntity().getKey());
            assertTrue(restUserTO.getPlainAttr("externalKey").isPresent());
        } finally {
            // remove additional externalKey schema
            SCHEMA_SERVICE.delete(SchemaType.PLAIN, externalKeySchemaTO.getKey());
            // restore resource priority and uidOnCreate
            ResourceTO restResourceTO = RESOURCE_SERVICE.read(RESOURCE_NAME_REST);
            Provision provision = restResourceTO.getProvision(AnyTypeKind.USER.name()).orElseThrow();
            provision.setUidOnCreate(null);
            RESOURCE_SERVICE.update(restResourceTO);
        }
    }

    @Test
    public void issueSYNCOPE2006() {
        // 1. add a new schema externalKey and update provision accordingly
        PlainSchemaTO externalKeySchemaTO = new PlainSchemaTO();
        externalKeySchemaTO.setKey("externalKey");
        externalKeySchemaTO.setType(AttrSchemaType.String);
        externalKeySchemaTO.setReadonly(true);
        SCHEMA_SERVICE.create(SchemaType.PLAIN, externalKeySchemaTO);
        try {
            AnyTypeClassTO minimalUser = ANY_TYPE_CLASS_SERVICE.read("minimal user");
            minimalUser.getPlainSchemas().add(externalKeySchemaTO.getKey());
            ANY_TYPE_CLASS_SERVICE.update(minimalUser);
            ResourceTO restResourceTO = RESOURCE_SERVICE.read(RESOURCE_NAME_REST);
            restResourceTO.setPropagationPriority(null);
            Provision provision = restResourceTO.getProvision(AnyTypeKind.USER.name()).orElseThrow();
            provision.setUidOnCreate(externalKeySchemaTO.getKey());
            RESOURCE_SERVICE.update(restResourceTO);
            UserCR userCR = UserITCase.getUniqueSample("rest@syncope.apache.org");
            userCR.getResources().clear();
            userCR.getResources().add(RESOURCE_NAME_REST);

            // 2. create
            ProvisioningResult<UserTO> result = createUser(userCR);
            assertEquals(1, result.getPropagationStatuses().size());
            assertEquals(ExecStatus.SUCCESS, result.getPropagationStatuses().getFirst().getStatus());
            assertEquals(RESOURCE_NAME_REST, result.getPropagationStatuses().getFirst().getResource());
            assertEquals("surname", result.getEntity().getPlainAttr("surname").orElseThrow().getValues().getFirst());
            // externalKey is going to be populated on create
            assertTrue(result.getEntity().getPlainAttr("externalKey").isPresent());
            String entityKey = result.getEntity().getKey();
            assertEquals(entityKey,
                    result.getEntity().getPlainAttr("externalKey").orElseThrow().getValues().getFirst());
            // 3. delete user from the resource with null-priority-async header set to true
            // externalKey is going to be removed with the user itself
            SyncopeClient.nullPriorityAsync(
                            CLIENT_FACTORY.create(ADMIN_UNAME, ADMIN_PWD).getService(UserService.class), true)
                    .delete(entityKey)
                    .readEntity(new GenericType<>() {
                    });

            // the DELETE propagation task has successfully been executed
            await().atMost(MAX_WAIT_SECONDS, TimeUnit.SECONDS).pollInterval(5, TimeUnit.SECONDS).until(() -> {
                List<PropagationTaskTO> deleteTasks = TASK_SERVICE.search(
                                new TaskQuery.Builder(TaskType.PROPAGATION).resource(RESOURCE_NAME_REST)
                                        .anyTypeKind(AnyTypeKind.USER)
                                        .entityKey(entityKey)
                                        .build())
                        .getResult()
                        .stream()
                        .map(PropagationTaskTO.class::cast)
                        .filter(task -> ResourceOperation.DELETE == task.getOperation())
                        .toList();
                return !deleteTasks.isEmpty();
            });
            
            List<PropagationTaskTO> deleteTasks = TASK_SERVICE.search(
                            new TaskQuery.Builder(TaskType.PROPAGATION).resource(RESOURCE_NAME_REST)
                                    .anyTypeKind(AnyTypeKind.USER)
                                    .entityKey(entityKey)
                                    .build())
                    .getResult()
                    .stream()
                    .map(PropagationTaskTO.class::cast)
                    .filter(task -> ResourceOperation.DELETE == task.getOperation())
                    .toList();
            
            assertTrue(ExecStatus.SUCCESS.name().equals(deleteTasks.get(0).getLatestExecStatus()));

            // user has been remotely deleted
            assertThrows(SyncopeClientException.class,
                    () -> RESOURCE_SERVICE.readConnObject(RESOURCE_NAME_REST, AnyTypeKind.USER.name(), entityKey));
        } finally {
            // restore resource priority and uidOnCreate
            ResourceTO restResourceTO = RESOURCE_SERVICE.read(RESOURCE_NAME_REST);
            restResourceTO.setPropagationPriority(0);
            Provision provision = restResourceTO.getProvision(AnyTypeKind.USER.name()).orElseThrow();
            provision.setUidOnCreate(null);
            RESOURCE_SERVICE.update(restResourceTO);
            // remove additional externalKey schema
            SCHEMA_SERVICE.delete(SchemaType.PLAIN, externalKeySchemaTO.getKey());
        }
    }

    @Test
    void issueSYNCOPE1818() {
        UserTO rossini = USER_SERVICE.read("rossini");
        try {
            // 1. provision rossini on resource-db-pull
            updateUser(new UserUR.Builder(rossini.getKey()).
                    plainAttr(attrAddReplacePatch("email", "rossini@apache.org")).
                    resource(new StringPatchItem.Builder().value(RESOURCE_NAME_DBPULL).build()).
                    build());

            // 2. pull users from resource-db-pull
            ExecTO execution = AbstractTaskITCase.execSchedTask(
                    TASK_SERVICE,
                    TaskType.PULL,
                    "7c2242f4-14af-4ab5-af31-cdae23783655",
                    MAX_WAIT_SECONDS,
                    false);
            assertEquals(ExecStatus.SUCCESS.name(), execution.getStatus());
            assertFalse(rossini.isSuspended());
            assertEquals("active", rossini.getStatus());

            // 3. push rossini on LDAP
            PushTaskTO pushTaskTO = new PushTaskTO();
            pushTaskTO.setSourceRealm(SyncopeConstants.ROOT_REALM);
            pushTaskTO.setMatchingRule(MatchingRule.UPDATE);
            pushTaskTO.setUnmatchingRule(UnmatchingRule.ASSIGN);
            pushTaskTO.setPerformCreate(true);
            pushTaskTO.setPerformUpdate(true);
            pushTaskTO.setSyncStatus(true);
            RECONCILIATION_SERVICE.push(new ReconQuery.Builder(AnyTypeKind.USER.name(), RESOURCE_NAME_LDAP).
                    anyKey(rossini.getKey()).build(), pushTaskTO);

            // 4. disable rossini on resource-db-pull to fire a propagation towards resource-ldap
            JdbcTemplate jdbcTemplate = new JdbcTemplate(testDataSource);
            jdbcTemplate.update("UPDATE TESTPULL SET EMAIL ='gioacchino.rossini@apache.org', STATUS = "
                    + "'false' WHERE USERNAME = 'rossini'");

            // 5. pull again rossini from resource-db-pull
            execution = AbstractTaskITCase.execSchedTask(
                    TASK_SERVICE,
                    TaskType.PULL,
                    "7c2242f4-14af-4ab5-af31-cdae23783655",
                    MAX_WAIT_SECONDS,
                    false);
            assertEquals(ExecStatus.SUCCESS.name(), execution.getStatus());

            rossini = USER_SERVICE.read("rossini");
            assertTrue(rossini.isSuspended());
            assertEquals("suspended", rossini.getStatus());
            assertTrue(rossini.getPlainAttr("email").orElseThrow().
                    getValues().contains("gioacchino.rossini@apache.org"));

            ReconStatus onLDAP = RECONCILIATION_SERVICE.status(new ReconQuery.Builder(AnyTypeKind.USER.name(),
                    RESOURCE_NAME_LDAP).anyKey(rossini.getKey()).build());
            Attr enableAttr = onLDAP.getOnResource().getAttr(OperationalAttributes.ENABLE_NAME).orElseThrow();
            assertFalse(Boolean.parseBoolean(enableAttr.getValues().getFirst()));

            // 6. re-enable on resource-db-pull and restore old values to fire a propagation towards resource-ldap
            jdbcTemplate.update("UPDATE TESTPULL SET EMAIL = 'rossini.gioacchino@apache.org', STATUS = "
                    + "'true' WHERE USERNAME = 'rossini'");

            // 7. pull again rossini from resource-db-pull
            execution = AbstractTaskITCase.execSchedTask(
                    TASK_SERVICE,
                    TaskType.PULL,
                    "7c2242f4-14af-4ab5-af31-cdae23783655",
                    MAX_WAIT_SECONDS,
                    false);
            assertEquals(ExecStatus.SUCCESS.name(), execution.getStatus());

            rossini = USER_SERVICE.read("rossini");
            assertFalse(rossini.isSuspended());
            assertEquals("active", rossini.getStatus());

            if (!IS_FLOWABLE_ENABLED) {
                // we can check update only if on default workflow since flowable test workflow definition does not
                // support update of suspended users
                assertTrue(rossini.getPlainAttr("email").orElseThrow().
                        getValues().contains("rossini.gioacchino@apache.org"));

                onLDAP = RECONCILIATION_SERVICE.status(new ReconQuery.Builder(
                        AnyTypeKind.USER.name(), RESOURCE_NAME_LDAP).anyKey(rossini.getKey()).build());
                enableAttr = onLDAP.getOnResource().getAttr(OperationalAttributes.ENABLE_NAME).orElseThrow();
                assertTrue(Boolean.parseBoolean(enableAttr.getValues().getFirst()));
            }
        } finally {
            // restore attributes and (if needed) status
            updateUser(new UserUR.Builder(rossini.getKey()).
                    plainAttrs(
                            attrAddReplacePatch("surname", "Rossini"),
                            new AttrPatch.Builder(
                                    new Attr.Builder("email").build()).operation(PatchOperation.DELETE).build()).
                    resource(new StringPatchItem.Builder().
                            value(RESOURCE_NAME_DBPULL).operation(PatchOperation.DELETE).build()).
                    build());

            if (USER_SERVICE.read("rossini").isSuspended()) {
                USER_SERVICE.status(new StatusR.Builder(rossini.getKey(), StatusRType.REACTIVATE).onSyncope(true)
                        .resources(rossini.getResources()).build());
            }

            JdbcTemplate jdbcTemplate = new JdbcTemplate(testDataSource);
            jdbcTemplate.update("DELETE FROM TESTPULL WHERE USERNAME = 'rossini'");
        }
    }

    @Test
    void issueSYNCOPE1853() {
        GroupTO cGroupForPropagation = createGroup(
                new GroupCR.Builder(SyncopeConstants.ROOT_REALM, "cGroupForPropagation")
                        .resource(RESOURCE_NAME_LDAP).build()).getEntity();
        GroupTO dGroupForPropagation = createGroup(
                new GroupCR.Builder(SyncopeConstants.ROOT_REALM, "dGroupForPropagation")
                        .resource(RESOURCE_NAME_LDAP).build()).getEntity();

        // 1. assign both groups cGroupForPropagation and dGroupForPropagation with resource-csv to bellini
        updateUser(new UserUR.Builder("c9b2dec2-00a7-4855-97c0-d854842b4b24").memberships(
                new MembershipUR.Builder(cGroupForPropagation.getKey()).build(),
                new MembershipUR.Builder(dGroupForPropagation.getKey()).build()).build());
        // 2. assign cGroupForPropagation also to vivaldi
        updateUser(new UserUR.Builder("b3cbc78d-32e6-4bd4-92e0-bbe07566a2ee").membership(
                new MembershipUR.Builder(dGroupForPropagation.getKey()).build()).build());

        // 3. propagation tasks cleanup
        TASK_SERVICE.search(new TaskQuery.Builder(TaskType.PROPAGATION)
                .anyTypeKind(AnyTypeKind.USER)
                .resource(RESOURCE_NAME_LDAP)
                .entityKey("c9b2dec2-00a7-4855-97c0-d854842b4b24")
                .build()).getResult()
                .forEach(pt -> TASK_SERVICE.delete(TaskType.PROPAGATION, pt.getKey()));
        TASK_SERVICE.search(new TaskQuery.Builder(TaskType.PROPAGATION)
                .anyTypeKind(AnyTypeKind.USER)
                .resource(RESOURCE_NAME_LDAP)
                .entityKey("b3cbc78d-32e6-4bd4-92e0-bbe07566a2ee")
                .build()).getResult()
                .forEach(pt -> TASK_SERVICE.delete(TaskType.PROPAGATION, pt.getKey()));

        // 4. delete group cGroupForPropagation: no deprovision should be fired on bellini, since there is already
        // bGroupForPropagation, deprovision instead must be fired for vivaldi
        GROUP_SERVICE.delete(cGroupForPropagation.getKey());
        await().during(5, TimeUnit.SECONDS).atMost(MAX_WAIT_SECONDS, TimeUnit.SECONDS).until(
                () -> TASK_SERVICE.search(new TaskQuery.Builder(TaskType.PROPAGATION)
                        .anyTypeKind(AnyTypeKind.USER)
                        .resource(RESOURCE_NAME_LDAP)
                        .entityKey("c9b2dec2-00a7-4855-97c0-d854842b4b24").build())
                        .getResult().stream().map(PropagationTaskTO.class::cast)
                        .toList().stream().noneMatch(pt -> ResourceOperation.DELETE == pt.
                        getOperation()));
        GROUP_SERVICE.delete(dGroupForPropagation.getKey());
        await().atMost(MAX_WAIT_SECONDS, TimeUnit.SECONDS).until(
                () -> TASK_SERVICE.search(new TaskQuery.Builder(TaskType.PROPAGATION)
                        .anyTypeKind(AnyTypeKind.USER)
                        .resource(RESOURCE_NAME_LDAP)
                        .entityKey("b3cbc78d-32e6-4bd4-92e0-bbe07566a2ee").build())
                        .getResult().stream().map(PropagationTaskTO.class::cast)
                        .toList().stream().anyMatch(pt -> ResourceOperation.DELETE == pt.
                        getOperation()));
    }

    @Test
    public void issueSYNCOPE1894() {
        SchemaTO userWithDotSchema = new PlainSchemaTO();
        userWithDotSchema.setKey("user.testWithDot");
        userWithDotSchema.setAnyTypeClass("minimal user");
        SCHEMA_SERVICE.create(SchemaType.PLAIN, userWithDotSchema);

        ResourceTO ldap = RESOURCE_SERVICE.read(RESOURCE_NAME_LDAP);
        ldap.setKey("ldapWithDot");

        Provision provision = ldap.getProvision(AnyTypeKind.USER.name()).orElseThrow();
        provision.getMapping().getItems().removeIf(item -> "mail".equals(item.getIntAttrName()));

        ldap.getProvisions().clear();
        ldap.getProvisions().add(provision);

        Item item = new Item();
        item.setIntAttrName(userWithDotSchema.getKey());
        item.setExtAttrName("carLicense");
        item.setPurpose(MappingPurpose.PROPAGATION);

        provision.getMapping().add(item);

        ldap = createResource(ldap);

        try {
            UserCR userCR = UserITCase.getUniqueSample("userwithdot@syncope.apache.org");
            userCR.getPlainAttrs().add(attr("user.testWithDot", "someCarLicenseValue"));
            userCR.getResources().add(ldap.getKey());

            ProvisioningResult<UserTO> result = createUser(userCR);
            assertEquals(1, result.getPropagationStatuses().size());
            assertNotNull(result.getPropagationStatuses().getFirst().getAfterObj());

            Attr carLicense =
                    result.getPropagationStatuses().getFirst().getAfterObj().getAttr("carLicense").orElseThrow();
            assertEquals(1, carLicense.getValues().size());
            assertEquals("someCarLicenseValue", carLicense.getValues().getFirst());
        } finally {
            RESOURCE_SERVICE.delete(ldap.getKey());
            SCHEMA_SERVICE.delete(SchemaType.PLAIN, userWithDotSchema.getKey());
        }
    }

    @Test
    public void issueSYNCOPE1906() {
        UserCR userCR = UserITCase.getUniqueSample("issuesyncope1906@syncope.apache.org");
        userCR.getPlainAttrs()
                .removeIf(attr -> "ctype".equals(attr.getSchema()) || "fullname".equals(attr.getSchema()));
        userCR.getPlainAttrs().add(attr("ctype", "aa1"));
        userCR.getPlainAttrs().add(attr("fullname", "aa1"));
        UserTO aa1 = createUser(userCR).getEntity();

        userCR = UserITCase.getUniqueSample("issuesyncope1906@syncope.apache.org");
        userCR.getPlainAttrs()
                .removeIf(attr -> "ctype".equals(attr.getSchema()) || "fullname".equals(attr.getSchema()));
        userCR.getPlainAttrs().add(attr("ctype", "aa2"));
        userCR.getPlainAttrs().add(attr("fullname", "aa2"));
        UserTO aa2 = createUser(userCR).getEntity();

        userCR = UserITCase.getUniqueSample("issuesyncope1906@syncope.apache.org");
        userCR.getPlainAttrs()
                .removeIf(attr -> "ctype".equals(attr.getSchema()) || "fullname".equals(attr.getSchema()));
        userCR.getPlainAttrs().add(attr("ctype", "aa3"));
        userCR.getPlainAttrs().add(attr("fullname", "aa3"));
        UserTO aa3 = createUser(userCR).getEntity();

        userCR = UserITCase.getUniqueSample("issuesyncope1906@syncope.apache.org");
        userCR.getPlainAttrs()
                .removeIf(attr -> "ctype".equals(attr.getSchema()) || "fullname".equals(attr.getSchema()));
        userCR.getPlainAttrs().add(attr("ctype", "aa4"));
        userCR.getPlainAttrs().add(attr("fullname", "aa4"));
        UserTO aa4 = createUser(userCR).getEntity();

        userCR = UserITCase.getUniqueSample("issuesyncope1906@syncope.apache.org");
        userCR.getPlainAttrs()
                .removeIf(attr -> "ctype".equals(attr.getSchema()) || "fullname".equals(attr.getSchema()));
        userCR.getPlainAttrs().add(attr("ctype", "aa5"));
        userCR.getPlainAttrs().add(attr("fullname", "aa5"));
        UserTO aa5 = createUser(userCR).getEntity();

        // add also other users with valued ctype
        userCR = UserITCase.getUniqueSample("actype@syncope.apache.org");
        userCR.getPlainAttrs()
                .removeIf(attr -> "ctype".equals(attr.getSchema()) || "fullname".equals(attr.getSchema()));
        userCR.getPlainAttrs().add(attr("ctype", "a ctype"));
        userCR.getPlainAttrs().add(attr("fullname", "a fullname"));
        createUser(userCR);

        userCR = UserITCase.getUniqueSample("actypetwo@syncope.apache.org");
        userCR.getPlainAttrs()
                .removeIf(attr -> "ctype".equals(attr.getSchema()) || "fullname".equals(attr.getSchema()));
        userCR.getPlainAttrs().add(attr("ctype", "a ctype 2"));
        userCR.getPlainAttrs().add(attr("fullname", "a fullname 2"));
        createUser(userCR);
        try {
            await().until(() -> USER_SERVICE.search(new AnyQuery.Builder().fiql(
                    SyncopeClient.getUserSearchConditionBuilder().is("email").equalTo("*issuesyncope1906*")
                            .query())
                    .size(0)
                    .page(1)
                    .build()).getTotalCount() == 5);
            List<UserTO> users = USER_SERVICE.search(new AnyQuery.Builder().fiql(
                    SyncopeClient.getUserSearchConditionBuilder().is("email").equalTo("*issuesyncope1906*")
                            .query()).size(10).page(1).orderBy("ctype DESC").build()).getResult();

            assertEquals(5, users.size());

            assertEquals(aa1.getUsername(), users.get(4).getUsername());
            assertEquals(aa2.getUsername(), users.get(3).getUsername());
            assertEquals(aa3.getUsername(), users.get(2).getUsername());
            assertEquals(aa4.getUsername(), users.get(1).getUsername());
            assertEquals(aa5.getUsername(), users.get(0).getUsername());

            users = USER_SERVICE.search(new AnyQuery.Builder().fiql(
                    SyncopeClient.getUserSearchConditionBuilder().is("email").equalTo("*issuesyncope1906*")
                            .query()).size(10).page(1).orderBy("ctype ASC").build()).getResult();

            assertEquals(aa5.getUsername(), users.get(4).getUsername());
            assertEquals(aa4.getUsername(), users.get(3).getUsername());
            assertEquals(aa3.getUsername(), users.get(2).getUsername());
            assertEquals(aa2.getUsername(), users.get(1).getUsername());
            assertEquals(aa1.getUsername(), users.get(0).getUsername());

            // order by unique attribute
            users = USER_SERVICE.search(new AnyQuery.Builder().fiql(
                    SyncopeClient.getUserSearchConditionBuilder().is("email").equalTo("*issuesyncope1906*")
                            .query()).size(10).page(1).orderBy("fullname ASC").build()).getResult();

            assertEquals(aa5.getUsername(), users.get(4).getUsername());
            assertEquals(aa4.getUsername(), users.get(3).getUsername());
            assertEquals(aa3.getUsername(), users.get(2).getUsername());
            assertEquals(aa2.getUsername(), users.get(1).getUsername());
            assertEquals(aa1.getUsername(), users.get(0).getUsername());

        } finally {
            USER_SERVICE.search(new AnyQuery.Builder().fiql(
                    SyncopeClient.getUserSearchConditionBuilder().is("ctype").equalTo("aa*").query())
                    .size(10)
                    .page(1)
                    .orderBy("ctype DESC")
                    .build()).getResult().forEach(u -> deleteUser(u.getKey()));
        }
    }

    @Test
    public void issueSYNCOPE1965() {
        // 1. create a sample user with a manager and propagate on LDAP
        UserCR userCR = UserITCase.getUniqueSample("issuesyncope1965@syncope.apache.org");
        userCR.getResources().add(RESOURCE_NAME_TESTDB);
        userCR.setPassword("Password123!");
        userCR.setuManager(USER_SERVICE.read("puccini").getKey());
        ProvisioningResult<UserTO> pr = createUser(userCR);
        assertEquals(ExecStatus.SUCCESS, pr.getPropagationStatuses().getFirst().getStatus());
        assertNotNull(pr.getEntity().getuManager());
        // 2. pull from resource-testdb
        PullTaskTO pullTaskTO = new PullTaskTO();
        pullTaskTO.setPerformCreate(true);
        pullTaskTO.setPerformUpdate(true);
        pullTaskTO.setDestinationRealm(SyncopeConstants.ROOT_REALM);
        pullTaskTO.setMatchingRule(MatchingRule.UPDATE);
        pullTaskTO.setUnmatchingRule(UnmatchingRule.ASSIGN);
        RECONCILIATION_SERVICE.pull(
                new ReconQuery.Builder(AnyTypeKind.USER.name(), RESOURCE_NAME_TESTDB).anyKey(pr.getEntity().getKey())
                        .build(), pullTaskTO);
        // user manager should be kept
        UserTO updatedUser = USER_SERVICE.read(pr.getEntity().getKey());
        assertNotNull(updatedUser.getuManager());
        assertEquals(USER_SERVICE.read("puccini").getKey(), updatedUser.getuManager());

        // perform the same check on a group
        GroupCR groupCR = GroupITCase.getSample("issue1965grp");
        groupCR.getResources().add(RESOURCE_NAME_LDAP);
        groupCR.setgManager(GROUP_SERVICE.read("managingDirector").getKey());
        ProvisioningResult<GroupTO> prGrp = createGroup(groupCR);
        assertEquals(ExecStatus.SUCCESS, prGrp.getPropagationStatuses().getFirst().getStatus());
        assertNotNull(prGrp.getEntity().getgManager());
        assertEquals(GROUP_SERVICE.read("managingDirector").getKey(), prGrp.getEntity().getgManager());

        // 2. pull from resource-ldap
        pullTaskTO = new PullTaskTO();
        pullTaskTO.setPerformCreate(true);
        pullTaskTO.setPerformUpdate(true);
        pullTaskTO.getActions().add("LDAPMembershipPullActions");
        pullTaskTO.setDestinationRealm(SyncopeConstants.ROOT_REALM);
        pullTaskTO.setMatchingRule(MatchingRule.UPDATE);
        pullTaskTO.setUnmatchingRule(UnmatchingRule.ASSIGN);
        RECONCILIATION_SERVICE.pull(
                new ReconQuery.Builder(AnyTypeKind.USER.name(), RESOURCE_NAME_LDAP).anyKey(pr.getEntity().getKey())
                        .build(), pullTaskTO);
        // group manager should be kept
        GroupTO updatedGrp = GROUP_SERVICE.read(prGrp.getEntity().getKey());
        assertNotNull(updatedGrp.getgManager());
        assertEquals(GROUP_SERVICE.read("managingDirector").getKey(), updatedGrp.getgManager());
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void issueSYNCOPE2013(final boolean nullPriorityAsync) throws IOException {
        String userType = AnyTypeKind.USER.name();
        Map<String, String> schemaByResource = Map.of(
                RESOURCE_NAME_REST, "syncope2013RestUid",
                RESOURCE_NAME_LDAP, "syncope2013LdapUid",
                RESOURCE_NAME_TESTDB, "syncope2013TestDbUid");
        List<ResourceTO> resources = schemaByResource.keySet().stream().map(RESOURCE_SERVICE::read).toList();

        AnyTypeClassTO minimalUser = ANY_TYPE_CLASS_SERVICE.read("minimal user");
        List<String> schemasToAdd = schemaByResource.values().stream()
                .filter(schema -> !minimalUser.getPlainSchemas().contains(schema))
                .toList();
        List<Runnable> cleanup = new ArrayList<>();
        try {
            for (String schema : schemaByResource.values()) {
                PlainSchemaTO plainSchema = new PlainSchemaTO();
                plainSchema.setKey(schema);
                plainSchema.setType(AttrSchemaType.String);
                plainSchema.setReadonly(true);
                try (Response response = SCHEMA_SERVICE.create(SchemaType.PLAIN, plainSchema)) {
                    assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus(), schema);
                    cleanup.add(() -> SCHEMA_SERVICE.delete(SchemaType.PLAIN, schema));
                }
            }

            cleanup.add(() -> {
                minimalUser.getPlainSchemas().removeAll(schemasToAdd);
                ANY_TYPE_CLASS_SERVICE.update(minimalUser);
            });
            minimalUser.getPlainSchemas().addAll(schemasToAdd);
            ANY_TYPE_CLASS_SERVICE.update(minimalUser);

            for (ResourceTO resource : resources) {
                Provision provision = resource.getProvision(userType).orElseThrow();
                Integer originalPriority = resource.getPropagationPriority();
                String originalUidOnCreate = provision.getUidOnCreate();
                cleanup.add(() -> {
                    resource.setPropagationPriority(originalPriority);
                    provision.setUidOnCreate(originalUidOnCreate);
                    RESOURCE_SERVICE.update(resource);
                });
                resource.setPropagationPriority(null);
                provision.setUidOnCreate(schemaByResource.get(resource.getKey()));
                RESOURCE_SERVICE.update(resource);
            }

            String username = "syncope2013-" + getUUIDString();
            UserCR userCR =
                    new UserCR.Builder(SyncopeConstants.ROOT_REALM, username + "@test.com")
                            .password("Password123")
                            .plainAttr(new Attr.Builder("firstname").value(username).build())
                            .plainAttr(new Attr.Builder("surname").value(username).build())
                            .plainAttr(new Attr.Builder("email").value(username + "@test.com").build())
                            .plainAttr(new Attr.Builder("ctype").value("00e09000000iZP5AAM").build())
                            .plainAttr(new Attr.Builder("fullname").value(username).build())
                            .plainAttr(new Attr.Builder("aLong").value("10").build())
                            .plainAttr(new Attr.Builder("userId").value(username + "@test.com").build())
                            .resources(RESOURCE_NAME_REST)
                            .resources(RESOURCE_NAME_LDAP)
                            .resources(RESOURCE_NAME_TESTDB)
                            .build();
            UserService userService = USER_SERVICE;
            ProvisioningResult<UserTO> result;
            if (nullPriorityAsync) {
                SyncopeClient asyncClient = CLIENT_FACTORY.create(ADMIN_UNAME, ADMIN_PWD);
                userService = SyncopeClient.nullPriorityAsync(
                        asyncClient.getService(UserService.class), true);
                try (Response response = userService.create(userCR)) {
                    result = response.readEntity(new GenericType<>() {
                    });
                }
            } else {
                result = createUser(userCR);
            }
            UserTO created = result.getEntity();
            String userKey = created.getKey();
            cleanup.add(() -> USER_SERVICE.delete(userKey).close());

            assertEquals(3, result.getPropagationStatuses().size());
            assertEquals(schemaByResource.keySet(), result.getPropagationStatuses().stream()
                    .map(PropagationStatus::getResource)
                    .collect(Collectors.toSet()));
            result.getPropagationStatuses().forEach(status ->
                    assertEquals(ExecStatus.SUCCESS, status.getStatus(), status.getResource()));

            UserTO persisted = USER_SERVICE.read(userKey);
            schemaByResource.forEach((resource, schema) -> {
                ConnObject external = RESOURCE_SERVICE.readConnObject(resource, userType, userKey);
                List<String> uids = external.getAttr(Uid.NAME)
                        .orElseThrow(() -> new AssertionError("Missing external UID on " + resource))
                        .getValues();
                assertEquals(1, uids.size(), resource);
                assertFalse(uids.getFirst().isBlank(), resource);
                assertEquals(uids, created.getPlainAttr(schema)
                        .orElseThrow(() -> new AssertionError("Missing " + schema + " in create response"))
                        .getValues(), schema);
                assertEquals(uids, persisted.getPlainAttr(schema)
                        .orElseThrow(() -> new AssertionError("Missing persisted " + schema))
                        .getValues(), schema);
            });

            List<BatchResponseItem> deleted;
            try (Response response = userService.deassociate(new ResourceDR.Builder()
                    .key(userKey)
                    .action(ResourceDeassociationAction.DEPROVISION)
                    .resources(schemaByResource.keySet())
                    .build())) {
                deleted = parseBatchResponse(response);
            }
            assertEquals(3, deleted.size());
            assertEquals(schemaByResource.keySet(), deleted.stream()
                    .map(item -> item.getHeaders().get(RESTHeaders.RESOURCE_KEY).getFirst())
                    .collect(Collectors.toSet()));
            deleted.forEach(item -> assertEquals(ExecStatus.SUCCESS.getHttpStatus(), item.getStatus(),
                    () -> "DELETE on " + item.getHeaders().get(RESTHeaders.RESOURCE_KEY).getFirst()));

            UserTO deprovisioned = USER_SERVICE.read(userKey);
            assertEquals(userKey, deprovisioned.getKey());
            schemaByResource.values().forEach(schema ->
                    assertTrue(deprovisioned.getPlainAttr(schema).isEmpty(), schema));
        } finally {
            assertAll("SYNCOPE-2013 cleanup", cleanup.reversed().stream().map(action -> action::run));
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    public void issueSYNCOPE2013WithPriority(final boolean nullPriorityAsync) throws IOException {
        String userType = AnyTypeKind.USER.name();
        Map<String, String> schemaByResource = Map.of(
                RESOURCE_NAME_REST, "syncope2013RestUid",
                RESOURCE_NAME_LDAP, "syncope2013LdapUid",
                RESOURCE_NAME_TESTDB, "syncope2013TestDbUid");
        List<ResourceTO> resources = schemaByResource.keySet().stream().map(RESOURCE_SERVICE::read).toList();

        AnyTypeClassTO minimalUser = ANY_TYPE_CLASS_SERVICE.read("minimal user");
        List<String> schemasToAdd = schemaByResource.values().stream()
                .filter(schema -> !minimalUser.getPlainSchemas().contains(schema))
                .toList();
        List<Runnable> cleanup = new ArrayList<>();
        try {
            for (String schema : schemaByResource.values()) {
                PlainSchemaTO plainSchema = new PlainSchemaTO();
                plainSchema.setKey(schema);
                plainSchema.setType(AttrSchemaType.String);
                plainSchema.setReadonly(true);
                try (Response response = SCHEMA_SERVICE.create(SchemaType.PLAIN, plainSchema)) {
                    assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus(), schema);
                    cleanup.add(() -> SCHEMA_SERVICE.delete(SchemaType.PLAIN, schema));
                }
            }

            cleanup.add(() -> {
                minimalUser.getPlainSchemas().removeAll(schemasToAdd);
                ANY_TYPE_CLASS_SERVICE.update(minimalUser);
            });
            minimalUser.getPlainSchemas().addAll(schemasToAdd);
            ANY_TYPE_CLASS_SERVICE.update(minimalUser);

            for (ResourceTO resource : resources) {
                Provision provision = resource.getProvision(userType).orElseThrow();
                Integer originalPriority = resource.getPropagationPriority();
                String originalUidOnCreate = provision.getUidOnCreate();
                cleanup.add(() -> {
                    resource.setPropagationPriority(originalPriority);
                    provision.setUidOnCreate(originalUidOnCreate);
                    RESOURCE_SERVICE.update(resource);
                });
                resource.setPropagationPriority(RESOURCE_NAME_REST.equals(resource.getKey()) ? 0 : null);
                provision.setUidOnCreate(schemaByResource.get(resource.getKey()));
                RESOURCE_SERVICE.update(resource);
            }

            String username = "syncope2013-" + getUUIDString();
            UserCR userCR =
                    new UserCR.Builder(SyncopeConstants.ROOT_REALM, username + "@test.com")
                            .password("Password123")
                            .plainAttr(new Attr.Builder("firstname").value(username).build())
                            .plainAttr(new Attr.Builder("surname").value(username).build())
                            .plainAttr(new Attr.Builder("email").value(username + "@test.com").build())
                            .plainAttr(new Attr.Builder("ctype").value("00e09000000iZP5AAM").build())
                            .plainAttr(new Attr.Builder("fullname").value(username).build())
                            .plainAttr(new Attr.Builder("aLong").value("10").build())
                            .plainAttr(new Attr.Builder("userId").value(username + "@test.com").build())
                            .resources(RESOURCE_NAME_REST)
                            .resources(RESOURCE_NAME_LDAP)
                            .resources(RESOURCE_NAME_TESTDB)
                            .build();
            ProvisioningResult<UserTO> result = createUser(userCR);
            UserTO created = result.getEntity();
            String userKey = created.getKey();
            cleanup.add(() -> USER_SERVICE.delete(userKey).close());
            ResourceTO rest = resources.stream()
                    .filter(resource -> RESOURCE_NAME_REST.equals(resource.getKey()))
                    .findFirst().orElseThrow();
            cleanup.add(() -> {
                // Delete with all resources at null priority.
                rest.setPropagationPriority(null);
                RESOURCE_SERVICE.update(rest);
            });

            assertEquals(3, result.getPropagationStatuses().size());
            assertEquals(schemaByResource.keySet(), result.getPropagationStatuses().stream()
                    .map(PropagationStatus::getResource)
                    .collect(Collectors.toSet()));
            result.getPropagationStatuses().forEach(status ->
                    assertEquals(ExecStatus.SUCCESS, status.getStatus(), status.getResource()));

            UserTO persisted = USER_SERVICE.read(userKey);
            schemaByResource.forEach((resource, schema) -> {
                ConnObject external = RESOURCE_SERVICE.readConnObject(resource, userType, userKey);
                List<String> uids = external.getAttr(Uid.NAME)
                        .orElseThrow(() -> new AssertionError("Missing external UID on " + resource))
                        .getValues();
                assertEquals(1, uids.size(), resource);
                assertFalse(uids.getFirst().isBlank(), resource);
                assertEquals(uids, created.getPlainAttr(schema)
                        .orElseThrow(() -> new AssertionError("Missing " + schema + " in create response"))
                        .getValues(), schema);
                assertEquals(uids, persisted.getPlainAttr(schema)
                        .orElseThrow(() -> new AssertionError("Missing persisted " + schema))
                        .getValues(), schema);
            });

            UserService userService = nullPriorityAsync
                    ? SyncopeClient.nullPriorityAsync(
                            CLIENT_FACTORY.create(ADMIN_UNAME, ADMIN_PWD).getService(UserService.class), true)
                    : USER_SERVICE;
            List<BatchResponseItem> deleted;
            try (Response response = userService.deassociate(new ResourceDR.Builder()
                    .key(userKey)
                    .action(ResourceDeassociationAction.DEPROVISION)
                    .resources(schemaByResource.keySet())
                    .build())) {
                deleted = parseBatchResponse(response);
            }
            assertEquals(3, deleted.size());
            assertEquals(schemaByResource.keySet(), deleted.stream()
                    .map(item -> item.getHeaders().get(RESTHeaders.RESOURCE_KEY).getFirst())
                    .collect(Collectors.toSet()));
            deleted.forEach(item -> assertEquals(ExecStatus.SUCCESS.getHttpStatus(), item.getStatus(),
                    () -> "DELETE on " + item.getHeaders().get(RESTHeaders.RESOURCE_KEY).getFirst()));

            UserTO deprovisioned = USER_SERVICE.read(userKey);
            assertEquals(userKey, deprovisioned.getKey());
            schemaByResource.values().forEach(schema ->
                    assertTrue(deprovisioned.getPlainAttr(schema).isEmpty(), schema));
        } finally {
            assertAll("SYNCOPE-2013 cleanup", cleanup.reversed().stream().map(action -> action::run));
        }
    }
}
