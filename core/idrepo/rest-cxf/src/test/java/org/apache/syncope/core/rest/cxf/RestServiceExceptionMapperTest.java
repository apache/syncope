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
package org.apache.syncope.core.rest.cxf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;

import jakarta.persistence.PersistenceException;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import org.apache.syncope.common.lib.to.ErrorTO;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.syncope.common.rest.api.RESTHeaders;
import org.apache.syncope.core.spring.security.throttle.PasswordResetThrottleException;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;

class RestServiceExceptionMapperTest {

    @Test
    void passwordResetThrottleReturnsTooManyRequests() {
        Response response = new RestServiceExceptionMapper(mock(Environment.class)).
                toResponse(new PasswordResetThrottleException(42));

        assertEquals(Response.Status.TOO_MANY_REQUESTS.getStatusCode(), response.getStatus());
        assertEquals("42", response.getHeaderString(HttpHeaders.RETRY_AFTER));
        assertEquals(ClientExceptionType.TooManyRequests.name(), response.getHeaderString(RESTHeaders.ERROR_CODE));
    }

    @Test
    void persistenceErrorsDoNotLeakMessages() {
        Response response = new RestServiceExceptionMapper(mock(Environment.class)).
                toResponse(new PersistenceException("syntax error near SELECT secret"));

        ErrorTO error = (ErrorTO) response.getEntity();
        assertFalse(error.getElements().stream().anyMatch(element -> element.contains("secret")));
        assertFalse(response.getHeaderString(RESTHeaders.ERROR_INFO).contains("secret"));
    }

    @Test
    void dataAccessErrorsDoNotLeakMessages() {
        Response response = new RestServiceExceptionMapper(mock(Environment.class)).
                toResponse(new DataIntegrityViolationException("syntax error near SELECT secret"));

        ErrorTO error = (ErrorTO) response.getEntity();
        assertFalse(error.getElements().stream().anyMatch(element -> element.contains("secret")));
        assertFalse(response.getHeaderString(RESTHeaders.ERROR_INFO).contains("secret"));
    }
}
