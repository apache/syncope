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
package org.apache.syncope.core.persistence.jpa.spring;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.spi.PersistenceUnitInfo;
import javax.cache.Cache;
import javax.cache.CacheManager;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.core.persistence.jpa.ConnectorManagerCacheEntryListener;
import org.apache.syncope.core.persistence.jpa.ImplementationManagerCacheEntryListener;
import org.apache.syncope.core.persistence.jpa.entity.JPAConnInstance;
import org.apache.syncope.core.persistence.jpa.entity.JPAExternalResource;
import org.apache.syncope.core.persistence.jpa.entity.JPAImplementation;
import org.hibernate.cache.spi.support.RegionNameQualifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DomainEntityManagerFactoryBeanTest {

    private CacheManager cacheManager;

    private Cache<Object, Object> connInstanceCache;

    private Cache<Object, Object> externalResourceCache;

    private Cache<Object, Object> implementationCache;

    private DomainEntityManagerFactoryBean bean;

    protected static String regionName(final Class<?> entityClass) {
        return RegionNameQualifier.INSTANCE.qualify(SyncopeConstants.MASTER_DOMAIN, entityClass.getName());
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        cacheManager = mock(CacheManager.class);
        connInstanceCache = mock(Cache.class);
        externalResourceCache = mock(Cache.class);
        implementationCache = mock(Cache.class);

        when(cacheManager.<Object, Object>getCache(regionName(JPAConnInstance.class))).thenReturn(connInstanceCache);
        when(cacheManager.<Object, Object>getCache(regionName(JPAExternalResource.class))).
                thenReturn(externalResourceCache);
        when(cacheManager.<Object, Object>getCache(regionName(JPAImplementation.class))).
                thenReturn(implementationCache);

        bean = new DomainEntityManagerFactoryBean(cacheManager);
        bean.setPersistenceUnitName(SyncopeConstants.MASTER_DOMAIN);
    }

    @Test
    void listenersRegisteredAfterSessionFactoryBuild() {
        bean.setConnectorManagerCacheEntryListener(mock(ConnectorManagerCacheEntryListener.class));
        bean.setImplementationManagerCacheEntryListener(mock(ImplementationManagerCacheEntryListener.class));

        // Hibernate ORM creates the JCache regions only while building the SessionFactory:
        // at setter time there is no cache to register the listeners on
        verifyNoInteractions(connInstanceCache, externalResourceCache, implementationCache);

        bean.postProcessEntityManagerFactory(
                mock(EntityManagerFactory.class), mock(PersistenceUnitInfo.class));

        verify(connInstanceCache).registerCacheEntryListener(any());
        verify(externalResourceCache).registerCacheEntryListener(any());
        verify(implementationCache).registerCacheEntryListener(any());
    }

    @Test
    void missingRegionsAreIgnored() {
        CacheManager emptyCacheManager = mock(CacheManager.class);
        DomainEntityManagerFactoryBean emptyBean = new DomainEntityManagerFactoryBean(emptyCacheManager);
        emptyBean.setPersistenceUnitName(SyncopeConstants.MASTER_DOMAIN);
        emptyBean.setConnectorManagerCacheEntryListener(mock(ConnectorManagerCacheEntryListener.class));
        emptyBean.setImplementationManagerCacheEntryListener(mock(ImplementationManagerCacheEntryListener.class));

        // entities which are not @Cacheable have no region at all
        emptyBean.postProcessEntityManagerFactory(
                mock(EntityManagerFactory.class), mock(PersistenceUnitInfo.class));

        verifyNoInteractions(connInstanceCache, externalResourceCache, implementationCache);
    }
}
