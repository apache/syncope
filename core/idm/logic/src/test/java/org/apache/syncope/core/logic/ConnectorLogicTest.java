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
package org.apache.syncope.core.logic;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.to.ConnInstanceTO;
import org.apache.syncope.common.lib.types.ConnConfPropSchema;
import org.apache.syncope.common.lib.types.ConnConfProperty;
import org.apache.syncope.common.lib.types.IdMEntitlement;
import org.apache.syncope.core.persistence.api.dao.ConnInstanceDAO;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.api.entity.ConnInstance;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.provisioning.api.ConnIdBundleManager;
import org.apache.syncope.core.provisioning.api.Connector;
import org.apache.syncope.core.provisioning.api.ConnectorManager;
import org.apache.syncope.core.provisioning.api.data.ConnInstanceDataBinder;
import org.apache.syncope.core.spring.security.DelegatedAdministrationException;
import org.apache.syncope.core.spring.security.SyncopeAuthenticationDetails;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.identityconnectors.common.security.GuardedString;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

public class ConnectorLogicTest {

    private ConnInstanceDAO connInstanceDAO;

    private ConnInstanceDataBinder binder;

    private ConnectorManager connectorManager;

    private ConnectorLogic logic;

    @BeforeEach
    public void setUp() {
        connInstanceDAO = mock(ConnInstanceDAO.class);
        binder = mock(ConnInstanceDataBinder.class);
        connectorManager = mock(ConnectorManager.class);
        logic = new ConnectorLogic(
                mock(ConnIdBundleManager.class),
                connectorManager,
                mock(ExternalResourceDAO.class),
                connInstanceDAO,
                binder);
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static void authenticate(final String realm) {
        SyncopeGrantedAuthority read = new SyncopeGrantedAuthority(IdMEntitlement.CONNECTOR_READ);
        read.addRealm(realm);
        SyncopeGrantedAuthority create = new SyncopeGrantedAuthority(IdMEntitlement.CONNECTOR_CREATE);
        create.addRealm(realm);
        SyncopeGrantedAuthority update = new SyncopeGrantedAuthority(IdMEntitlement.CONNECTOR_UPDATE);
        update.addRealm(realm);

        List<GrantedAuthority> authorities = new ArrayList<>(List.of(read, create, update));
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                new User("connchecker", "FAKE_PASSWORD", authorities), "FAKE_PASSWORD", authorities);
        auth.setDetails(new SyncopeAuthenticationDetails(SyncopeConstants.MASTER_DOMAIN, null));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private static ConnInstance buildConnInstance(final String key, final String realmPath, final String secret) {
        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn(realmPath);

        ConnConfPropSchema schema = new ConnConfPropSchema();
        schema.setName("credentials");
        schema.setConfidential(true);

        ConnConfProperty property = new ConnConfProperty();
        property.setSchema(schema);
        property.getValues().add(new GuardedString(secret.toCharArray()));

        ConnInstance connInstance = mock(ConnInstance.class);
        when(connInstance.getKey()).thenReturn(key);
        when(connInstance.getAdminRealm()).thenReturn(realm);
        when(connInstance.getConf()).thenReturn(new ArrayList<>(List.of(property)));
        return connInstance;
    }

    private static ConnInstanceTO buildConnInstanceTO(final String key, final String realmPath) {
        ConnConfPropSchema schema = new ConnConfPropSchema();
        schema.setName("credentials");
        schema.setConfidential(true);

        ConnConfProperty property = new ConnConfProperty();
        property.setSchema(schema);

        ConnInstanceTO connInstanceTO = new ConnInstanceTO();
        connInstanceTO.setKey(key);
        connInstanceTO.setAdminRealm(realmPath);
        connInstanceTO.getConf().add(property);
        return connInstanceTO;
    }

    @Test
    public void checkRejectsOutOfRealmConnector() {
        authenticate("/odd");

        ConnInstance connInstance = buildConnInstance("conn-1", "/", "secret");
        when(connInstanceDAO.authFind("conn-1")).thenReturn(connInstance);

        ConnInstanceTO connInstanceTO = buildConnInstanceTO("conn-1", "/");

        assertThrows(DelegatedAdministrationException.class, () -> logic.check(connInstanceTO));
        verifyNoInteractions(binder, connectorManager);
    }

    @Test
    public void checkAllowsSameRealmAndMergesStoredSecret() {
        authenticate("/odd");

        ConnInstance connInstance = buildConnInstance("conn-2", "/odd", "secret");
        when(connInstanceDAO.authFind("conn-2")).thenReturn(connInstance);

        ConnInstanceTO connInstanceTO = buildConnInstanceTO("conn-2", "/odd");

        ConnInstance created = mock(ConnInstance.class);
        when(binder.create(connInstanceTO)).thenReturn(created);
        Connector connector = mock(Connector.class);
        when(connectorManager.createConnector(any(ConnInstance.class))).thenReturn(connector);

        logic.check(connInstanceTO);

        verify(connector).test();
        assertTrue(connInstanceTO.getConf().stream().
                anyMatch(property -> !property.getValues().isEmpty()
                && property.getValues().getFirst() instanceof GuardedString));
    }
}
