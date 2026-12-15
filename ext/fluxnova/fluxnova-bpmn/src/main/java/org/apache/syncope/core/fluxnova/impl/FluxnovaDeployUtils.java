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

import java.io.ByteArrayInputStream;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import org.apache.syncope.core.workflow.api.WorkflowException;
import org.finos.fluxnova.bpm.engine.ProcessEngine;
import org.finos.fluxnova.bpm.engine.ProcessEngineException;
import org.finos.fluxnova.bpm.engine.repository.Deployment;

/**
 * Deployment utilities.
 * <p>
 * Besides deploying the BPMN XML definition as provided, this class enforces Syncope's security requirements on it:
 * class-based implementations and shell service tasks are rejected, as Fluxnova would honor them by instantiating
 * arbitrary classes and executing OS commands, without going through the UEL sandbox.
 * <p>
 * The shell {@code type} attribute is matched by local name in any namespace, so the legacy {@code activiti:type}
 * form as well as engine-specific prefixed forms are rejected.
 */
public final class FluxnovaDeployUtils {

    private static final XMLInputFactory XML_INPUT_FACTORY = XMLInputFactory.newInstance();

    private static final String CLASS_ATTRIBUTE = "class";

    private static final String SERVICE_TASK_ELEMENT = "serviceTask";

    private static final String TYPE_ATTRIBUTE = "type";

    private static final String SHELL_TYPE = "shell";

    static {
        XML_INPUT_FACTORY.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
        XML_INPUT_FACTORY.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
    }

    protected static void validate(final byte[] definition) {
        XMLStreamReader xtr = null;
        try {
            xtr = XML_INPUT_FACTORY.createXMLStreamReader(new ByteArrayInputStream(definition));
            while (xtr.hasNext()) {
                if (xtr.next() == XMLStreamReader.START_ELEMENT) {
                    String elementName = xtr.getLocalName();

                    for (int i = 0; i < xtr.getAttributeCount(); i++) {
                        if (CLASS_ATTRIBUTE.equals(xtr.getAttributeLocalName(i))) {
                            throw new WorkflowException(new IllegalArgumentException(
                                    "Class-based implementation not allowed for " + elementName + ": "
                                    + xtr.getAttributeValue(i)));
                        }

                        if (SERVICE_TASK_ELEMENT.equals(elementName)
                                && TYPE_ATTRIBUTE.equals(xtr.getAttributeLocalName(i))
                                && SHELL_TYPE.equalsIgnoreCase(xtr.getAttributeValue(i))) {
                            throw new WorkflowException(new IllegalArgumentException(
                                    "Shell Service Tasks are not allowed"));
                        }
                    }
                }
            }
        } catch (XMLStreamException e) {
            throw new WorkflowException("While parsing BPMN definition", e);
        } finally {
            if (xtr != null) {
                try {
                    xtr.close();
                } catch (XMLStreamException e) {
                    // ignore
                }
            }
        }
    }

    public static Deployment deployDefinition(
            final ProcessEngine engine, final String resourceName, final byte[] definition) {

        validate(definition);

        try {
            return engine.getRepositoryService().createDeployment().
                    addInputStream(resourceName, new ByteArrayInputStream(definition)).deploy();
        } catch (ProcessEngineException e) {
            throw new WorkflowException("While importing " + resourceName, e);
        }
    }

    private FluxnovaDeployUtils() {
        // private constructor for static utility class
    }
}
