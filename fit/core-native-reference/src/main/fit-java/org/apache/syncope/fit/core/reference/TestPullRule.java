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
package org.apache.syncope.fit.core.reference;

import org.apache.syncope.common.lib.to.Provision;
import org.apache.syncope.core.persistence.api.dao.search.AttrCond;
import org.apache.syncope.core.persistence.api.dao.search.SearchCond;
import org.apache.syncope.core.provisioning.api.rules.InboundCorrelationRule;
import org.apache.syncope.core.provisioning.api.rules.InboundCorrelationRuleConfClass;
import org.identityconnectors.framework.common.objects.LiveSyncDelta;

/**
 * Test pull rule relying on {@code email} attribute value.
 */
@InboundCorrelationRuleConfClass(TestPullRuleConf.class)
public class TestPullRule implements InboundCorrelationRule {

    @Override
    public SearchCond getSearchCond(final LiveSyncDelta syncDelta, final Provision provision) {
        AttrCond cond = new AttrCond();
        cond.setSchema("email");
        cond.setType(AttrCond.Type.EQ);
        cond.setExpression(syncDelta.getObject().getName().getNameValue());

        return SearchCond.of(cond);
    }
}
