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
package org.apache.syncope.core.fluxnova.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.lib.types.EntityViolationType;
import org.apache.syncope.core.persistence.api.attrvalue.InvalidEntityException;
import org.apache.syncope.core.persistence.api.attrvalue.ParsingValidationException;
import org.apache.syncope.core.persistence.api.dao.NotFoundException;
import org.apache.syncope.core.workflow.api.WorkflowException;
import org.finos.fluxnova.bpm.engine.ProcessEngineException;
import org.junit.jupiter.api.Test;

class FluxnovaRuntimeUtilsTest {

    @Test
    void encryptAndDecrypt() {
        String clear = "password to be encrypted";

        String encrypted = FluxnovaRuntimeUtils.encrypt(clear);

        assertEquals(clear, FluxnovaRuntimeUtils.decrypt(encrypted));
    }

    @Test
    void businessKeys() {
        assertEquals("process:user", FluxnovaRuntimeUtils.getProcBusinessKey("process", "user"));
        assertEquals(
                FluxnovaRuntimeUtils.WF_PROCESS_ID + ":user",
                FluxnovaRuntimeUtils.getWFProcBusinessKey("user"));

        Pair<String, String> split = FluxnovaRuntimeUtils.splitProcBusinessKey("process:user");
        assertEquals("process", split.getLeft());
        assertEquals("user", split.getRight());

        assertThrows(WorkflowException.class, () -> FluxnovaRuntimeUtils.splitProcBusinessKey("process"));
        assertThrows(WorkflowException.class, () -> FluxnovaRuntimeUtils.splitProcBusinessKey("process:user:extra"));
    }

    @Test
    void customVariablesAreAccepted() {
        assertDoesNotThrow(() -> FluxnovaRuntimeUtils.checkInternalVariables(Map.of("providedVariable", "test")));
    }

    @Test
    void nullVariablesAreAccepted() {
        assertDoesNotThrow(() -> FluxnovaRuntimeUtils.checkInternalVariables(null));
    }

    @Test
    void internalVariablesAreRejected() {
        FluxnovaRuntimeUtils.INTERNAL_VARIABLES.forEach(name -> {
            SyncopeClientException e = assertThrows(SyncopeClientException.class,
                    () -> FluxnovaRuntimeUtils.checkInternalVariables(Map.of(name, "someValue")));
            assertEquals(ClientExceptionType.InvalidValues, e.getType());
        });
    }

    @Test
    void throwExceptionWithoutCause() {
        ProcessEngineException engineException = new ProcessEngineException("failure");

        WorkflowException actual = assertThrows(
                WorkflowException.class,
                () -> FluxnovaRuntimeUtils.throwException(engineException, "default message"));

        assertEquals("default message", actual.getMessage());
        assertSame(engineException, actual.getCause());
    }

    @Test
    void throwExceptionWithSyncopeClientException() {
        SyncopeClientException cause = SyncopeClientException.build(ClientExceptionType.InvalidRequest);

        assertSame(
                cause,
                assertThrows(
                        SyncopeClientException.class,
                        () -> FluxnovaRuntimeUtils.throwException(
                                new ProcessEngineException("failure", cause), "default")));
    }

    @Test
    void throwExceptionWithValidationExceptions() {
        ParsingValidationException parsing = new ParsingValidationException("parsing", null);
        assertSame(
                parsing,
                assertThrows(
                        ParsingValidationException.class,
                        () -> FluxnovaRuntimeUtils.throwException(
                                new ProcessEngineException("failure", parsing), "default")));

        InvalidEntityException invalid = new InvalidEntityException(
                FluxnovaRuntimeUtilsTest.class, EntityViolationType.Standard, "invalid");
        assertSame(
                invalid,
                assertThrows(
                        InvalidEntityException.class,
                        () -> FluxnovaRuntimeUtils.throwException(
                                new ProcessEngineException("failure", invalid), "default")));
    }

    @Test
    void throwExceptionWithPersistenceCause() {
        RuntimeException persistence = new NotFoundException("not found");

        assertSame(
                persistence,
                assertThrows(
                        RuntimeException.class,
                        () -> FluxnovaRuntimeUtils.throwException(
                                new ProcessEngineException("failure", persistence), "default")));
    }

    @Test
    void throwExceptionWithGenericCause() {
        IllegalStateException cause = new IllegalStateException("generic");

        ProcessEngineException engineException = new ProcessEngineException("failure", cause);

        WorkflowException actual = assertThrows(
                WorkflowException.class,
                () -> FluxnovaRuntimeUtils.throwException(engineException, "default"));

        assertInstanceOf(ProcessEngineException.class, actual.getCause());
        assertSame(engineException, actual.getCause());
    }
}
