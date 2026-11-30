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

import java.util.Map;
import javax.sql.DataSource;
import org.apache.syncope.common.lib.SyncopeConstants;
import org.apache.syncope.common.lib.types.ImplementationEngine;
import org.apache.syncope.core.persistence.api.DomainHolder;
import org.apache.syncope.core.persistence.api.SyncopeCoreLoader;
import org.apache.syncope.fit.core.reference.NativeGenerateRandomPasswordPropagationActions;
import org.apache.syncope.fit.core.reference.TestDropdownValueProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Rewrites the Groovy implementations provided by the shared bootstrap dataset after {@code XMLContentLoader} has
 * populated the database and before the shared implementation lookup caches them at startup.
 */
public class NativeFitContentLoader implements SyncopeCoreLoader {

    private static final Logger LOG = LoggerFactory.getLogger(NativeFitContentLoader.class);

    private static final Map<String, String> IMPLEMENTATIONS = Map.of(
            "TestDropdownValueProvider", TestDropdownValueProvider.class.getName(),
            "GenerateRandomPasswordPropagationActions",
                    NativeGenerateRandomPasswordPropagationActions.class.getName());

    private final DomainHolder<?> domainHolder;

    public NativeFitContentLoader(final DomainHolder<?> domainHolder) {
        this.domainHolder = domainHolder;
    }

    @Override
    public int getOrder() {
        // XMLContentLoader runs at 400 and ITImplementationLookup at Integer.MAX_VALUE.
        return 401;
    }

    @Override
    public void load(final String domain) {
        if (!SyncopeConstants.MASTER_DOMAIN.equals(domain)) {
            return;
        }

        DataSource dataSource = (DataSource) domainHolder.getDomains().get(domain);
        if (dataSource == null) {
            return;
        }

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        IMPLEMENTATIONS.forEach((key, body) -> {
            int updated = jdbcTemplate.update(
                    "UPDATE Implementation SET engine = ?, body = ? WHERE id = ? AND engine = ?",
                    ImplementationEngine.JAVA.name(), body, key, ImplementationEngine.GROOVY.name());
            if (updated == 0) {
                jdbcTemplate.update(
                        "UPDATE Implementation SET body = ? WHERE id = ? AND body <> ?",
                        body, key, body);
            }
        });

        LOG.debug("Native FIT implementation bodies rewritten in domain {}", domain);
    }
}
