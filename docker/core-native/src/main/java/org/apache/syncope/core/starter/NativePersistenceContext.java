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
import org.apache.syncope.core.persistence.jpa.spring.NativeJpaRepositoryFactory;
import org.apache.syncope.core.provisioning.java.pushpull.PushResultHandlerDispatcher;
import org.apache.syncope.core.starter.hints.NativeAopRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeCaffeineRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeEnumRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeImplementationRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeJacksonRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeJobRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeRESTRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeRepositoryRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeSpelRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeSwaggerRuntimeHints;
import org.apache.syncope.core.starter.hints.NativeValidationRuntimeHints;
import org.hibernate.cache.jcache.ConfigSettings;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.beans.factory.annotation.AutowiredAnnotationBeanPostProcessor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.context.annotation.Scope;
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

    /**
     * Spring AOT does not necessarily register the annotation-injection post-processor in the native context, while
     * Core creates several objects at run time via {@code BeanFactory.createBean(Class)} and relies on
     * {@code @Autowired} fields being populated.
     *
     * @return post-processor registering an {@link AutowiredAnnotationBeanPostProcessor} only if the bean factory
     *         does not already provide one
     */
    @Bean
    public static BeanFactoryPostProcessor autowiredAnnotationBeanPostProcessorRegistration() {
        return beanFactory -> {
            if (beanFactory.getBeanNamesForType(AutowiredAnnotationBeanPostProcessor.class).length == 0) {
                AutowiredAnnotationBeanPostProcessor postProcessor = new AutowiredAnnotationBeanPostProcessor();
                postProcessor.setBeanFactory(beanFactory);
                beanFactory.registerSingleton("autowiredAnnotationBeanPostProcessor", postProcessor);
            }
        };
    }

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
        jpaPropertyMap.put(AvailableSettings.DEFAULT_BATCH_FETCH_SIZE, props.getFetchBatchSize());

        jpaPropertyMap.putAll(props.getAdditionalJPAProperties());

        commonEMFConf.setJpaPropertyMap(jpaPropertyMap);

        commonEMFConf.getDomains().put(SyncopeConstants.MASTER_DOMAIN, (DataSource) masterDataSource.getObject());

        return commonEMFConf;
    }

    /**
     * Push jobs create this transactional dispatcher at run time via {@code BeanFactory.createBean(Class)}, so Spring
     * AOT cannot see it and does not generate its class-based proxy. Declaring the same type as a prototype bean here
     * makes AOT emit the proxy class that the run-time creation will then load instead of generating one.
     *
     * @return result handler dispatcher
     */
    @Bean
    @Scope("prototype")
    public PushResultHandlerDispatcher pushResultHandlerDispatcher() {
        return new PushResultHandlerDispatcher();
    }

    @Bean
    public JpaRepositoryFactory jpaRepositoryFactory(final EntityManager entityManager) {
        return new NativeJpaRepositoryFactory(entityManager);
    }
}
