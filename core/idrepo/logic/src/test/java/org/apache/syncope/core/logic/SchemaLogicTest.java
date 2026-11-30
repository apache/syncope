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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.to.PlainSchemaTO;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.common.lib.types.SchemaType;
import org.apache.syncope.core.persistence.api.dao.AnyTypeClassDAO;
import org.apache.syncope.core.persistence.api.dao.DerSchemaDAO;
import org.apache.syncope.core.persistence.api.dao.ImplementationDAO;
import org.apache.syncope.core.persistence.api.dao.PlainSchemaDAO;
import org.apache.syncope.core.persistence.api.entity.PlainSchema;
import org.apache.syncope.core.provisioning.api.data.SchemaDataBinder;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

public class SchemaLogicTest {

    private static final String KEY = "encryptedSecret";

    private static final String SECRET_KEY = "0123456789abcdef";

    private SchemaLogic logic;

    @BeforeEach
    public void setUp() {
        SchemaDataBinder binder = mock(SchemaDataBinder.class);
        PlainSchemaTO to = new PlainSchemaTO();
        to.setKey(KEY);
        to.setSecretKey(SECRET_KEY);
        when(binder.getPlainSchemaTO(KEY)).thenReturn(to);

        PlainSchemaDAO plainSchemaDAO = mock(PlainSchemaDAO.class);
        PlainSchema schema = mock(PlainSchema.class);
        when(schema.getKey()).thenReturn(KEY);
        doReturn(List.of(schema)).when(plainSchemaDAO).findAll();
        doReturn(Optional.of(schema)).when(plainSchemaDAO).findById(KEY);

        logic = new SchemaLogic(plainSchemaDAO, mock(DerSchemaDAO.class), mock(AnyTypeClassDAO.class),
                mock(ImplementationDAO.class), binder);
    }

    @AfterEach
    public void clearAuthContext() {
        SecurityContextHolder.clearContext();
    }

    private static void authenticate(final String... entitlements) {
        List<SyncopeGrantedAuthority> authorities = Arrays.stream(entitlements).
                map(entitlement -> new SyncopeGrantedAuthority(entitlement, SyncopeConstants.ROOT_REALM)).
                collect(Collectors.toList());

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user", "password", authorities));
    }

    @Test
    public void readHidesSecretKeyWithoutSchemaUpdate() {
        authenticate();

        PlainSchemaTO result = logic.read(SchemaType.PLAIN, KEY);
        assertNull(result.getSecretKey());
    }

    @Test
    public void readReturnsSecretKeyWithSchemaUpdate() {
        authenticate(IdRepoEntitlement.SCHEMA_UPDATE);

        PlainSchemaTO result = logic.read(SchemaType.PLAIN, KEY);
        assertEquals(SECRET_KEY, result.getSecretKey());
    }

    @Test
    public void resolveReferenceHidesSecretKeyWithoutSchemaUpdate() throws Exception {
        authenticate();

        PlainSchemaTO result = (PlainSchemaTO) logic.resolveReference(null, KEY);
        assertNull(result.getSecretKey());
    }

    @Test
    public void resolveReferenceReturnsSecretKeyWithSchemaUpdate() throws Exception {
        authenticate(IdRepoEntitlement.SCHEMA_UPDATE);

        PlainSchemaTO result = (PlainSchemaTO) logic.resolveReference(null, KEY);
        assertEquals(SECRET_KEY, result.getSecretKey());
    }

    @Test
    public void searchHidesSecretKeyWithoutSchemaUpdate() {
        authenticate();

        List<PlainSchemaTO> result = logic.search(SchemaType.PLAIN, new ArrayList<>(), null);
        assertEquals(1, result.size());
        assertNull(result.getFirst().getSecretKey());
    }

    @Test
    public void searchReturnsSecretKeyWithSchemaUpdate() {
        authenticate(IdRepoEntitlement.SCHEMA_UPDATE);

        List<PlainSchemaTO> result = logic.search(SchemaType.PLAIN, new ArrayList<>(), null);
        assertEquals(1, result.size());
        assertEquals(SECRET_KEY, result.getFirst().getSecretKey());
    }
}
