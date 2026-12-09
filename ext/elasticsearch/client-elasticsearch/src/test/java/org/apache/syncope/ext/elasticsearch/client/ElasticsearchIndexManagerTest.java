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
package org.apache.syncope.ext.elasticsearch.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.ErrorCause;
import co.elastic.clients.elasticsearch._types.ErrorResponse;
import co.elastic.clients.elasticsearch._types.Refresh;
import co.elastic.clients.elasticsearch._types.mapping.Property;
import co.elastic.clients.elasticsearch._types.mapping.TypeMapping;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.elasticsearch.core.DeleteRequest;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.bulk.BulkOperation;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import co.elastic.clients.elasticsearch.indices.DeleteIndexRequest;
import co.elastic.clients.elasticsearch.indices.ElasticsearchIndicesClient;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;
import co.elastic.clients.elasticsearch.indices.IndexSettings;
import co.elastic.clients.transport.endpoints.BooleanResponse;
import java.util.Map;
import org.apache.syncope.common.lib.types.AnyTypeKind;
import org.apache.syncope.core.persistence.api.entity.AnyType;
import org.apache.syncope.core.persistence.api.entity.AuditEvent;
import org.apache.syncope.core.persistence.api.entity.Entity;
import org.apache.syncope.core.persistence.api.entity.Realm;
import org.apache.syncope.core.persistence.api.entity.group.Group;
import org.apache.syncope.core.persistence.api.entity.user.User;
import org.apache.syncope.core.provisioning.api.event.EntityLifecycleEvent;
import org.identityconnectors.framework.common.objects.SyncDeltaType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ElasticsearchIndexManagerTest {

    @Mock
    private ElasticsearchClient client;

    @Mock
    private ElasticsearchIndicesClient indices;

    @Mock
    private ElasticsearchUtils elasticsearchUtils;

    private ElasticsearchIndexManager indexManager;

    @BeforeEach
    public void setupIndexManager() throws Exception {
        indexManager = new ElasticsearchIndexManager(client, elasticsearchUtils, "3", "2");

        BulkResponse response = mock(BulkResponse.class);
        lenient().when(client.bulk(any(BulkRequest.class))).thenReturn(response);
    }

    private static ElasticsearchException indexAlreadyExists() {
        return new ElasticsearchException("indices.create", new ErrorResponse.Builder().
                status(400).
                error(new ErrorCause.Builder().
                        type("resource_already_exists_exception").
                        reason("already exists").
                        build()).
                build());
    }

    @Test
    public void existsIndexes() throws Exception {
        when(client.indices()).thenReturn(indices);
        when(indices.exists(any(ExistsRequest.class))).thenReturn(new BooleanResponse(true));

        assertThat(indexManager.existsAnyIndex("Master", AnyTypeKind.USER)).isTrue();
        assertThat(indexManager.existsRealmIndex("Master")).isTrue();
        assertThat(indexManager.existsAuditIndex("Master")).isTrue();

        ArgumentCaptor<ExistsRequest> captor = ArgumentCaptor.forClass(ExistsRequest.class);
        verify(indices, times(3)).exists(captor.capture());
        assertThat(captor.getAllValues().get(0).index()).containsExactly("master_user");
        assertThat(captor.getAllValues().get(1).index()).containsExactly("master_realm");
        assertThat(captor.getAllValues().get(2).index()).containsExactly("master_audit");
    }

    @Test
    public void defaultSettings() {
        IndexSettings settings = indexManager.defaultSettings();

        assertThat(settings.numberOfShards()).isEqualTo("3");
        assertThat(settings.numberOfReplicas()).isEqualTo("2");
        assertThat(settings.analysis()).isNotNull();
    }

    @Test
    public void defaultMappings() {
        TypeMapping anyMapping = indexManager.defaultAnyMapping();
        assertThat(anyMapping.properties()).isEmpty();
        assertThat(anyMapping.dynamicTemplates()).hasSize(1);
        assertThat(anyMapping.dynamicTemplates().getFirst().name()).isEqualTo("strings");
        assertThat(anyMapping.dynamicTemplates().getFirst().value().matchMappingType()).containsExactly("string");
        assertThat(anyMapping.dynamicTemplates().getFirst().value().mapping()._kind()).
                isEqualTo(Property.Kind.Keyword);

        assertThat(indexManager.defaultRealmMapping().properties()).isEmpty();

        TypeMapping auditMapping = indexManager.defaultAuditMapping();
        assertThat(auditMapping.properties()).containsOnlyKeys("before", "inputs", "output", "throwable");
        assertThat(auditMapping.properties().get("before").text().analyzer()).isEqualTo("standard");
        assertThat(auditMapping.properties().get("inputs").text().analyzer()).isEqualTo("standard");
        assertThat(auditMapping.properties().get("output").text().analyzer()).isEqualTo("standard");
        assertThat(auditMapping.properties().get("throwable").text().analyzer()).isEqualTo("standard");
    }

    @Test
    public void createAnyIndex() throws Exception {
        when(client.indices()).thenReturn(indices);

        indexManager.createAnyIndex(
                "Master", AnyTypeKind.GROUP, indexManager.defaultSettings(), indexManager.defaultAnyMapping());

        ArgumentCaptor<CreateIndexRequest> captor = ArgumentCaptor.forClass(CreateIndexRequest.class);
        verify(indices).create(captor.capture());
        assertThat(captor.getValue().index()).isEqualTo("master_group");
        assertThat(captor.getValue().settings().numberOfShards()).isEqualTo("3");
        assertThat(captor.getValue().mappings().dynamicTemplates()).hasSize(1);
        verify(indices, never()).delete(any(DeleteIndexRequest.class));
    }

    @Test
    public void createAnyIndexAfterFailure() throws Exception {
        when(client.indices()).thenReturn(indices);
        when(indices.create(any(CreateIndexRequest.class))).
                thenThrow(indexAlreadyExists()).
                thenReturn(null);

        indexManager.createAnyIndex(
                "Master", AnyTypeKind.USER, indexManager.defaultSettings(), indexManager.defaultAnyMapping());

        verify(indices, times(2)).create(any(CreateIndexRequest.class));
        ArgumentCaptor<DeleteIndexRequest> captor = ArgumentCaptor.forClass(DeleteIndexRequest.class);
        verify(indices).delete(captor.capture());
        assertThat(captor.getValue().index()).containsExactly("master_user");
    }

    @Test
    public void createRealmIndex() throws Exception {
        when(client.indices()).thenReturn(indices);

        indexManager.createRealmIndex("Master", indexManager.defaultSettings(), indexManager.defaultRealmMapping());

        ArgumentCaptor<CreateIndexRequest> captor = ArgumentCaptor.forClass(CreateIndexRequest.class);
        verify(indices).create(captor.capture());
        assertThat(captor.getValue().index()).isEqualTo("master_realm");
        verify(indices, never()).delete(any(DeleteIndexRequest.class));
    }

    @Test
    public void createAuditIndexAfterFailure() throws Exception {
        when(client.indices()).thenReturn(indices);
        when(indices.create(any(CreateIndexRequest.class))).
                thenThrow(indexAlreadyExists()).
                thenReturn(null);

        indexManager.createAuditIndex("Master", indexManager.defaultSettings(), indexManager.defaultAuditMapping());

        verify(indices, times(2)).create(any(CreateIndexRequest.class));
        ArgumentCaptor<DeleteIndexRequest> captor = ArgumentCaptor.forClass(DeleteIndexRequest.class);
        verify(indices).delete(captor.capture());
        assertThat(captor.getValue().index()).containsExactly("master_audit");
    }

    @Test
    public void removeIndexes() throws Exception {
        when(client.indices()).thenReturn(indices);

        indexManager.removeAnyIndex("Master", AnyTypeKind.ANY_OBJECT);
        indexManager.removeRealmIndex("Master");
        indexManager.removeAuditIndex("Master");

        ArgumentCaptor<DeleteIndexRequest> captor = ArgumentCaptor.forClass(DeleteIndexRequest.class);
        verify(indices, times(3)).delete(captor.capture());
        assertThat(captor.getAllValues().get(0).index()).containsExactly("master_any_object");
        assertThat(captor.getAllValues().get(1).index()).containsExactly("master_realm");
        assertThat(captor.getAllValues().get(2).index()).containsExactly("master_audit");
    }

    @Test
    public void entityAnyDelete() throws Exception {
        AnyType anyType = mock(AnyType.class);
        when(anyType.getKind()).thenReturn(AnyTypeKind.USER);
        User user = mock(User.class);
        when(user.getKey()).thenReturn("user-key");
        when(user.getType()).thenReturn(anyType);

        indexManager.entity(new EntityLifecycleEvent<>(this, SyncDeltaType.DELETE, user, "Master"));
        indexManager.flush();

        ArgumentCaptor<BulkRequest> captor = ArgumentCaptor.forClass(BulkRequest.class);
        verify(client).bulk(captor.capture());
        assertThat(captor.getValue().operations()).hasSize(1);
        assertThat(captor.getValue().operations().get(0).isDelete()).isTrue();
        assertThat(captor.getValue().operations().get(0).delete().index()).isEqualTo("master_user");
        assertThat(captor.getValue().operations().get(0).delete().id()).isEqualTo("user-key");
        verifyNoInteractions(elasticsearchUtils);
    }

    @Test
    public void entityAnyUpdate() throws Exception {
        AnyType anyType = mock(AnyType.class);
        when(anyType.getKind()).thenReturn(AnyTypeKind.GROUP);
        Group group = mock(Group.class);
        when(group.getKey()).thenReturn("group-key");
        when(group.getType()).thenReturn(anyType);
        when(elasticsearchUtils.document(group)).thenReturn(Map.of("name", "citizens"));

        indexManager.entity(new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, group, "Master"));
        indexManager.flush();

        ArgumentCaptor<BulkRequest> captor = ArgumentCaptor.forClass(BulkRequest.class);
        verify(client).bulk(captor.capture());
        assertThat(captor.getValue().operations()).hasSize(1);
        BulkOperation operation = captor.getValue().operations().get(0);
        assertThat(operation.isIndex()).isTrue();
        assertThat(operation.index().index()).isEqualTo("master_group");
        assertThat(operation.index().id()).isEqualTo("group-key");
        assertThat(operation.index().document()).isEqualTo(Map.of("name", "citizens"));
        verify(client, never()).delete(any(DeleteRequest.class));
        verify(client, never()).index(any(IndexRequest.class));
    }

    @Test
    public void entityRealmDelete() throws Exception {
        Realm realm = mock(Realm.class);
        when(realm.getKey()).thenReturn("realm-key");

        indexManager.entity(new EntityLifecycleEvent<>(this, SyncDeltaType.DELETE, realm, "Master"));

        ArgumentCaptor<DeleteRequest> captor = ArgumentCaptor.forClass(DeleteRequest.class);
        verify(client).delete(captor.capture());
        assertThat(captor.getValue().index()).isEqualTo("master_realm");
        assertThat(captor.getValue().id()).isEqualTo("realm-key");
        assertThat(captor.getValue().refresh()).isEqualTo(Refresh.True);
        verifyNoInteractions(elasticsearchUtils);
    }

    @Test
    public void entityRealmUpdate() throws Exception {
        Realm realm = mock(Realm.class);
        when(realm.getKey()).thenReturn("realm-key");
        when(elasticsearchUtils.document(realm)).thenReturn(Map.of("name", "citizens"));

        indexManager.entity(new EntityLifecycleEvent<>(this, SyncDeltaType.CREATE, realm, "Master"));

        verify(client).index(ArgumentMatchers.<IndexRequest<Map<String, Object>>>argThat(
                request -> "master_realm".equals(request.index())
                && "realm-key".equals(request.id())
                && Refresh.True.equals(request.refresh())
                && Map.of("name", "citizens").equals(request.document())));
    }

    @Test
    public void entityNotIndexable() throws Exception {
        Entity entity = mock(Entity.class);

        indexManager.entity(new EntityLifecycleEvent<>(this, SyncDeltaType.UPDATE, entity, "Master"));

        verifyNoInteractions(client, elasticsearchUtils);
    }

    @Test
    public void audit() throws Exception {
        AuditEvent auditEvent = mock(AuditEvent.class);
        when(elasticsearchUtils.document(auditEvent)).thenReturn(Map.of("who", "admin"));

        indexManager.audit("Master", auditEvent);
        indexManager.flush();

        ArgumentCaptor<BulkRequest> captor = ArgumentCaptor.forClass(BulkRequest.class);
        verify(client).bulk(captor.capture());
        assertThat(captor.getValue().operations()).hasSize(1);
        BulkOperation operation = captor.getValue().operations().get(0);
        assertThat(operation.isIndex()).isTrue();
        assertThat(operation.index().index()).isEqualTo("master_audit");
        assertThat(operation.index().id()).isNull();
        assertThat(operation.index().document()).isEqualTo(Map.of("who", "admin"));
    }
}
