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
package org.apache.syncope.core.persistence.jpa;

import java.util.HashMap;
import java.util.Map;
import org.apache.syncope.core.persistence.common.AbstractPersistenceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(PersistenceProperties.PREFIX)
public class PersistenceProperties extends AbstractPersistenceProperties<DomainProperties> {

    public static final String PREFIX = "persistence";

    public static final String DB_TYPE = "db-type";

    private String viewsXML = "classpath:META-INF/views.xml";

    private Map<String, String> additionalJPAProperties = new HashMap<>();

    /**
     * Size of the batches used when fetching lazy collections; 0 disables batch fetching.
     */
    private int fetchBatchSize = 30;

    public String getViewsXML() {
        return viewsXML;
    }

    public void setViewsXML(final String viewsXML) {
        this.viewsXML = viewsXML;
    }

    public Map<String, String> getAdditionalJPAProperties() {
        return additionalJPAProperties;
    }

    public void setAdditionalJPAProperties(final Map<String, String> additionalJPAProperties) {
        this.additionalJPAProperties = additionalJPAProperties;
    }

    public int getFetchBatchSize() {
        return fetchBatchSize;
    }

    public void setFetchBatchSize(final int fetchBatchSize) {
        this.fetchBatchSize = fetchBatchSize;
    }
}
