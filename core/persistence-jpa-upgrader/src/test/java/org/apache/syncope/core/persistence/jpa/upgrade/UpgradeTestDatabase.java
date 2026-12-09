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
package org.apache.syncope.core.persistence.jpa.upgrade;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.StringWriter;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

/**
 * Starts an embedded PostgreSQL instance with a 4.1 database dump, then upgrades it to 4.2 (once).
 * <p>
 * The {@code syncope41.postgresql.sql} dump was taken from a Syncope 4.1 instance started via
 * {@code fit/core-reference} with the default profiles ({@code embedded,all}).
 * </p>
 */
final class UpgradeTestDatabase {

    static final String DRIVER = "org.postgresql.Driver";

    static final String DICTIONARY = "org.apache.openjpa.jdbc.sql.PostgresDictionary";

    static final String SCHEMA_42 = "schema-postgresql.xml";

    static final String DUMP_41 = "syncope41.postgresql.sql";

    static final Supplier<Object> JDBC_URL_SUPPLIER;

    static final DataSource DS;

    private static boolean UPGRADED;

    static {
        try {
            EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
            JdbcTemplate jdbcTemplate = new JdbcTemplate(pg.getPostgresDatabase());
            jdbcTemplate.execute("CREATE DATABASE syncope");

            jdbcTemplate.execute("CREATE USER syncope WITH PASSWORD 'syncope'");
            jdbcTemplate.execute("ALTER DATABASE syncope OWNER TO syncope");

            JDBC_URL_SUPPLIER = () -> pg.getJdbcUrl("syncope", "syncope") + "&stringtype=unspecified";

            DS = pg.getDatabase("syncope", "syncope");

            DatabasePopulatorUtils.execute(
                    new ResourceDatabasePopulator(new ClassPathResource(DUMP_41)), DS);
        } catch (Exception e) {
            throw new IllegalStateException("Could not setup PostgreSQL database", e);
        }
    }

    static synchronized void ensureUpgraded() {
        if (UPGRADED) {
            return;
        }

        execute(generate(SCHEMA_42));

        UPGRADED = true;
    }

    static String generate(final String schema) {
        try {
            StringWriter out = new StringWriter();
            new GenerateUpgradeSQL(PersistenceUpgraderContext.jdbcConfiguration(DS, DRIVER, DICTIONARY, schema)).
                    run(out);
            return out.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Could not generate upgrade statements for " + schema, e);
        }
    }

    static String schemaUpdate(final String schema) {
        try {
            StringWriter out = new StringWriter();
            new GenerateUpgradeSQL(PersistenceUpgraderContext.jdbcConfiguration(DS, DRIVER, DICTIONARY, schema)).
                    schemaUpdate(out);
            return out.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Could not generate schema update statements for " + schema, e);
        }
    }

    static void execute(final String statements) {
        if (statements.isBlank()) {
            return;
        }

        DatabasePopulatorUtils.execute(
                new ResourceDatabasePopulator(new ByteArrayResource(statements.getBytes())), DS);
    }

    private UpgradeTestDatabase() {
    }
}
