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
package org.apache.syncope.core.starter;

import jakarta.persistence.EntityManager;
import javax.cache.CacheManager;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.jpa.PersistenceProperties;
import org.apache.syncope.core.persistence.jpa.spring.CommonEntityManagerFactoryConf;
import org.apache.syncope.core.persistence.jpa.spring.DomainRoutingEntityManagerFactory;
import org.apache.syncope.core.provisioning.api.ConnectorManager;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jndi.JndiObjectFactoryBean;

@Configuration(proxyBeanMethods = false)
@ImportRuntimeHints({
    NativeRepositoryRuntimeHints.class,
    NativeAopRuntimeHints.class,
    NativeRestRuntimeHints.class,
    NativeImplementationRuntimeHints.class,
    NativeJobRuntimeHints.class,
    NativeSpelRuntimeHints.class,
    NativeJacksonRuntimeHints.class,
    NativeSwaggerRuntimeHints.class,
    NativeCacheRuntimeHints.class,
    NativeValidationRuntimeHints.class })
public class NativePersistenceContext {

    @Bean
    public DomainRoutingEntityManagerFactory entityManagerFactory(
            final PersistenceProperties props,
            @Qualifier("MasterDataSource")
            final JndiObjectFactoryBean masterDataSource,
            final CommonEntityManagerFactoryConf commonEMFConf,
            final @Lazy ConnectorManager connectorManager,
            final @Lazy ExternalResourceDAO resourceDAO,
            final CacheManager cacheManager) {

        NativeDomainRoutingEntityManagerFactory emf = new NativeDomainRoutingEntityManagerFactory(
                commonEMFConf, connectorManager, resourceDAO);
        emf.master(props, masterDataSource, cacheManager);
        return emf;
    }

    @Bean
    public JpaRepositoryFactory jpaRepositoryFactory(final EntityManager entityManager) {
        return new NativeJpaRepositoryFactory(entityManager);
    }
}
