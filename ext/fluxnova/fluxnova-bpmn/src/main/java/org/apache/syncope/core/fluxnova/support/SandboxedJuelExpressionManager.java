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
package org.apache.syncope.core.fluxnova.support;

import java.util.Map;
import org.finos.fluxnova.bpm.engine.impl.el.JuelExpressionManager;
import org.finos.fluxnova.bpm.engine.impl.el.ProcessApplicationElResolverDelegate;
import org.finos.fluxnova.bpm.engine.impl.el.ReadOnlyMapELResolver;
import org.finos.fluxnova.bpm.engine.impl.el.VariableContextElResolver;
import org.finos.fluxnova.bpm.engine.impl.el.VariableScopeElResolver;
import org.finos.fluxnova.bpm.engine.test.mock.MockElResolver;
import org.finos.fluxnova.bpm.impl.juel.jakarta.el.ArrayELResolver;
import org.finos.fluxnova.bpm.impl.juel.jakarta.el.CompositeELResolver;
import org.finos.fluxnova.bpm.impl.juel.jakarta.el.ELResolver;
import org.finos.fluxnova.bpm.impl.juel.jakarta.el.ListELResolver;
import org.finos.fluxnova.bpm.impl.juel.jakarta.el.MapELResolver;

/**
 * {@link JuelExpressionManager} which installs {@link SandboxingBeanELResolver} in place of Fluxnova's
 * {@link org.finos.fluxnova.bpm.engine.impl.el.ProcessApplicationBeanElResolverDelegate}, so that arbitrary method
 * invocation via UEL is prevented at runtime.
 */
public class SandboxedJuelExpressionManager extends JuelExpressionManager {

    private final SandboxingBeanELResolver beanResolver;

    public SandboxedJuelExpressionManager(
            final Map<Object, Object> beans,
            final SandboxingBeanELResolver beanResolver) {

        super(beans);
        this.beanResolver = beanResolver;
    }

    @Override
    protected ELResolver createElResolver() {
        CompositeELResolver elResolver = new CompositeELResolver();
        elResolver.add(new VariableScopeElResolver());
        elResolver.add(new VariableContextElResolver());
        elResolver.add(new MockElResolver());
        if (beans != null) {
            elResolver.add(new ReadOnlyMapELResolver(beans));
        }
        elResolver.add(new ProcessApplicationElResolverDelegate());
        elResolver.add(new ArrayELResolver());
        elResolver.add(new ListELResolver());
        elResolver.add(new MapELResolver());
        elResolver.add(beanResolver);
        return elResolver;
    }
}
