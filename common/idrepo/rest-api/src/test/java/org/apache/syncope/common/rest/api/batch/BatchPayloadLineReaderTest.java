/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.syncope.common.rest.api.batch;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.ws.rs.core.MediaType;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.apache.syncope.common.rest.api.RESTHeaders;
import org.junit.jupiter.api.Test;

class BatchPayloadLineReaderTest {

    private static final MediaType MULTIPART_MIXED =
            MediaType.valueOf(RESTHeaders.multipartMixedWith("batch_" + UUID.randomUUID()));

    private static BatchPayloadLineReader reader(final InputStream in, final BatchPayloadLimits limits) {
        return new BatchPayloadLineReader(in, MULTIPART_MIXED, limits);
    }

    private static List<BatchPayloadLine> assertDoesNotThrowRead(
            final byte[] content,
            final BatchPayloadLimits limits) {

        try {
            return reader(new ByteArrayInputStream(content), limits).read();
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void rejectsPayloadExceedingMaximumSizeBeforeBufferingItAll() {
        String content = "--batch\r\n" + "line\r\n".repeat(1024 * 1024);
        ByteArrayInputStream in = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
        BatchPayloadLineReader reader = reader(in, new BatchPayloadLimits(100, 1024, 1000));

        IOException ex = assertThrows(IOException.class, reader::read);
        assertTrue(ex.getMessage().contains("maximum size"));
        assertTrue(in.available() > 0, "reader should stop consuming the stream once the limit is exceeded");
    }

    @Test
    void rejectsLineExceedingMaximumLength() {
        String content = "a".repeat(10_000);
        ByteArrayInputStream in = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
        BatchPayloadLineReader reader = reader(in, new BatchPayloadLimits(100_000, 1024, 100));

        IOException ex = assertThrows(IOException.class, reader::read);
        assertTrue(ex.getMessage().contains("maximum length"));
    }

    @Test
    void countsCRLFBytesAgainstLineLengthLimit() {
        byte[] content = "ab\r\n".getBytes(StandardCharsets.UTF_8);

        List<BatchPayloadLine> lines = assertDoesNotThrowRead(content, new BatchPayloadLimits(100, 4, 100));
        assertEquals(1, lines.size());
        assertEquals("ab\r\n", lines.getFirst().toString());

        assertThrows(IOException.class, () -> reader(
                new ByteArrayInputStream(content), new BatchPayloadLimits(100, 3, 100)).read());
    }

    @Test
    void rejectsPayloadExceedingMaximumNumberOfLines() {
        String content = "a\n".repeat(100);
        ByteArrayInputStream in = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
        BatchPayloadLineReader reader = reader(in, new BatchPayloadLimits(100_000, 1024, 10));

        IOException ex = assertThrows(IOException.class, reader::read);
        assertTrue(ex.getMessage().contains("maximum number of lines"));
    }

    @Test
    void parsesValidPayloadWithExplicitLimits() throws IOException {
        String boundary = "--batch_" + UUID.randomUUID();
        BatchRequestItem item = new BatchRequestItem();
        item.setMethod("POST");
        item.setRequestURI("/users");
        item.setContent("{}");

        String payload = BatchPayloadGenerator.generate(List.of(item), boundary);
        MediaType mediaType = MediaType.valueOf(RESTHeaders.multipartMixedWith(boundary.substring(2)));
        List<BatchRequestItem> parsed = BatchPayloadParser.parse(
                new ByteArrayInputStream(payload.getBytes(StandardCharsets.UTF_8)),
                mediaType,
                new BatchRequestItem(),
                new BatchPayloadLimits(100_000, 10_000, 1000));

        assertEquals(1, parsed.size());
        assertEquals("POST", parsed.getFirst().getMethod());
        assertEquals("/users", parsed.getFirst().getRequestURI());
        assertFalse(parsed.getFirst().getContent().isEmpty());
    }

    @Test
    void parsesAdversarialHeaderLineInLinearTime() throws IOException {
        String boundary = "--batch_" + UUID.randomUUID();
        BatchRequestItem item = new BatchRequestItem();
        item.setMethod("POST");
        item.setRequestURI("/users");
        item.setHeaders(new HashMap<>());
        item.getHeaders().put("a", List.of(" ".repeat(100_000) + "\u2028"));
        item.setContent("{}");

        String payload = BatchPayloadGenerator.generate(List.of(item), boundary);
        MediaType mediaType = MediaType.valueOf(RESTHeaders.multipartMixedWith(boundary.substring(2)));

        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            List<BatchRequestItem> parsed = assertDoesNotThrow(() -> BatchPayloadParser.parse(
                    new ByteArrayInputStream(payload.getBytes(StandardCharsets.UTF_8)),
                    mediaType,
                    new BatchRequestItem(),
                    new BatchPayloadLimits(1_000_000, 1_000_000, 1000)));
            assertEquals(1, parsed.size());
        });
    }

    @Test
    void rejectsOversizedPayloadViaParser() {
        String boundary = "--batch_" + UUID.randomUUID();
        String payload = BatchPayloadGenerator.generate(List.of(), boundary) + "a".repeat(10_000);
        MediaType mediaType = MediaType.valueOf(RESTHeaders.multipartMixedWith(boundary.substring(2)));

        assertThrows(IOException.class, () -> BatchPayloadParser.parse(
                new ByteArrayInputStream(payload.getBytes(StandardCharsets.UTF_8)),
                mediaType,
                new BatchRequestItem(),
                new BatchPayloadLimits(100, 1024, 100)));
    }
}
