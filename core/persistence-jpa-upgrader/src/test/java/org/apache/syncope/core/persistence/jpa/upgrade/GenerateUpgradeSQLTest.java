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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class GenerateUpgradeSQLTest {

    @BeforeAll
    static void upgrade() {
        UpgradeTestDatabase.ensureUpgraded();
    }

    @Test
    void sraRouteRemoved() {
        assertFalse(tableExists("sraroute"));
    }

    @Test
    void columnsWidened() {
        assertEquals("text", columnType("syncopeuser", "password"));
        assertEquals("text", columnType("syncopeuser", "securityanswer"));
        assertEquals("text", columnType("linkedaccount", "password"));
        assertEquals("text", columnType("conninstance", "poolconf"));
    }

    @Test
    void newIndexesCreated() {
        assertTrue(indexExists("auditevent_event_date"));
        assertTrue(indexExists("auditevent_who"));
        assertTrue(indexExists("taskexec1_endindex"));
        assertTrue(indexExists("taskexec2_endindex"));
        assertTrue(indexExists("taskexec3_endindex"));
        assertTrue(indexExists("taskexec4_endindex"));
        assertTrue(indexExists("taskexec5_endindex"));
        assertTrue(indexExists("taskexec6_endindex"));
        assertTrue(indexExists("taskexec7_endindex"));
    }

    @Test
    void schemaUpToDate() {
        assertTrue(UpgradeTestDatabase.schemaUpdate(UpgradeTestDatabase.SCHEMA_42).isBlank());
    }

    private static JdbcTemplate jdbcTemplate() {
        return new JdbcTemplate(UpgradeTestDatabase.DS);
    }

    private static boolean tableExists(final String table) {
        return jdbcTemplate().queryForObject(
                "SELECT COUNT(0) FROM information_schema.tables "
                + "WHERE table_schema = 'public' AND table_name = ?",
                Integer.class, table) > 0;
    }

    private static boolean indexExists(final String index) {
        return jdbcTemplate().queryForObject(
                "SELECT COUNT(0) FROM pg_indexes WHERE schemaname = 'public' AND indexname = ?",
                Integer.class, index) > 0;
    }

    private static String columnType(final String table, final String column) {
        return jdbcTemplate().queryForObject(
                "SELECT data_type FROM information_schema.columns "
                + "WHERE table_schema = 'public' AND table_name = ? AND column_name = ?",
                String.class, table, column);
    }
}
