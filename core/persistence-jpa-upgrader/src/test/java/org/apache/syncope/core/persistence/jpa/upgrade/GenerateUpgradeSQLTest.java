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

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class GenerateUpgradeSQLTest {

    private static final Map<String, List<String>> BOOLEAN_COLUMNS = Map.ofEntries(
            Map.entry("accountpolicy", List.of("propagatesuspension")),
            Map.entry("attrreleasepolicy", List.of("status")),
            Map.entry("auditconf", List.of("active")),
            Map.entry("externalresource", List.of("enforcemandatorycondition")),
            Map.entry("formpropertydef", List.of(
                    "dropdownfreeform", "dropdownsingleselection", "readable", "required", "writable")),
            Map.entry("linkedaccount", List.of("suspended")),
            Map.entry("livesynctask", List.of(
                    "active", "performcreate", "performdelete", "performupdate", "syncstatus", "remediation")),
            Map.entry("macrotask", List.of("active", "continueonerror", "saveexecs")),
            Map.entry("notification", List.of("active", "selfasrecipient")),
            Map.entry("notificationtask", List.of("executed")),
            Map.entry("passwordpolicy", List.of("allownullpassword")),
            Map.entry("plainschema", List.of("multivalue", "readonly", "uniqueconstraint")),
            Map.entry("propagationpolicy", List.of("fetcharoundprovisioning", "updatedelta")),
            Map.entry("pulltask", List.of(
                    "active", "performcreate", "performdelete", "performupdate", "syncstatus", "remediation")),
            Map.entry("pushtask", List.of(
                    "active", "performcreate", "performdelete", "performupdate", "syncstatus")),
            Map.entry("report", List.of("active")),
            Map.entry("schedtask", List.of("active")),
            Map.entry("syncopeuser", List.of("mustchangepassword", "suspended")));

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
        assertEquals("text", columnType("jobstatus", "jobstatus"));
    }

    @Test
    void booleanColumnsConverted() {
        BOOLEAN_COLUMNS.forEach((table, columns) -> columns.forEach(column ->
                assertEquals("boolean", columnType(table, column), table + "." + column)));
    }

    @Test
    void booleanValuesPreserved() {
        assertTrue(jdbcTemplate().queryForObject(
                "SELECT selfAsRecipient FROM notification WHERE id = ?",
                Boolean.class, "e00945b5-1184-4d43-8e45-4318a8dcdfd4"));
        assertFalse(jdbcTemplate().queryForObject(
                "SELECT selfAsRecipient FROM notification WHERE id = ?",
                Boolean.class, "9e2b911c-25de-4c77-bcea-b86ed9451050"));
        assertFalse(jdbcTemplate().queryForObject(
                "SELECT suspended FROM syncopeuser WHERE username = ?",
                Boolean.class, "rossini"));
    }

    @Test
    void booleanColumnsQueryable() {
        assertTrue(jdbcTemplate().queryForObject(
                "SELECT COUNT(0) FROM syncopeuser WHERE suspended = ?",
                Integer.class, false) > 0);
    }

    @Test
    void booleanConversionHandlesExistingBooleanColumns() {
        JdbcTemplate jdbcTemplate = jdbcTemplate();
        jdbcTemplate.execute("DROP TABLE IF EXISTS boolean_conversion_test");
        jdbcTemplate.execute("CREATE TABLE boolean_conversion_test ("
                + "id INTEGER, int_value INTEGER, bool_value BOOLEAN)");
        try {
            jdbcTemplate.update("INSERT INTO boolean_conversion_test VALUES "
                    + "(1, 0, FALSE), (2, 1, TRUE), (3, NULL, NULL)");
            jdbcTemplate.execute("ALTER TABLE boolean_conversion_test "
                    + "ALTER COLUMN int_value TYPE BOOLEAN USING int_value::text::boolean, "
                    + "ALTER COLUMN bool_value TYPE BOOLEAN USING bool_value::text::boolean");

            assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                    "SELECT int_value FROM boolean_conversion_test WHERE id = 1", Boolean.class));
            assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject(
                    "SELECT int_value FROM boolean_conversion_test WHERE id = 2", Boolean.class));
            assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject(
                    "SELECT bool_value FROM boolean_conversion_test WHERE id = 2", Boolean.class));
            assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                    "SELECT bool_value FROM boolean_conversion_test WHERE id = 1", Boolean.class));
        } finally {
            jdbcTemplate.execute("DROP TABLE IF EXISTS boolean_conversion_test");
        }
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
