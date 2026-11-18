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
import jakarta.persistence.PersistenceConfiguration;
import jakarta.persistence.ValidationMode;
import java.util.HashMap;
import java.util.Map;
import javax.cache.CacheManager;
import javax.sql.DataSource;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.core.persistence.jpa.PersistenceProperties;
import org.apache.syncope.core.persistence.jpa.hibernate.DomainJCacheRegionFactory;
import org.apache.syncope.core.persistence.jpa.spring.CommonEntityManagerFactoryConf;
import org.hibernate.cache.jcache.ConfigSettings;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jndi.JndiObjectFactoryBean;

@Configuration(proxyBeanMethods = false)
@ImportRuntimeHints({
    NativeRepositoryRuntimeHints.class,
    NativeAopRuntimeHints.class,
    NativeRESTRuntimeHints.class,
    NativeImplementationRuntimeHints.class,
    NativeJobRuntimeHints.class,
    NativeSpelRuntimeHints.class,
    NativeJacksonRuntimeHints.class,
    NativeEnumRuntimeHints.class,
    NativeSwaggerRuntimeHints.class,
    NativeCaffeineRuntimeHints.class,
    NativeValidationRuntimeHints.class })
public class NativePersistenceContext {

    @Bean
    public CommonEntityManagerFactoryConf commonEMFConf(
            final PersistenceProperties props,
            @Qualifier("MasterDataSource")
            final JndiObjectFactoryBean masterDataSource,
            final CacheManager cacheManager) {

        CommonEntityManagerFactoryConf commonEMFConf = new CommonEntityManagerFactoryConf();
        commonEMFConf.setValidationMode(ValidationMode.NONE);
        commonEMFConf.setPersistenceUnitPostProcessors(new NativePersistenceUnitPostProcessor());
        Map<String, Object> jpaPropertyMap = new HashMap<>();

        jpaPropertyMap.put(PersistenceConfiguration.SCHEMAGEN_DATABASE_ACTION, "update");

        // JSR-107 store-by-value copiers rely on Java serialization, which in a native image requires
        // registering for serialization the whole JPA entity graph (and all the JDK types it references).
        // The second-level and query caches are therefore disabled in native mode; they can be enabled again
        // once a serialization-free copier (or the full serialization metadata) is available.
        jpaPropertyMap.put(AvailableSettings.USE_SECOND_LEVEL_CACHE, "false");
        jpaPropertyMap.put(AvailableSettings.USE_QUERY_CACHE, "false");
        jpaPropertyMap.put(AvailableSettings.CACHE_REGION_FACTORY, DomainJCacheRegionFactory.class.getName());
        jpaPropertyMap.put(ConfigSettings.CACHE_MANAGER, cacheManager);

        jpaPropertyMap.putAll(props.getAdditionalJPAProperties());

        commonEMFConf.setJpaPropertyMap(jpaPropertyMap);

        commonEMFConf.getDomains().put(SyncopeConstants.MASTER_DOMAIN, (DataSource) masterDataSource.getObject());

        return commonEMFConf;
    }

    @Bean
    public JpaRepositoryFactory jpaRepositoryFactory(final EntityManager entityManager) {
        return new NativeJpaRepositoryFactory(entityManager);
    }
}
