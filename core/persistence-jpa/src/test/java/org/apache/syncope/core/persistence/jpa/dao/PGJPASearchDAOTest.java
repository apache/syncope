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
package org.apache.syncope.core.persistence.jpa.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;
import org.apache.syncope.common.lib.types.AttrSchemaType;
import org.apache.syncope.core.persistence.api.dao.PlainSchemaDAO;
import org.apache.syncope.core.persistence.api.dao.search.AttrCond;
import org.apache.syncope.core.persistence.api.entity.PlainAttrValue;
import org.apache.syncope.core.persistence.api.entity.PlainSchema;
import org.apache.syncope.core.persistence.jpa.dao.SearchSupport.SearchView;
import org.junit.jupiter.api.Test;

class PGJPASearchDAOTest {

    protected static PlainSchema schema(final AttrSchemaType type) {
        PlainSchema schema = mock(PlainSchema.class);
        when(schema.getKey()).thenReturn("testDropdown");
        when(schema.getType()).thenReturn(type);
        return schema;
    }

    protected static AttrCond cond(final AttrCond.Type type, final String expression) {
        AttrCond cond = new AttrCond(type);
        cond.setSchema("testDropdown");
        cond.setExpression(expression);
        return cond;
    }

    protected static String anyClause(
            final AttrSchemaType schemaType, final AttrCond.Type type, final String expression) {

        PGJPAAnySearchDAO dao = new PGJPAAnySearchDAO(
                null, null, null, null, null, null, null, null, null);
        return dao.filJSONAttrQuery(
                new SearchView("t", "SyncopeUser"),
                new PlainAttrValue(),
                schema(schemaType),
                cond(type, expression),
                false).
                getClause();
    }

    protected static String realmClause(
            final AttrSchemaType schemaType, final AttrCond.Type type, final String expression) {

        PGJPARealmSearchDAO dao = new PGJPARealmSearchDAO(null, null, null, null, null, null, null);
        return dao.filJSONAttrQuery(
                new PlainAttrValue(),
                schema(schemaType),
                cond(type, expression),
                false).
                getClause();
    }

    @Test
    void escapeIfString() {
        assertEquals(
                "\"a''b\\\"c\\\\d\"",
                JPASQLUtils.escapeIfString("a'b\"c\\d", true));
        assertEquals(
                "a'b\"c\\d",
                JPASQLUtils.escapeIfString("a'b\"c\\d", false));
        assertEquals(
                "\"x\\nWHERE 1=1 --\"",
                JPASQLUtils.escapeIfString("x\nWHERE 1=1 --", true));
    }

    @Test
    void escapeForLikeRegex() {
        assertEquals(
                "a\\)\\\"''b\\\\c",
                JPASQLUtils.escapeForLikeRegex("a)\"'b\\c"));
        assertEquals(
                "x\\nWHERE",
                JPASQLUtils.escapeForLikeRegex("x\nWHERE"));
    }

    @Test
    void dropdownValuesAreQuotedAndEscaped() {
        assertEquals(
                "jsonb_path_exists(\"testDropdown\", '$[*] ? (@.stringValue == \"x''test\")')",
                anyClause(AttrSchemaType.Dropdown, AttrCond.Type.EQ, "x'test"));
        assertEquals(
                "jsonb_path_exists(\"testDropdown\", '$[*] ? (@.stringValue == \"42\")')",
                anyClause(AttrSchemaType.Dropdown, AttrCond.Type.EQ, "42"));
        assertEquals(
                "jsonb_path_exists(\"testDropdown\", "
                + "'$[*] ? (@.stringValue >= \"x'') OR 1=1 --\")')",
                anyClause(AttrSchemaType.Dropdown, AttrCond.Type.GE, "x') OR 1=1 --"));
    }

    @Test
    void numericAndBooleanValuesAreNotQuotedOnlyWhenParsed() {
        assertEquals(
                "jsonb_path_exists(\"testDropdown\", '$[*] ? (@.longValue == 42)')",
                anyClause(AttrSchemaType.Long, AttrCond.Type.EQ, "42"));
        assertEquals(
                "jsonb_path_exists(\"testDropdown\", '$[*] ? (@.longValue == \"4''2\")')",
                anyClause(AttrSchemaType.Long, AttrCond.Type.EQ, "4'2"));
        assertEquals(
                "jsonb_path_exists(\"testDropdown\", '$[*] ? (@.doubleValue == 1)')",
                anyClause(AttrSchemaType.Double, AttrCond.Type.EQ, "1"));
        assertEquals(
                "jsonb_path_exists(\"testDropdown\", '$[*] ? (@.doubleValue == \"1''2\")')",
                anyClause(AttrSchemaType.Double, AttrCond.Type.EQ, "1'2"));
        assertEquals(
                "jsonb_path_exists(\"testDropdown\", '$[*] ? (@.booleanValue == true)')",
                anyClause(AttrSchemaType.Boolean, AttrCond.Type.EQ, "true"));
        assertEquals(
                "jsonb_path_exists(\"testDropdown\", '$[*] ? (@.booleanValue == \"true'' OR 1\")')",
                anyClause(AttrSchemaType.Boolean, AttrCond.Type.EQ, "true' OR 1"));
    }

    @Test
    void schemaKeyIsQuotedAndEscapedInFromClause() {
        PlainSchema schema = mock(PlainSchema.class);
        when(schema.getKey()).thenReturn("x --");
        when(schema.getType()).thenReturn(AttrSchemaType.String);
        when(schema.isUniqueConstraint()).thenReturn(false);

        PlainSchemaDAO schemaDAO = mock(PlainSchemaDAO.class);
        doReturn(Optional.of(schema)).when(schemaDAO).findById("x --");

        PGJPAAnySearchDAO dao = new PGJPAAnySearchDAO(
                null, null, null, null, schemaDAO, null, null, null, null);
        String from = dao.buildFrom(Set.of(new SearchView("t", "SyncopeUser")), Set.of("x --"), null);

        assertTrue(from.contains("AS \"x --\""));
        assertFalse(from.contains("AS x --"));
        assertTrue(from.contains("@.schema==\"x --\""));
    }

    @Test
    void realmDropdownValuesAreQuotedAndEscaped() {
        assertEquals(
                "jsonb_path_exists(r.plainAttrs, "
                + "'$[*] ? (@.schema == \"testDropdown\").values[*] ? (@.stringValue == \"x''test\")')",
                realmClause(AttrSchemaType.Dropdown, AttrCond.Type.EQ, "x'test"));
        assertEquals(
                "jsonb_path_exists(r.plainAttrs, "
                + "'$[*] ? (@.schema == \"testDropdown\").values[*] ? "
                + "(@.stringValue > \"x'') OR 1=1 --\")')",
                realmClause(AttrSchemaType.Dropdown, AttrCond.Type.GT, "x') OR 1=1 --"));
    }
}
