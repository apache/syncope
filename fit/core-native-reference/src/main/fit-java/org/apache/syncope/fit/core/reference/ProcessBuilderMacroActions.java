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

import java.io.Serializable;
import java.util.Map;
import org.apache.syncope.core.provisioning.api.macro.MacroActions;

/**
 * Compiled equivalent of the Groovy sandbox test: Native Image cannot run the sandbox, so the same failure is
 * reported by rejecting the insecure call explicitly.
 */
public class ProcessBuilderMacroActions implements MacroActions {

    @Override
    public StringBuilder afterAll(final Map<String, Serializable> ctx, final StringBuilder output) {
        throw new SecurityException("Insecure call to java.lang.ProcessBuilder.start");
    }
}
