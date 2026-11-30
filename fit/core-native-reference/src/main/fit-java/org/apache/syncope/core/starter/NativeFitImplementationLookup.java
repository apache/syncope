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
package org.apache.syncope.core.starter;

import java.util.LinkedHashSet;
import java.util.Set;
import org.apache.syncope.common.lib.policy.AccountRuleConf;
import org.apache.syncope.common.lib.policy.InboundCorrelationRuleConf;
import org.apache.syncope.common.lib.policy.PasswordRuleConf;
import org.apache.syncope.common.lib.policy.PushCorrelationRuleConf;
import org.apache.syncope.common.lib.report.ReportConf;
import org.apache.syncope.core.provisioning.api.ImplementationLookup;
import org.apache.syncope.core.provisioning.api.job.report.ReportJobDelegate;
import org.apache.syncope.core.provisioning.api.rules.AccountRule;
import org.apache.syncope.core.provisioning.api.rules.InboundCorrelationRule;
import org.apache.syncope.core.provisioning.api.rules.PasswordRule;
import org.apache.syncope.core.provisioning.api.rules.PushCorrelationRule;
import org.apache.syncope.fit.core.reference.NativeSampleReportJobDelegate;
import org.apache.syncope.fit.core.reference.SampleReportConf;
import org.apache.syncope.fit.core.reference.TestPullRule;
import org.apache.syncope.fit.core.reference.TestPullRuleConf;
import org.apache.syncope.fit.core.reference.TestPushRule;
import org.apache.syncope.fit.core.reference.TestPushRuleConf;

/**
 * Extends the shared FIT lookup with the compiled classes that replace the Groovy implementations in a native image.
 */
public class NativeFitImplementationLookup implements ImplementationLookup {

    private final ImplementationLookup delegate;

    public NativeFitImplementationLookup(final ImplementationLookup delegate) {
        this.delegate = delegate;
    }

    @Override
    public int getOrder() {
        return delegate.getOrder();
    }

    // The delegate is itself a SyncopeCoreLoader bean and is initialized by Core separately. These methods are
    // intentionally no-op to avoid running the same initialization twice through this decorator.

    @Override
    public void load() {
        // nothing to do
    }

    @Override
    public void load(final String domain) {
        // nothing to do
    }

    @Override
    public void unload(final String domain) {
        // nothing to do
    }

    @Override
    public void unload() {
        // nothing to do
    }

    @Override
    public Set<String> getClassNames(final String type) {
        Set<String> classNames = delegate.getClassNames(type);
        return classNames == null ? null : new LinkedHashSet<>(classNames);
    }

    @Override
    public Class<? extends ReportJobDelegate> getReportClass(final Class<? extends ReportConf> reportConfClass) {
        if (SampleReportConf.class.equals(reportConfClass)) {
            return NativeSampleReportJobDelegate.class;
        }
        return delegate.getReportClass(reportConfClass);
    }

    @Override
    public Class<? extends AccountRule> getAccountRuleClass(
            final Class<? extends AccountRuleConf> accountRuleConfClass) {

        return delegate.getAccountRuleClass(accountRuleConfClass);
    }

    @Override
    public Class<? extends PasswordRule> getPasswordRuleClass(
            final Class<? extends PasswordRuleConf> passwordRuleConfClass) {

        return delegate.getPasswordRuleClass(passwordRuleConfClass);
    }

    @Override
    public Class<? extends InboundCorrelationRule> getInboundCorrelationRuleClass(
            final Class<? extends InboundCorrelationRuleConf> inboundCorrelationRuleConfClass) {

        if (TestPullRuleConf.class.equals(inboundCorrelationRuleConfClass)) {
            return TestPullRule.class;
        }
        return delegate.getInboundCorrelationRuleClass(inboundCorrelationRuleConfClass);
    }

    @Override
    public Class<? extends PushCorrelationRule> getPushCorrelationRuleClass(
            final Class<? extends PushCorrelationRuleConf> pushCorrelationRuleConfClass) {

        if (TestPushRuleConf.class.equals(pushCorrelationRuleConfClass)) {
            return TestPushRule.class;
        }
        return delegate.getPushCorrelationRuleClass(pushCorrelationRuleConfClass);
    }
}
