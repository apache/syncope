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
package org.apache.syncope.client.console.panels;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.apache.syncope.client.console.PreferenceManager;
import org.apache.syncope.client.console.SyncopeWebApplication;
import org.apache.syncope.client.ui.commons.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DisplayColumnSelection {

    private static final Logger LOG = LoggerFactory.getLogger(DisplayColumnSelection.class);

    public static final String DETAIL = "detail:";

    public static final String PLAIN = "plain:";

    public static final String DERIVED = "derived:";

    static List<String> available(
            final List<String> details, final List<String> plain, final List<String> derived) {

        return Stream.of(
                details.stream().filter(key -> !Constants.KEY_FIELD_NAME.equalsIgnoreCase(key)).
                        map(DETAIL::concat),
                plain.stream().map(PLAIN::concat),
                derived.stream().map(DERIVED::concat)).flatMap(stream -> stream).toList();
    }

    static List<String> read(
            final String preferenceKey,
            final String type,
            final List<String> defaults,
            final List<String> available) {

        String ordered = PreferenceManager.get(preferenceKey);
        if (StringUtils.isNotBlank(ordered)) {
            List<String> selection = resolve(ordered, defaults, available);
            if (!selection.isEmpty()) {
                return selection;
            }
        }

        String configured = SyncopeWebApplication.get().getDefaultDirectoryColumns(type);
        if (StringUtils.isNotBlank(configured)) {
            List<String> selection = resolveDefaults(split(configured), available, type);
            if (!selection.isEmpty()) {
                return selection;
            }
        }
        return resolve(null, defaults, available);
    }

    static List<String> resolve(
            final String ordered, final List<String> defaults, final List<String> available) {

        if (StringUtils.isBlank(ordered)) {
            return resolveDefaults(defaults, available, null);
        }
        return new ArrayList<>(split(ordered).stream().filter(available::contains).distinct().toList());
    }

    static List<String> resolveDefaults(
            final List<String> names, final List<String> available, final String type) {

        List<String> result = new ArrayList<>();
        for (String name : names) {
            List<String> matches = name.contains(":")
                    ? available.stream().filter(name::equals).toList()
                    : Stream.of(DETAIL, PLAIN, DERIVED).map(prefix -> "%s%s".formatted(prefix, name)).
                            filter(available::contains).toList();
            if (matches.size() == 1) {
                if (!result.contains(matches.getFirst())) {
                    result.add(matches.getFirst());
                }
            } else if (type != null) {
                LOG.warn("Ignoring {} directory column '{}' for {}: matches {}",
                        matches.isEmpty() ? "invalid" : "ambiguous", name, type, matches);
            }
        }
        return result;
    }

    private static List<String> split(final String value) {
        return StringUtils.isBlank(value) ? List.of() : Stream.of(value.split(";")).map(String::trim).toList();
    }

    private DisplayColumnSelection() {
        // utility class
    }
}
