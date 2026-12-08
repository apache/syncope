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
package org.apache.syncope.core.persistence.jpa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import javax.cache.CacheManager;
import javax.sql.DataSource;
import org.apache.syncope.core.persistence.jpa.spring.CommonEntityManagerFactoryConf;
import org.hibernate.cfg.AvailableSettings;
import org.junit.jupiter.api.Test;
import org.springframework.jndi.JndiObjectFactoryBean;

class PersistenceContextTest {

    protected CommonEntityManagerFactoryConf commonEMFConf(final PersistenceProperties props) {
        JndiObjectFactoryBean masterDataSource = mock(JndiObjectFactoryBean.class);
        when(masterDataSource.getObject()).thenReturn(mock(DataSource.class));

        return new PersistenceContext().commonEMFConf(props, masterDataSource, mock(CacheManager.class));
    }

    @Test
    void defaultFetchBatchSize() {
        assertThat(new PersistenceProperties().getFetchBatchSize()).isEqualTo(30);
        assertThat(commonEMFConf(new PersistenceProperties()).getJpaPropertyMap().
                get(AvailableSettings.DEFAULT_BATCH_FETCH_SIZE)).isEqualTo(30);
    }

    @Test
    void customFetchBatchSize() {
        PersistenceProperties props = new PersistenceProperties();
        props.setFetchBatchSize(42);

        assertThat(commonEMFConf(props).getJpaPropertyMap().
                get(AvailableSettings.DEFAULT_BATCH_FETCH_SIZE)).isEqualTo(42);
    }

    @Test
    void batchFetchingDisabled() {
        PersistenceProperties props = new PersistenceProperties();
        props.setFetchBatchSize(0);

        assertThat(commonEMFConf(props).getJpaPropertyMap().
                get(AvailableSettings.DEFAULT_BATCH_FETCH_SIZE)).isEqualTo(0);
    }
}
