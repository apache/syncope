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

import java.util.Objects;

public class BatchPayloadLimits {

    public static final long DEFAULT_MAX_PAYLOAD_SIZE = 10L * 1024 * 1024;

    public static final int DEFAULT_MAX_LINE_LENGTH = 1024 * 1024;

    public static final int DEFAULT_MAX_LINES = 100_000;

    public static final BatchPayloadLimits DEFAULT = new BatchPayloadLimits(
            DEFAULT_MAX_PAYLOAD_SIZE, DEFAULT_MAX_LINE_LENGTH, DEFAULT_MAX_LINES);

    private final long maxPayloadSize;

    private final int maxLineLength;

    private final int maxLines;

    public BatchPayloadLimits(final long maxPayloadSize, final int maxLineLength, final int maxLines) {
        if (maxPayloadSize <= 0) {
            throw new IllegalArgumentException("maxPayloadSize must be greater than 0");
        }
        if (maxLineLength <= 0) {
            throw new IllegalArgumentException("maxLineLength must be greater than 0");
        }
        if (maxLines <= 0) {
            throw new IllegalArgumentException("maxLines must be greater than 0");
        }

        this.maxPayloadSize = maxPayloadSize;
        this.maxLineLength = maxLineLength;
        this.maxLines = maxLines;
    }

    public long getMaxPayloadSize() {
        return maxPayloadSize;
    }

    public int getMaxLineLength() {
        return maxLineLength;
    }

    public int getMaxLines() {
        return maxLines;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof BatchPayloadLimits other)) {
            return false;
        }
        return maxPayloadSize == other.maxPayloadSize
                && maxLineLength == other.maxLineLength
                && maxLines == other.maxLines;
    }

    @Override
    public int hashCode() {
        return Objects.hash(maxPayloadSize, maxLineLength, maxLines);
    }
}
