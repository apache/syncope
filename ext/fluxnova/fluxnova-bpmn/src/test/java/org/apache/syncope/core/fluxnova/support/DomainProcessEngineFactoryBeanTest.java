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
package org.apache.syncope.core.fluxnova.support;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Set;
import javax.sql.DataSource;
import org.apache.syncope.core.fluxnova.impl.FluxnovaWorkflowUtils;
import org.apache.syncope.core.persistence.api.DomainHolder;
import org.finos.fluxnova.bpm.engine.ProcessEngine;
import org.finos.fluxnova.bpm.engine.spring.SpringProcessEngineConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;

class DomainProcessEngineFactoryBeanTest {

    private final ApplicationContext ctx = mock(ApplicationContext.class);

    private final DataSource dataSource = mock(DataSource.class);

    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);

    private final SpringProcessEngineConfiguration conf = mock(SpringProcessEngineConfiguration.class);

    private final ProcessEngine processEngine = mock(ProcessEngine.class);

    @SuppressWarnings("unchecked")
    private final DomainHolder<DataSource> domainHolder = mock(DomainHolder.class);

    private final DomainProcessEngineFactoryBean factoryBean = new DomainProcessEngineFactoryBean(ctx);

    private void givenContext() {
        when(ctx.getBean("domainTransactionManager", PlatformTransactionManager.class)).thenReturn(transactionManager);
        when(ctx.getBean(SpringProcessEngineConfiguration.class)).thenReturn(conf);
        when(conf.buildProcessEngine()).thenReturn(processEngine);
    }

    @Test
    void buildConfiguresTemplateForTheGivenDomain() {
        givenContext();

        factoryBean.build(dataSource);

        verify(ctx).getBean("domainTransactionManager", PlatformTransactionManager.class);
        verify(conf).setDataSource(dataSource);
        verify(conf).setTransactionManager(transactionManager);
        verify(conf).setTransactionsExternallyManaged(true);
        verify(conf).buildProcessEngine();
    }

    @Test
    void buildDoesNotInstantiateFluxnovaUtils() {
        givenContext();

        factoryBean.build(dataSource);

        verify(ctx, never()).getBeansOfType(FluxnovaWorkflowUtils.class);
    }

    @Test
    void getObjectCreatesOneEnginePerDomain() {
        givenContext();
        when(domainHolder.getDomains()).thenReturn(Map.of("idrepo", dataSource, "idm", dataSource, "am", dataSource));
        when(ctx.getBean(DomainHolder.class)).thenReturn(domainHolder);

        DomainProcessEngine engine = factoryBean.getObject();

        assertEquals(Set.of("idrepo", "idm", "am"), engine.getEngines().keySet());
        engine.getEngines().values().forEach(inner -> assertSame(processEngine, inner));
    }

    @Test
    void loadAddsEngineForSingleDomain() {
        givenContext();
        when(domainHolder.getDomains()).thenReturn(Map.of("idm", dataSource));
        when(ctx.getBean(DomainHolder.class)).thenReturn(domainHolder);

        factoryBean.load("idm");

        DomainProcessEngine engine = factoryBean.getObject();
        assertArrayEquals(new String[] { "idm" }, engine.getEngines().keySet().toArray());
        assertSame(processEngine, engine.getEngines().get("idm"));
    }

    @Test
    void preDestroysClosesEveryInnerEngine() {
        givenContext();
        when(domainHolder.getDomains()).thenReturn(Map.of("idm", dataSource, "am", dataSource));
        when(ctx.getBean(DomainHolder.class)).thenReturn(domainHolder);

        factoryBean.getObject();
        factoryBean.preDestroy();

        verify(processEngine, times(2)).close();
    }

    @Test
    void returnsTheSameEngineAfterFirstBuild() {
        givenContext();
        when(domainHolder.getDomains()).thenReturn(Map.of("idm", dataSource));
        when(ctx.getBean(DomainHolder.class)).thenReturn(domainHolder);

        DomainProcessEngine engine = factoryBean.getObject();

        assertSame(engine, factoryBean.getObject());
    }

    @Test
    void unknownDomainIsNotResolved() {
        givenContext();
        when(domainHolder.getDomains()).thenReturn(Map.of("idm", dataSource));
        when(ctx.getBean(DomainHolder.class)).thenReturn(domainHolder);

        factoryBean.load("idm");

        DomainProcessEngine engine = factoryBean.getObject();
        assertNull(engine.getEngines().get("idrepo"));
    }

    @Test
    void orderIs300() {
        assertEquals(300, factoryBean.getOrder());
    }
}
