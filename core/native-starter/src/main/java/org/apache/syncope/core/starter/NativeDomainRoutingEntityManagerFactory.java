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

import java.util.Objects;
import javax.cache.CacheManager;
import javax.sql.DataSource;
import org.apache.syncope.common.keymaster.client.api.model.JPADomain;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.core.persistence.api.dao.ExternalResourceDAO;
import org.apache.syncope.core.persistence.jpa.ConnectorManagerCacheEntryListener;
import org.apache.syncope.core.persistence.jpa.ImplementationManagerCacheEntryListener;
import org.apache.syncope.core.persistence.jpa.PersistenceProperties;
import org.apache.syncope.core.persistence.jpa.spring.CommonEntityManagerFactoryConf;
import org.apache.syncope.core.persistence.jpa.spring.DomainEntityManagerFactoryBean;
import org.apache.syncope.core.persistence.jpa.spring.DomainRoutingEntityManagerFactory;
import org.apache.syncope.core.provisioning.api.ConnectorManager;
import org.springframework.jndi.JndiObjectFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

/**
 * Extension of {@link DomainRoutingEntityManagerFactory} that does <b>not</b> register the
 * {@code META-INF/spring-orm.xml} mapping resource.
 *
 * <p>
 * That file is parsed through glassfish Jakarta XML Binding, which requires reflection on the
 * {@code org.hibernate.boot.jaxb.**} mapping classes - not supported in a native image.
 * Skipping it avoids JAXB altogether: entities are mapped through annotations only
 * ({@code plainAttrs} is already {@link jakarta.persistence.Convert}ted) and is stored as text
 * instead of native JSONB.
 *
 * <p>
 * Classpath scanning ({@code packagesToScan}) cannot resolve {@code *.class} resources in a native
 * image either, so the JPA entity classes are registered explicitly through a
 * {@link NativePersistenceUnitPostProcessor}.
 */
public class NativeDomainRoutingEntityManagerFactory extends DomainRoutingEntityManagerFactory {

    private static final long serialVersionUID = 9013192242319940958L;

    public NativeDomainRoutingEntityManagerFactory(
            final CommonEntityManagerFactoryConf commonEMFConf,
            final ConnectorManager connectorManager,
            final ExternalResourceDAO resourceDAO) {

        super(commonEMFConf, connectorManager, resourceDAO);
    }

    @Override
    public void master(
            final PersistenceProperties props,
            final JndiObjectFactoryBean dataSource,
            final CacheManager cacheManager) {

        HibernateJpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        vendorAdapter.setShowSql(false);
        vendorAdapter.setGenerateDdl(true);
        vendorAdapter.setDatabasePlatform(props.getDomain().getFirst().getDatabasePlatform());

        DomainEntityManagerFactoryBean emf = new DomainEntityManagerFactoryBean(cacheManager);
        emf.setPersistenceUnitName(SyncopeConstants.MASTER_DOMAIN);
        // NOTE: intentionally not calling setMappingResources(...) to avoid JAXB parsing of spring-orm.xml
        emf.setDataSource(Objects.requireNonNull((DataSource) dataSource.getObject()));
        emf.setJpaVendorAdapter(vendorAdapter);
        emf.setCommonEntityManagerFactoryConf(commonEMFConf);
        emf.setPersistenceUnitPostProcessors(new NativePersistenceUnitPostProcessor());
        emf.setConnectorManagerCacheEntryListener(
                SyncopeConstants.MASTER_DOMAIN,
                new ConnectorManagerCacheEntryListener(
                        this, connectorManager, resourceDAO, SyncopeConstants.MASTER_DOMAIN));
        emf.setImplementationManagerCacheEntryListener(
                SyncopeConstants.MASTER_DOMAIN,
                new ImplementationManagerCacheEntryListener(this, SyncopeConstants.MASTER_DOMAIN));

        addToJpaPropertyMap(
                emf,
                vendorAdapter,
                props.getDomain().getFirst().getDbSchema(),
                SyncopeConstants.MASTER_DOMAIN);

        emf.afterPropertiesSet();

        delegates.put(SyncopeConstants.MASTER_DOMAIN, emf.getObject());
    }

    @Override
    public void domain(
            final JPADomain domain,
            final DataSource dataSource,
            final CacheManager cacheManager) {

        HibernateJpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        vendorAdapter.setShowSql(false);
        vendorAdapter.setGenerateDdl(true);
        vendorAdapter.setDatabasePlatform(domain.getDatabasePlatform());

        DomainEntityManagerFactoryBean emf = new DomainEntityManagerFactoryBean(cacheManager);
        emf.setPersistenceUnitName(domain.getKey());
        // NOTE: intentionally not calling setMappingResources(...) to avoid JAXB parsing of spring-orm.xml
        emf.setDataSource(dataSource);
        emf.setJpaVendorAdapter(vendorAdapter);
        emf.setCommonEntityManagerFactoryConf(commonEMFConf);
        emf.setPersistenceUnitPostProcessors(new NativePersistenceUnitPostProcessor());
        emf.setConnectorManagerCacheEntryListener(
                domain.getKey(),
                new ConnectorManagerCacheEntryListener(this, connectorManager, resourceDAO, domain.getKey()));
        emf.setImplementationManagerCacheEntryListener(
                domain.getKey(),
                new ImplementationManagerCacheEntryListener(this, domain.getKey()));

        addToJpaPropertyMap(emf, vendorAdapter, domain.getDbSchema(), domain.getKey());

        emf.afterPropertiesSet();

        delegates.put(domain.getKey(), emf.getObject());
    }
}
