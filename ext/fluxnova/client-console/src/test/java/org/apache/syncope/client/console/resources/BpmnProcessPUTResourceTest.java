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
package org.apache.syncope.client.console.resources;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.syncope.client.console.AbstractFluxnovaConsoleTest;
import org.apache.syncope.common.lib.SyncopeClientException;
import org.apache.syncope.common.lib.types.ClientExceptionType;
import org.apache.wicket.mock.MockRequestParameters;
import org.apache.wicket.request.Response;
import org.apache.wicket.request.http.WebRequest;
import org.apache.wicket.request.resource.IResource;
import org.junit.jupiter.api.Test;

class BpmnProcessPUTResourceTest extends AbstractFluxnovaConsoleTest {

    private static final String DEFINITION = "<definitions id=\"updated\"/>";

    private IResource.Attributes attributes(final String key, final String body) throws IOException {
        MockRequestParameters parameters = new MockRequestParameters();
        if (key != null) {
            parameters.setParameterValue("key", key);
        }

        HttpServletRequest containerRequest = mock(HttpServletRequest.class);
        when(containerRequest.getInputStream()).thenReturn(new ServletInputStream() {

            private final ByteArrayInputStream delegate =
                    new ByteArrayInputStream(body == null ? new byte[0] : body.getBytes(StandardCharsets.UTF_8));

            @Override
            public int read() {
                return delegate.read();
            }

            @Override
            public boolean isFinished() {
                return delegate.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(final jakarta.servlet.ReadListener readListener) {
                // not needed
            }
        });

        WebRequest request = mock(WebRequest.class);
        when(request.getQueryParameters()).thenReturn(parameters);
        when(request.getContainerRequest()).thenReturn(containerRequest);

        return new IResource.Attributes(request, mock(Response.class));
    }

    @Test
    void definitionUpdated() throws IOException {
        new BpmnProcessPUTResource(bpmnProcessRestClient).respond(attributes("process", DEFINITION));

        verify(bpmnProcessRestClient).setDefinition("process", DEFINITION);
    }

    @Test
    void missingDefinition() throws IOException {
        new BpmnProcessPUTResource(bpmnProcessRestClient).respond(attributes("process", " "));

        verifyNoInteractions(bpmnProcessRestClient);
    }

    @Test
    void missingKey() throws IOException {
        new BpmnProcessPUTResource(bpmnProcessRestClient).respond(attributes(null, DEFINITION));

        verifyNoInteractions(bpmnProcessRestClient);
    }

    @Test
    void failureWhileUpdating() throws IOException {
        doThrow(SyncopeClientException.build(ClientExceptionType.NotFound)).
                when(bpmnProcessRestClient).setDefinition(eq("process"), anyString());

        new BpmnProcessPUTResource(bpmnProcessRestClient).respond(attributes("process", DEFINITION));

        verify(bpmnProcessRestClient).setDefinition(eq("process"), anyString());
    }
}
