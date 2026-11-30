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
package org.apache.syncope.core.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import org.apache.syncope.common.lib.types.Mfa;
import org.apache.syncope.common.lib.types.MfaCheck;
import org.apache.syncope.common.rest.api.beans.ComplianceQuery;
import org.apache.syncope.core.provisioning.api.AuditManager;
import org.junit.jupiter.api.Test;

public class LogicInvocationHandlerTest {

    @Test
    void masksAnnotatedParameters() throws Exception {
        Method method = UserSelfLogic.class.getMethod("confirmPasswordReset", String.class, String.class);
        Object[] input = { "kHVMiOUC", "Reset-N3w-Secret-42!" };

        Object[] masked = LogicInvocationHandler.maskSensitive(UserSelfLogic.class, method, input);

        assertArrayEquals(new Object[] { AuditManager.MASKED_VALUE, AuditManager.MASKED_VALUE }, masked);
        assertArrayEquals(new Object[] { "kHVMiOUC", "Reset-N3w-Secret-42!" }, input);
    }

    @Test
    void masksOnlySecurityAnswer() throws Exception {
        Method method = UserSelfLogic.class.getMethod(
                "requestPasswordReset", String.class, String.class, String.class);

        Object[] masked = LogicInvocationHandler.maskSensitive(
                UserSelfLogic.class, method, new Object[] { "pocaud", "Rossi-poc-answer", "0:0:0:0:0:0:0:1" });

        assertArrayEquals(new Object[] { "pocaud", AuditManager.MASKED_VALUE, "0:0:0:0:0:0:0:1" }, masked);
    }

    @Test
    void leavesUnannotatedParametersUntouched() throws Exception {
        Method method = UserSelfLogic.class.getMethod("compliance", ComplianceQuery.class);
        ComplianceQuery query = new ComplianceQuery();

        Object[] masked = LogicInvocationHandler.maskSensitive(
                UserSelfLogic.class, method, new Object[] { query });

        assertSame(query, masked[0]);
    }

    @Test
    void masksMfaArguments() throws Exception {
        Method enroll = MfaLogic.class.getMethod("enroll", Mfa.class);
        Mfa mfa = new Mfa("Mfa-Secret-51!", "data:image/png;base64,AAA", List.of("Recovery-Code-61"));

        Object[] maskedEnroll = LogicInvocationHandler.maskSensitive(
                MfaLogic.class, enroll, new Object[] { mfa });

        assertArrayEquals(new Object[] { AuditManager.MASKED_VALUE }, maskedEnroll);

        Method check = MfaLogic.class.getMethod("check", MfaCheck.class);
        MfaCheck mfaCheck = new MfaCheck("Mfa-Secret-71!", "123456");

        Object[] maskedCheck = LogicInvocationHandler.maskSensitive(
                MfaLogic.class, check, new Object[] { mfaCheck });

        assertArrayEquals(new Object[] { AuditManager.MASKED_VALUE }, maskedCheck);
    }

    @Test
    void resolvesTargetMethodFromInterface() throws Exception {
        Method method = AnyCRUDLogicOp.class.getMethod(
                "assign", String.class, Collection.class, boolean.class, String.class, boolean.class);

        Object[] masked = LogicInvocationHandler.maskSensitive(UserLogic.class, method,
                new Object[] { "key", List.of(), true, "Assign-Secret-77!", false });

        assertArrayEquals(new Object[] { "key", List.of(), true, AuditManager.MASKED_VALUE, false }, masked);
    }
}
