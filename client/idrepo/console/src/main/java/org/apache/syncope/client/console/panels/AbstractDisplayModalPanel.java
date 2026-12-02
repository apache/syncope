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

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.apache.syncope.client.console.PreferenceManager;
import org.apache.syncope.client.console.SyncopeConsoleSession;
import org.apache.syncope.client.console.pages.BasePage;
import org.apache.syncope.client.console.wicket.markup.html.bootstrap.dialog.BaseModal;
import org.apache.syncope.client.ui.commons.Constants;
import org.apache.syncope.client.ui.commons.markup.html.form.AjaxPalettePanel;
import org.apache.syncope.client.ui.commons.markup.html.form.SelectChoiceRenderer;
import org.apache.syncope.common.lib.to.SchemaTO;
import org.apache.wicket.PageReference;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.model.ResourceModel;

public abstract class AbstractDisplayModalPanel<T extends Serializable> extends AbstractModalPanel<T> {

    private static final long serialVersionUID = 4692227252045461088L;

    private static final int MAX_SELECTIONS = 9;

    private final String preferenceKey;

    protected final List<String> selectedColumns;

    protected AbstractDisplayModalPanel(
            final BaseModal<T> modal,
            final PageReference pageRef,
            final List<String> availableDetails,
            final List<? extends SchemaTO> availablePlainSchemas,
            final List<? extends SchemaTO> availableDerSchemas,
            final String preferenceKey,
            final List<String> selection) {

        super(modal, pageRef);

        this.preferenceKey = preferenceKey;
        selectedColumns = new ArrayList<>(selection);

        WebMarkupContainer container = new WebMarkupContainer("container");
        container.setOutputMarkupId(true);
        add(container);

        List<String> available = DisplayColumnSelection.available(
                availableDetails,
                availablePlainSchemas.stream().map(SchemaTO::getKey).sorted().toList(),
                availableDerSchemas.stream().map(SchemaTO::getKey).sorted().toList());

        Map<String, String> labels = new HashMap<>();
        availableDetails.forEach(key -> labels.put(DisplayColumnSelection.DETAIL.concat(key),
                new ResourceModel(key, key).getObject()));
        Stream.of(availablePlainSchemas, availableDerSchemas).forEach(schemas -> schemas.forEach(schema -> {
            String prefix = schemas == availablePlainSchemas
                    ? DisplayColumnSelection.PLAIN : DisplayColumnSelection.DERIVED;
            labels.put(prefix.concat(schema.getKey()), new ResourceModel(
                    schema.getKey(), schema.getLabel(SyncopeConsoleSession.get().getLocale())).getObject());
        }));

        SelectChoiceRenderer<String> renderer = new SelectChoiceRenderer<>() {

            private static final long serialVersionUID = 7069523465120720118L;

            @Override
            public Object getDisplayValue(final String column) {
                String label = labels.get(column);
                return labels.values().stream().filter(label::equals).count() > 1
                        ? "%s (%s)".formatted(label, column) : label;
            }
        };

        AjaxPalettePanel<String> columns = new AjaxPalettePanel.Builder<String>().
                setAllowOrder(true).
                setAllowMoveAll(true).
                withFilter().
                setRenderer(renderer).
                build("columns", new PropertyModel<>(this, "selectedColumns"), new AjaxPalettePanel.Builder.Query<>() {

                    private static final long serialVersionUID = 7069523465120720119L;

                    @Override
                    public List<String> execute(final String filter) {
                        Pattern pattern = Pattern.compile(
                                Pattern.quote(filter == null ? "" : filter).replace("*", "\\E.*\\Q"),
                                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
                        return available.stream().
                                filter(column -> pattern.matcher(labels.get(column)).find()
                                || pattern.matcher(column.substring(column.indexOf(':') + 1)).find()).
                                toList();
                    }
                });
        columns.hideLabel();
        columns.setOutputMarkupId(true);
        container.add(columns);
    }

    @Override
    public void onSubmit(final AjaxRequestTarget target) {
        if (selectedColumns.size() > MAX_SELECTIONS) {
            SyncopeConsoleSession.get().error(getString("tooManySelections"));
            onError(target);
        } else {
            PreferenceManager.set(preferenceKey, selectedColumns);

            SyncopeConsoleSession.get().success(getString(Constants.OPERATION_SUCCEEDED));
            modal.close(target);
            ((BasePage) pageRef.getPage()).getNotificationPanel().refresh(target);
        }
    }
}
