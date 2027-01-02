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

import javax.script.ScriptContext;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import org.apache.syncope.core.spring.implementation.GroovySandboxScriptEngineImpl;
import org.finos.fluxnova.bpm.engine.ProcessEngineException;
import org.finos.fluxnova.bpm.engine.impl.scripting.engine.DefaultScriptEngineResolver;
import org.finos.fluxnova.bpm.engine.impl.scripting.engine.ScriptingEngines;
import org.jenkinsci.plugins.scriptsecurity.sandbox.Whitelist;

/**
 * {@link DefaultScriptEngineResolver} which only allows the Groovy scripting language, backed by a sandboxed engine
 * (see {@link GroovySandboxScriptEngineImpl}); all other scripting languages are rejected.
 */
public class SandboxedScriptEngineResolver extends DefaultScriptEngineResolver {

    private final GroovySandboxScriptEngineImpl groovyScriptEngine;

    public SandboxedScriptEngineResolver(
            final ScriptEngineManager scriptEngineManager,
            final Whitelist groovyWhitelist) {

        super(scriptEngineManager);

        groovyScriptEngine = new GroovySandboxScriptEngineImpl(groovyWhitelist);
        groovyScriptEngine.getContext().
                setAttribute("#jsr223.groovy.engine.keep.globals", "weak", ScriptContext.ENGINE_SCOPE);
    }

    @Override
    protected ScriptEngine getScriptEngine(final String language) {
        if (ScriptingEngines.GROOVY_SCRIPTING_LANGUAGE.equalsIgnoreCase(language)) {
            return groovyScriptEngine;
        }

        throw new ProcessEngineException("Can't find scripting engine for '" + language + "'");
    }
}
