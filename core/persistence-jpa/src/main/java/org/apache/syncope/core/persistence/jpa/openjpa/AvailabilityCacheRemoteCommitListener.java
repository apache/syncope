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

import java.io.Serializable;
import java.util.Collection;
import javax.cache.Cache;
import javax.cache.CacheManager;
import org.apache.openjpa.event.RemoteCommitEvent;
import org.apache.openjpa.event.RemoteCommitListener;
import org.apache.openjpa.util.StringId;
import org.apache.syncope.core.persistence.api.ApplicationContextProvider;
import org.apache.syncope.core.persistence.jpa.entity.JPAAuditConf;
import org.apache.syncope.core.persistence.jpa.entity.JPANotification;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.apache.syncope.core.provisioning.api.notification.NotificationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;

/**
 * Invalidates the local audit / notification availability caches when the relevant configuration is changed by
 * another node in the OpenJPA cluster, so that all the instances keep a consistent view.
 */
public class AvailabilityCacheRemoteCommitListener implements RemoteCommitListener, Serializable {

    private static final long serialVersionUID = 5260753255454140460L;

    private static final Logger LOG = LoggerFactory.getLogger(AvailabilityCacheRemoteCommitListener.class);

    protected static boolean isAuditOrNotification(final Object id) {
        return id instanceof StringId stringId
                && (JPAAuditConf.class.isAssignableFrom(stringId.getType())
                || JPANotification.class.isAssignableFrom(stringId.getType()));
    }

    protected static void clear(final CacheManager cacheManager, final String name) {
        Cache<?, ?> cache = cacheManager.getCache(name);
        if (cache != null) {
            cache.clear();
        }
    }

    protected void invalidate() {
        ApplicationContext ctx = ApplicationContextProvider.getApplicationContext();
        if (ctx == null) {
            return;
        }

        try {
            CacheManager cacheManager = ctx.getBean(CacheManager.class);
            clear(cacheManager, AuditManager.CACHE);
            clear(cacheManager, NotificationManager.CACHE);
        } catch (Exception e) {
            LOG.warn("Could not invalidate audit / notification availability caches", e);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public void afterCommit(final RemoteCommitEvent event) {
        if (event.getPayloadType() == RemoteCommitEvent.PAYLOAD_EXTENTS) {
            return;
        }

        boolean changed = ((Collection<Object>) event.getUpdatedObjectIds()).stream().
                anyMatch(AvailabilityCacheRemoteCommitListener::isAuditOrNotification)
                || ((Collection<Object>) event.getDeletedObjectIds()).stream().
                        anyMatch(AvailabilityCacheRemoteCommitListener::isAuditOrNotification);

        if (event.getPayloadType() == RemoteCommitEvent.PAYLOAD_OIDS_WITH_ADDS) {
            changed = changed || ((Collection<Object>) event.getPersistedObjectIds()).stream().
                    anyMatch(AvailabilityCacheRemoteCommitListener::isAuditOrNotification);
        }

        if (changed) {
            invalidate();
        }
    }

    @Override
    public void close() {
        // nothing to do
    }
}
