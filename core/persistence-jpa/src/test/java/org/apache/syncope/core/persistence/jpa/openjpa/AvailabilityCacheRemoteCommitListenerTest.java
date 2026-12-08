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
package org.apache.syncope.core.persistence.jpa.openjpa;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import javax.cache.Cache;
import javax.cache.CacheManager;
import org.apache.openjpa.event.RemoteCommitEvent;
import org.apache.openjpa.util.StringId;
import org.apache.syncope.core.persistence.api.ApplicationContextProvider;
import org.apache.syncope.core.persistence.jpa.entity.JPAAuditConf;
import org.apache.syncope.core.persistence.jpa.entity.JPANotification;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.notification.NotificationManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.context.ConfigurableApplicationContext;

@SuppressWarnings("unchecked")
class AvailabilityCacheRemoteCommitListenerTest {

    private final ConfigurableApplicationContext ctx = mock(ConfigurableApplicationContext.class);

    private final CacheManager cacheManager = mock(CacheManager.class);

    private final Cache<Object, Object> auditCache = mock(Cache.class);

    private final Cache<Object, Object> notificationCache = mock(Cache.class);

    private final AvailabilityCacheRemoteCommitListener listener = new AvailabilityCacheRemoteCommitListener();

    @BeforeEach
    void setUp() {
        when(cacheManager.getCache(AuditManager.CACHE)).thenReturn(auditCache);
        when(cacheManager.getCache(NotificationManager.CACHE)).thenReturn(notificationCache);
        when(ctx.getBean(CacheManager.class)).thenReturn(cacheManager);
    }

    @Test
    void ignoreExtents() {
        RemoteCommitEvent event = mock(RemoteCommitEvent.class);
        when(event.getPayloadType()).thenReturn(RemoteCommitEvent.PAYLOAD_EXTENTS);

        listener.afterCommit(event);

        verifyNoInteractions(auditCache, notificationCache);
    }

    @Test
    void invalidateOnAuditConfUpdate() {
        RemoteCommitEvent event = mock(RemoteCommitEvent.class);
        when(event.getPayloadType()).thenReturn(RemoteCommitEvent.PAYLOAD_OIDS);
        doReturn(List.of(new StringId(JPAAuditConf.class, "key"))).when(event).getUpdatedObjectIds();
        doReturn(List.of()).when(event).getDeletedObjectIds();

        try (MockedStatic<ApplicationContextProvider> provider = mockStatic(ApplicationContextProvider.class)) {
            provider.when(ApplicationContextProvider::getApplicationContext).thenReturn(ctx);
            listener.afterCommit(event);
        }

        verify(auditCache).clear();
        verify(notificationCache).clear();
    }

    @Test
    void invalidateOnNotificationPersist() {
        RemoteCommitEvent event = mock(RemoteCommitEvent.class);
        when(event.getPayloadType()).thenReturn(RemoteCommitEvent.PAYLOAD_OIDS_WITH_ADDS);
        doReturn(List.of()).when(event).getUpdatedObjectIds();
        doReturn(List.of()).when(event).getDeletedObjectIds();
        doReturn(List.of(new StringId(JPANotification.class, "key"))).when(event).getPersistedObjectIds();

        try (MockedStatic<ApplicationContextProvider> provider = mockStatic(ApplicationContextProvider.class)) {
            provider.when(ApplicationContextProvider::getApplicationContext).thenReturn(ctx);
            listener.afterCommit(event);
        }

        verify(auditCache).clear();
        verify(notificationCache).clear();
    }

    @Test
    void ignoreUnrelatedUpdates() {
        RemoteCommitEvent event = mock(RemoteCommitEvent.class);
        when(event.getPayloadType()).thenReturn(RemoteCommitEvent.PAYLOAD_OIDS);
        doReturn(List.of(new StringId(String.class, "key"))).when(event).getUpdatedObjectIds();
        doReturn(List.of()).when(event).getDeletedObjectIds();

        listener.afterCommit(event);

        verifyNoInteractions(auditCache, notificationCache);
    }
}
