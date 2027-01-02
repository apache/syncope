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

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.List;
import javax.script.ScriptEngine;
import org.apache.syncope.core.spring.implementation.GroovySandboxScriptEngineImpl;
import org.finos.fluxnova.bpm.engine.ProcessEngineException;
import org.finos.fluxnova.bpm.engine.impl.scripting.engine.FluxnovaScriptEngineManager;
import org.jenkinsci.plugins.scriptsecurity.sandbox.Whitelist;
import org.junit.jupiter.api.Test;

class SandboxedScriptEngineResolverTest {

    private final SandboxedScriptEngineResolver resolver = new SandboxedScriptEngineResolver(
            new FluxnovaScriptEngineManager(), mock(Whitelist.class));

    @Test
    void groovyEngineIsSandboxed() {
        ScriptEngine engine = resolver.getScriptEngine("groovy", false);

        assertInstanceOf(GroovySandboxScriptEngineImpl.class, engine);
        assertSame(engine, resolver.getScriptEngine("GROOVY", false));
    }

    @Test
    void otherLanguagesAreRejected() {
        for (String language : List.of("juel", "javascript", "ecmascript")) {
            ProcessEngineException ex = assertThrows(
                    ProcessEngineException.class,
                    () -> resolver.getScriptEngine(language, false),
                    language);
            assertTrue(ex.getMessage().contains("Can't find scripting engine for '" + language + "'"));
        }
    }
}
