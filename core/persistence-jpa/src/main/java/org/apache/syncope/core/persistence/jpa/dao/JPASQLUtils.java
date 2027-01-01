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

import jakarta.persistence.Query;
import java.util.List;

public final class JPASQLUtils {

    public static final String REGEX_CHARS = "!$()*+.:<=>?[\\]^{|}-";

    public static int setParameter(final List<Object> parameters, final Object parameter) {
        parameters.add(parameter);
        return parameters.size();
    }

    public static void fillWithParameters(final Query query, final List<Object> parameters) {
        for (int i = 0; i < parameters.size(); i++) {
            if (parameters.get(i) instanceof Boolean aBoolean) {
                query.setParameter(i + 1, aBoolean ? 1 : 0);
            } else {
                query.setParameter(i + 1, parameters.get(i));
            }
        }
    }

    public static String quoteIdentifier(final String identifier, final char quote) {
        String quoteString = String.valueOf(quote);
        return quote + identifier.replace(quoteString, quoteString + quote) + quote;
    }

    public static String escapeControlChars(final String value) {
        StringBuilder output = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\n' ->
                    output.append("\\n");
                case '\r' ->
                    output.append("\\r");
                case '\t' ->
                    output.append("\\t");
                case '\b' ->
                    output.append("\\b");
                case '\f' ->
                    output.append("\\f");
                default -> {
                    if (c < 0x20) {
                        String hex = Integer.toHexString(c);
                        output.append("\\u").append("0".repeat(4 - hex.length())).append(hex);
                    } else {
                        output.append(c);
                    }
                }
            }
        }
        return output.toString();
    }

    public static String escapeJsonString(final String value) {
        return escapeControlChars(value.replace("\\", "\\\\").replace("\"", "\\\""));
    }

    public static String escapeSqlString(final String value, final boolean backslashEscapes) {
        return (backslashEscapes ? value.replace("\\", "\\\\") : value).replace("'", "''");
    }

    public static String escapeJsonPathString(final String value) {
        return escapeSqlString(escapeJsonString(value), false);
    }

    public static String escapeForLikeRegex(final String input) {
        StringBuilder output = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (REGEX_CHARS.indexOf(c) >= 0) {
                output.append('\\');
            }
            output.append(c);
        }
        // a double quote would otherwise terminate the JSON path string; the single quote is doubled for SQL
        return escapeControlChars(output.toString().replace("\"", "\\\"").replace("'", "''"));
    }

    public static String escapeIfString(final String value, final boolean isStr) {
        return isStr
                ? '"' + escapeJsonPathString(value) + '"'
                : value;
    }

    private JPASQLUtils() {
    }
}
