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
import BpmnModeler from 'bpmn-js/lib/Modeler';
import {
  BpmnPropertiesPanelModule,
  BpmnPropertiesProviderModule,
  CamundaPlatformPropertiesProviderModule as FluxnovaPlatformPropertiesProviderModule
} from 'bpmn-js-properties-panel';
import camundaPlatformBehaviors from 'camunda-bpmn-js-behaviors/lib/camunda-platform';
import camundaModdleDescriptor from 'camunda-bpmn-moddle/resources/camunda.json';
import fluxnovaBpmnModdleDescriptor from './fluxnova-bpmn-moddle.json';
import fluxnovaModelerModdleDescriptor from './fluxnova-bpmn-modeler-moddle.json';

const FLUXNOVA_VERSION = '3.1.1';
const FLUXNOVA_NS = 'http://fluxnova.finos.org/schema/1.0/bpmn';
const MODELER_NS = 'http://fluxnova.finos.org/schema/modeler/1.0';

const params = new URLSearchParams(window.location.search);
const processKey = params.get('key');

if (!processKey) {
  document.body.innerHTML = '<p class="error">Missing process key.</p>';
} else {
  const contextRoot = window.location.pathname.substring(
    0, window.location.pathname.indexOf('/fluxnova-modeler'));
  const getUrl = contextRoot + '/bpmnProcessGET?key=' + encodeURIComponent(processKey);
  const putUrl = contextRoot + '/bpmnProcessPUT?key=' + encodeURIComponent(processKey);

  const status = document.getElementById('status');
  const saveButton = document.getElementById('save');
  const reloadButton = document.getElementById('reload');
  const xmlToggleButton = document.getElementById('xmlToggle');
  const xmlPanel = document.getElementById('xmlPanel');
  const xmlEditor = document.getElementById('xmlEditor');
  const applyXmlButton = document.getElementById('applyXml');

  const modeler = new BpmnModeler({
    container: '#canvas',
    propertiesPanel: {
      parent: '#properties'
    },
    additionalModules: [
      BpmnPropertiesPanelModule,
      BpmnPropertiesProviderModule,
      FluxnovaPlatformPropertiesProviderModule,
      camundaPlatformBehaviors
    ],
    moddleExtensions: {
      camunda: camundaModdleDescriptor,
      fluxnova: fluxnovaBpmnModdleDescriptor,
      modeler: fluxnovaModelerModdleDescriptor
    }
  });

  let dirty = false;

  const setStatus = function (message, error) {
    status.textContent = message || '';
    status.className = error ? 'status error' : 'status';
  };

  const setDirty = function (value) {
    dirty = value;
    saveButton.disabled = !dirty;
    document.title = (dirty ? '* ' : '') + (processKey || '') + ' - Fluxnova Modeler';
  };

  modeler.on('commandStack.changed', function () {
    setDirty(true);
  });

  const markFluxnova = function () {
    const root = modeler.get('canvas').getRootElement();
    if (!root || !root.businessObject) {
      return;
    }

    const definitions = root.businessObject;
    definitions.$attrs = definitions.$attrs || {};
    definitions.$attrs['xmlns:fluxnova'] = FLUXNOVA_NS;
    definitions.$attrs['xmlns:modeler'] = MODELER_NS;
    definitions.set('modeler:executionPlatform', 'Fluxnova Platform');
    definitions.set('modeler:executionPlatformVersion', FLUXNOVA_VERSION);
  };

  const currentXml = async function () {
    markFluxnova();
    const result = await modeler.saveXML({ format: true });
    return result.xml;
  };

  const importXml = async function (xml) {
    await modeler.importXML(xml);
    modeler.get('canvas').zoom('fit-viewport');
  };

  const load = async function () {
    setStatus('Loading...');
    const response = await fetch(getUrl, { headers: { Accept: 'application/xml' } });
    if (!response.ok) {
      throw new Error('Could not load process definition (' + response.status + ')');
    }
    await importXml(await response.text());
    setDirty(false);
    setStatus('');
  };

  const save = async function () {
    setStatus('Saving...');
    const xml = await currentXml();
    const response = await fetch(putUrl, {
      method: 'PUT',
      headers: { 'Content-Type': 'text/plain;charset=UTF-8' },
      body: xml
    });
    if (!response.ok) {
      throw new Error('Could not save process definition (' + response.status + ')');
    }
    setDirty(false);
    setStatus('Saved');
  };

  saveButton.addEventListener('click', function () {
    save().catch(function (error) {
      setStatus(error.message, true);
    });
  });

  reloadButton.addEventListener('click', function () {
    load().catch(function (error) {
      setStatus(error.message, true);
    });
  });

  xmlToggleButton.addEventListener('click', function () {
    if (xmlPanel.hidden) {
      currentXml().then(function (xml) {
        xmlEditor.value = xml;
        xmlPanel.hidden = false;
      }).catch(function (error) {
        setStatus(error.message, true);
      });
    } else {
      xmlPanel.hidden = true;
    }
  });

  applyXmlButton.addEventListener('click', function () {
    importXml(xmlEditor.value).then(function () {
      xmlPanel.hidden = true;
      setDirty(true);
      setStatus('');
    }).catch(function (error) {
      setStatus(error.message, true);
    });
  });

  window.addEventListener('beforeunload', function (event) {
    if (dirty) {
      event.preventDefault();
      event.returnValue = '';
    }
  });

  window.addEventListener('pagehide', function () {
    if (window.opener && !window.opener.closed) {
      window.opener.location.reload();
    }
  });

  load().catch(function (error) {
    setStatus(error.message, true);
  });
}
