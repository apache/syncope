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
package org.apache.syncope.core.fluxnova;

import org.finos.fluxnova.bpm.engine.impl.history.HistoryLevel;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("workflow.fluxnova")
public class WorkflowFluxnovaProperties {

    public static final String HISTORY_LEVEL_NONE = HistoryLevel.HISTORY_LEVEL_NONE.getName();

    public static final String HISTORY_LEVEL_ACTIVITY = HistoryLevel.HISTORY_LEVEL_ACTIVITY.getName();

    public static final String HISTORY_LEVEL_AUDIT = HistoryLevel.HISTORY_LEVEL_AUDIT.getName();

    public static final String HISTORY_LEVEL_FULL = HistoryLevel.HISTORY_LEVEL_FULL.getName();

    private String historyLevel = HISTORY_LEVEL_ACTIVITY;

    private String userWorkflowDef = "classpath:/userWorkflow.bpmn20.xml";

    public String getHistoryLevel() {
        return historyLevel;
    }

    public void setHistoryLevel(final String historyLevel) {
        this.historyLevel = historyLevel;
    }

    /**
     * Resolves the configured history level name to the corresponding Fluxnova {@link HistoryLevel}.
     *
     * @return the resolved {@link HistoryLevel}, {@link #HISTORY_LEVEL_ACTIVITY} if the configured
     *     name is not recognized
     */
    public HistoryLevel historyLevel() {
        if (HISTORY_LEVEL_NONE.equals(historyLevel)) {
            return HistoryLevel.HISTORY_LEVEL_NONE;
        }
        if (HISTORY_LEVEL_AUDIT.equals(historyLevel)) {
            return HistoryLevel.HISTORY_LEVEL_AUDIT;
        }
        if (HISTORY_LEVEL_FULL.equals(historyLevel)) {
            return HistoryLevel.HISTORY_LEVEL_FULL;
        }
        return HistoryLevel.HISTORY_LEVEL_ACTIVITY;
    }

    public String getUserWorkflowDef() {
        return userWorkflowDef;
    }

    public void setUserWorkflowDef(final String userWorkflowDef) {
        this.userWorkflowDef = userWorkflowDef;
    }
}
