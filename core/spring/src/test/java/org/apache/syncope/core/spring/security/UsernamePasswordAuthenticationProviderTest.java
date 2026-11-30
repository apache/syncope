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
package org.apache.syncope.core.spring.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.Map;
import java.util.Set;
import javax.cache.Cache;
import org.apache.syncope.common.keymaster.client.api.DomainOps;
import org.apache.syncope.common.lib.types.OpEvent;
import org.apache.syncope.core.persistence.api.EncryptorManager;
import org.apache.syncope.core.provisioning.api.UserProvisioningManager;
import org.apache.syncope.core.spring.security.throttle.ThrottlerAttempts;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

public class UsernamePasswordAuthenticationProviderTest {

    @Test
    @SuppressWarnings("unchecked")
    void doesNotAuditRawAuthentication() {
        SecurityProperties securityProperties = new SecurityProperties();
        securityProperties.getAuthenticationThrottle().setEnabled(false);

        AuthDataAccessor dataAccessor = mock(AuthDataAccessor.class);
        Cache<String, ThrottlerAttempts> cache = mock(Cache.class);

        UsernamePasswordAuthenticationProvider provider = new UsernamePasswordAuthenticationProvider(
                mock(DomainOps.class),
                dataAccessor,
                mock(UserProvisioningManager.class),
                securityProperties,
                mock(EncryptorManager.class),
                cache);

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken("bellini", "Victim-Pass-4242!");
        AuthDataAccessor.UsernamePasswordAuthResult authResult =
                new AuthDataAccessor.UsernamePasswordAuthResult(null, false, null, null, Set.of());

        assertThrows(BadCredentialsException.class, () -> provider.finalizeAuthentication(
                "Master", "bellini", "bellini", authResult, authentication));

        ArgumentCaptor<Object> firstInput = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<Object> secondInput = ArgumentCaptor.forClass(Object.class);
        verify(dataAccessor).audit(
                eq("Master"),
                eq("bellini"),
                isNull(),
                eq(OpEvent.Outcome.FAILURE),
                eq(false),
                firstInput.capture(),
                secondInput.capture());

        assertFalse(firstInput.getValue() instanceof UsernamePasswordAuthenticationToken);
        assertFalse(secondInput.getValue() instanceof UsernamePasswordAuthenticationToken);
        assertTrue(firstInput.getValue() instanceof Map);
        assertFalse(String.valueOf(firstInput.getValue()).contains("Victim-Pass-4242!"));
        assertTrue(String.valueOf(firstInput.getValue()).contains("bellini"));
    }
}
