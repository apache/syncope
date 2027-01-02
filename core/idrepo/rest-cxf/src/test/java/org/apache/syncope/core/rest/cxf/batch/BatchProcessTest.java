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
package org.apache.syncope.core.rest.cxf.batch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.apache.cxf.transport.http.AbstractHTTPDestination;
import org.apache.cxf.transport.http.DestinationRegistry;
import org.apache.syncope.common.rest.api.batch.BatchRequestItem;
import org.apache.syncope.core.persistence.api.dao.BatchDAO;
import org.apache.syncope.core.persistence.api.entity.Batch;
import org.apache.syncope.core.spring.security.AuthContextUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.util.ReflectionTestUtils;

class BatchProcessTest {

    private static BatchRequestItem batchItem(final String requestURI) {
        BatchRequestItem item = new BatchRequestItem();
        item.setMethod("POST");
        item.setRequestURI(requestURI);
        item.setContent("");
        return item;
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void restoresAuthenticationBetweenItemsAndAfterRun() throws Exception {
        String boundary = "batchBoundary";
        Authentication batchAuth = new UsernamePasswordAuthenticationToken(
                new User("mallory", "FAKE_PASSWORD", List.of()), "FAKE_PASSWORD", List.of());
        Authentication previousAuth = new UsernamePasswordAuthenticationToken(
                new User("previous", "FAKE_PASSWORD", List.of()), "FAKE_PASSWORD", List.of());

        AbstractHTTPDestination dest = mock(AbstractHTTPDestination.class);
        DestinationRegistry registry = mock(DestinationRegistry.class);
        when(registry.getDestinationForPath(anyString(), anyBoolean())).thenReturn(dest);

        List<String> observedUsernames = new ArrayList<>();
        doAnswer(invocation -> {
            HttpServletResponse response = invocation.getArgument(3);
            response.setStatus(HttpServletResponse.SC_OK);
            if (observedUsernames.isEmpty()) {
                AuthContextUtils.updateUsername("victor");
            }
            observedUsernames.add(AuthContextUtils.getUsername());
            return null;
        }).when(dest).invoke(any(), any(), any(), any());

        ServletConfig servletConfig = mock(ServletConfig.class);
        when(servletConfig.getServletContext()).thenReturn(mock(ServletContext.class));

        BatchDAO batchDAO = mock(BatchDAO.class);
        doReturn(Optional.of(mock(Batch.class))).when(batchDAO).findById(boundary);

        BatchProcess process = new BatchProcess();
        process.setBoundary(boundary);
        process.setScheme("http");
        process.setServerName("localhost");
        process.setServerPort(8080);
        process.setContextPath("/syncope");
        process.setServletPath("/rest");
        process.setPathInfo("/batch");
        process.setCharacterEncoding("UTF-8");
        process.setBaseURI("http://localhost:8080/syncope/rest/");
        process.setBatchRequestItems(List.of(
                batchItem("/users/self/x"),
                batchItem("/accessTokens/login")));
        process.setDestinationRegistry(registry);
        process.setServletConfig(servletConfig);
        process.setServletRequest(new MockHttpServletRequest());
        process.setAuthentication(batchAuth);
        ReflectionTestUtils.setField(process, "batchDAO", batchDAO);

        SecurityContextHolder.getContext().setAuthentication(previousAuth);

        process.run();

        assertEquals(List.of("victor", "mallory"), observedUsernames);
        assertSame(previousAuth, SecurityContextHolder.getContext().getAuthentication());
    }
}
