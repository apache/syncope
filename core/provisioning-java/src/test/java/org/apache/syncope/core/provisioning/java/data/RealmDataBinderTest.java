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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.apache.syncope.common.lib.to.RealmTO;
import org.apache.syncope.core.persistence.api.attrvalue.PlainAttrValidationManager;
import org.apache.syncope.core.persistence.api.dao.AnyTypeClassDAO;
import org.apache.syncope.core.persistence.api.dao.AnyTypeDAO;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.api.dao.ImplementationDAO;
import org.apache.syncope.core.persistence.api.dao.PlainSchemaDAO;
import org.apache.syncope.core.persistence.api.dao.PolicyDAO;
import org.apache.syncope.core.persistence.api.dao.RealmDAO;
import org.apache.syncope.core.persistence.api.entity.EntityFactory;
import org.apache.syncope.core.persistence.api.entity.PlainAttr;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.provisioning.api.DerAttrHandler;
import org.apache.syncope.core.provisioning.api.IntAttrNameParser;
import org.apache.syncope.core.provisioning.api.MappingManager;
import org.apache.syncope.core.provisioning.api.data.RealmDataBinder;
import org.apache.syncope.core.provisioning.api.jexl.JexlTools;
import org.apache.syncope.core.provisioning.api.jexl.TemplateUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class RealmDataBinderTest {

    private static final String CIPHERTEXT = "5wJmV6h9pM8=";

    private RealmDataBinder binder;

    private Realm realm;

    @BeforeEach
    public void setUp() {
        PlainAttr plainAttr = mock(PlainAttr.class);
        when(plainAttr.getSchema()).thenReturn("secret");
        when(plainAttr.getValuesAsStrings()).thenReturn(List.of(CIPHERTEXT));

        realm = mock(Realm.class);
        when(realm.getKey()).thenReturn(UUID.randomUUID().toString());
        when(realm.getName()).thenReturn("even");
        when(realm.getFullPath()).thenReturn("/even");
        when(realm.getAnyTypeClasses()).thenReturn(Set.of());
        when(realm.getPlainAttrs()).thenReturn(List.of(plainAttr));

        DerAttrHandler derAttrHandler = mock(DerAttrHandler.class);
        when(derAttrHandler.getValues((org.apache.syncope.core.persistence.api.entity.Realm) any())).
                thenReturn(Map.of("derived", "value"));

        binder = new RealmDataBinderImpl(
                mock(AnyTypeDAO.class),
                mock(AnyTypeClassDAO.class),
                mock(ImplementationDAO.class),
                mock(RealmDAO.class),
                mock(PolicyDAO.class),
                mock(ExternalResourceDAO.class),
                mock(PlainSchemaDAO.class),
                mock(EntityFactory.class),
                derAttrHandler,
                mock(PlainAttrValidationManager.class),
                mock(MappingManager.class),
                mock(IntAttrNameParser.class),
                mock(JexlTools.class),
                mock(TemplateUtils.class));
    }

    @Test
    public void nonAdminDoesNotSeeRealmAttributes() {
        RealmTO realmTO = binder.getRealmTO(realm, false);

        assertEquals("/even", realmTO.getFullPath());
        assertTrue(realmTO.getPlainAttrs().isEmpty());
        assertTrue(realmTO.getDerAttrs().isEmpty());
    }

    @Test
    public void adminSeesRealmAttributes() {
        RealmTO realmTO = binder.getRealmTO(realm, true);

        assertEquals(1, realmTO.getPlainAttrs().size());
        assertEquals(CIPHERTEXT, realmTO.getPlainAttrs().iterator().next().getValues().getFirst());
        assertEquals("value", realmTO.getDerAttrs().iterator().next().getValues().getFirst());
    }
}
