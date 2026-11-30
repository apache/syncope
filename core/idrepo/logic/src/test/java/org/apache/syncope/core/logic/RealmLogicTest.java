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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.to.RealmTO;
import org.apache.syncope.common.lib.types.IdRepoEntitlement;
import org.apache.syncope.core.persistence.api.dao.AnySearchDAO;
import org.apache.syncope.core.persistence.api.dao.CASSPClientAppDAO;
import org.apache.syncope.core.persistence.api.dao.DuplicateException;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.persistence.api.dao.OIDCRPClientAppDAO;
import org.apache.syncope.core.persistence.api.dao.RealmDAO;
import org.apache.syncope.core.persistence.api.dao.RealmSearchDAO;
import org.apache.syncope.core.persistence.api.dao.SAML2SPClientAppDAO;
import org.apache.syncope.core.persistence.api.dao.TaskDAO;
import org.apache.syncope.core.persistence.api.dao.search.AnyCond;
import org.apache.syncope.core.persistence.api.dao.search.AttrCond;
import org.apache.syncope.core.persistence.api.dao.search.SearchCond;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.provisioning.api.data.RealmDataBinder;
import org.apache.syncope.core.provisioning.api.propagation.PropagationManager;
import org.apache.syncope.core.provisioning.api.propagation.PropagationTaskExecutor;
import org.apache.syncope.core.spring.security.SyncopeGrantedAuthority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class RealmLogicTest {

    private static Realm realm(final String fullPath) {
        Realm result = mock(Realm.class);
        when(result.getFullPath()).thenReturn(fullPath);
        return result;
    }

    private static void authenticate(final String entitlement, final String realm) {
        List<SyncopeGrantedAuthority> authorities = entitlement == null
                ? List.of()
                : List.of(new SyncopeGrantedAuthority(entitlement, realm));

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user", "password", authorities));
    }

    private static SearchCond attrCond() {
        AttrCond cond = new AttrCond(AttrCond.Type.EQ);
        cond.setSchema("pocRealmNote");
        cond.setExpression("secret");
        return SearchCond.of(cond);
    }

    private static SearchCond nameCond() {
        AnyCond cond = new AnyCond(AttrCond.Type.EQ);
        cond.setSchema("name");
        cond.setExpression("even");
        return SearchCond.of(cond);
    }

    private RealmDAO realmDAO;

    private RealmSearchDAO realmSearchDAO;

    private AnySearchDAO searchDAO;

    private RealmDataBinder binder;

    private RealmLogic logic;

    @BeforeEach
    void setUp() {
        realmDAO = mock(RealmDAO.class);
        realmSearchDAO = mock(RealmSearchDAO.class);
        searchDAO = mock(AnySearchDAO.class);

        Realm root = realm(SyncopeConstants.ROOT_REALM);
        Realm even = realm("/even");
        doReturn(Optional.of(root)).when(realmSearchDAO).findByFullPath(SyncopeConstants.ROOT_REALM);
        doReturn(Optional.of(even)).when(realmSearchDAO).findByFullPath("/even");
        doReturn(Optional.of(realm("/odd"))).when(realmSearchDAO).findByFullPath("/odd");

        when(realmSearchDAO.search(anySet(), any(), any())).thenReturn(List.of(even));

        binder = mock(RealmDataBinder.class);
        when(binder.getRealmTO(any(), anyBoolean())).thenAnswer(invocation -> {
            RealmTO result = new RealmTO();
            result.setFullPath(((Realm) invocation.getArgument(0)).getFullPath());
            return result;
        });

        logic = new RealmLogic(
                realmDAO,
                realmSearchDAO,
                searchDAO,
                mock(TaskDAO.class),
                mock(CASSPClientAppDAO.class),
                mock(OIDCRPClientAppDAO.class),
                mock(SAML2SPClientAppDAO.class),
                binder,
                mock(PropagationManager.class),
                mock(PropagationTaskExecutor.class));
    }

    @AfterEach
    void tearDown() {
        LogicTestAuth.clear();
    }

    @Test
    void search() {
        when(realmSearchDAO.getAllMatchingCond()).thenReturn(mock(SearchCond.class));
        when(realmSearchDAO.count(any(), any(SearchCond.class))).thenReturn(0L);
        when(realmSearchDAO.search(any(), any(SearchCond.class), any(Pageable.class))).thenReturn(List.of());

        assertEquals(0, logic.search(Set.of(), null, Pageable.unpaged()).getTotalElements());
    }

    @Test
    void searchWithMissingBase() {
        doReturn(Optional.empty()).when(realmSearchDAO).findByFullPath("/missing");

        assertThrows(NotFoundException.class,
                () -> logic.search(Set.of("/missing"), mock(SearchCond.class), Pageable.unpaged()));
    }

    @Test
    void createWithMissingParent() {
        RealmTO to = new RealmTO();
        to.setName("child");
        doReturn(Optional.empty()).when(realmSearchDAO).findByFullPath("/missing");

        assertThrows(NotFoundException.class, () -> logic.create("/missing", to));
    }

    @Test
    void createWithMismatchingParent() {
        RealmTO to = new RealmTO();
        to.setName("child");
        to.setParent("parent-key");

        Realm parent = mock(Realm.class);
        when(parent.getFullPath()).thenReturn("/parent");
        doReturn(Optional.of(parent)).when(realmDAO).findById("parent-key");

        assertThrows(SyncopeClientException.class, () -> logic.create("/other", to));
    }

    @Test
    void createDuplicate() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.REALM_CREATE, Set.of(SyncopeConstants.ROOT_REALM)));

        RealmTO to = new RealmTO();
        to.setName("child");

        Realm parent = mock(Realm.class);
        when(parent.getFullPath()).thenReturn(SyncopeConstants.ROOT_REALM);
        doReturn(Optional.of(parent)).when(realmSearchDAO).findByFullPath(SyncopeConstants.ROOT_REALM);
        doReturn(Optional.of(mock(Realm.class))).when(realmSearchDAO).findByFullPath("/child");

        assertThrows(DuplicateException.class, () -> logic.create(SyncopeConstants.ROOT_REALM, to));
    }

    @Test
    void deleteWithChildren() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.REALM_DELETE, Set.of(SyncopeConstants.ROOT_REALM)));

        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn("/realm");
        doReturn(Optional.of(realm)).when(realmSearchDAO).findByFullPath("/realm");
        when(realmSearchDAO.findChildren(realm)).thenReturn(List.of(mock(Realm.class)));

        assertThrows(SyncopeClientException.class, () -> logic.delete("/realm"));
    }

    @Test
    void deleteWithUsers() {
        LogicTestAuth.authenticate("admin", "Master",
                Map.of(IdRepoEntitlement.REALM_DELETE, Set.of(SyncopeConstants.ROOT_REALM)));

        Realm realm = mock(Realm.class);
        when(realm.getFullPath()).thenReturn("/realm");
        doReturn(Optional.of(realm)).when(realmSearchDAO).findByFullPath("/realm");
        when(realmSearchDAO.findChildren(realm)).thenReturn(List.of());
        when(searchDAO.count(any(), any(Boolean.class), any(), any(SearchCond.class), any())).thenReturn(1L);

        assertThrows(SyncopeClientException.class, () -> logic.delete("/realm"));
    }

    @Test
    void attrCondWithoutRealmSearchDoesNotReachDAO() {
        authenticate(null, null);

        Page<RealmTO> result = logic.search(Set.of(SyncopeConstants.ROOT_REALM), attrCond(), PageRequest.of(0, 10));

        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());
        verify(realmSearchDAO, never()).count(anySet(), any());
        verify(realmSearchDAO, never()).search(anySet(), any(), any());
    }

    @Test
    void attrCondIsLimitedToAuthorizedSubtree() {
        authenticate(IdRepoEntitlement.REALM_SEARCH, "/even");
        SearchCond cond = attrCond();

        logic.search(Set.of(SyncopeConstants.ROOT_REALM), cond, PageRequest.of(0, 10));

        verify(realmSearchDAO).count(eq(Set.of("/even")), eq(cond));
        verify(realmSearchDAO).search(eq(Set.of("/even")), eq(cond), any());
    }

    @Test
    void nestedAttrCondIsLimitedToAuthorizedSubtree() {
        authenticate(IdRepoEntitlement.REALM_SEARCH, "/even");
        SearchCond cond = SearchCond.or(nameCond(), attrCond());

        logic.search(Set.of(SyncopeConstants.ROOT_REALM), cond, PageRequest.of(0, 10));

        verify(realmSearchDAO).count(eq(Set.of("/even")), eq(cond));
    }

    @Test
    void attrCondOnUnauthorizedBaseDoesNotReachDAO() {
        authenticate(IdRepoEntitlement.REALM_SEARCH, "/even");

        Page<RealmTO> result = logic.search(Set.of("/odd"), attrCond(), PageRequest.of(0, 10));

        assertTrue(result.isEmpty());
        verify(realmSearchDAO, never()).count(anySet(), any());
    }

    @Test
    void realmFieldCondDoesNotRestrictBases() {
        authenticate(null, null);
        SearchCond cond = nameCond();

        logic.search(Set.of(SyncopeConstants.ROOT_REALM), cond, PageRequest.of(0, 10));

        verify(realmSearchDAO).count(eq(Set.of(SyncopeConstants.ROOT_REALM)), eq(cond));
    }
}
