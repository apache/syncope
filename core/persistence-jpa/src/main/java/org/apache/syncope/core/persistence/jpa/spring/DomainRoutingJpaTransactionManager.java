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

import javax.sql.DataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;

/**
 * {@link JpaTransactionManager} exposing the JDBC connection of the current domain, so that other participants in
 * the same Spring transaction can obtain it via {@link DataSource} instead of opening a separate connection.
 */
public class DomainRoutingJpaTransactionManager extends JpaTransactionManager {

    private static final long serialVersionUID = -2779116561654004117L;

    public DomainRoutingJpaTransactionManager(final DomainRoutingEntityManagerFactory entityManagerFactory) {
        super(entityManagerFactory);

        HibernateJpaDialect jpaDialect = new HibernateJpaDialect();
        jpaDialect.setPrepareConnection(false);
        setJpaDialect(jpaDialect);
    }

    @Override
    public DataSource getDataSource() {
        return ((DomainRoutingEntityManagerFactory) obtainEntityManagerFactory()).getCurrentDataSource();
    }
}
