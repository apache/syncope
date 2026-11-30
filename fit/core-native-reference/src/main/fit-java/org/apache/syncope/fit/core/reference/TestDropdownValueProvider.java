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

import java.util.List;
import org.apache.syncope.common.lib.to.AttributableTO;
import org.apache.syncope.core.persistence.api.attrvalue.DropdownValueProvider;

/**
 * Compiled equivalent of the Groovy implementation used by the Core ITs. Unlike Groovy, this can be used by a
 * Native Image, where classes cannot be defined at run time.
 */
public class TestDropdownValueProvider implements DropdownValueProvider {

    @Override
    public List<String> getChoices(final AttributableTO attributableTO) {
        return List.of("A", "B");
    }
}
