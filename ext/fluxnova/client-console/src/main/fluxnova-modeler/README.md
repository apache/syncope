<!--
Licensed to the Apache Software Foundation (ASF) under one
or more contributor license agreements.  See the NOTICE file
distributed with this work for additional information
regarding copyright ownership.  The ASF licenses this file
to you under the Apache License, Version 2.0 (the
"License"); you may not use this file except in compliance
with the License.  You may obtain a copy of the License at

  http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing,
software distributed under the License is distributed on an
"AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
KIND, either express or implied.  See the License for the
specific language governing permissions and limitations
under the License.
-->

# Fluxnova Modeler

Browser-based BPMN modeler used by the Apache Syncope Console to edit Fluxnova process definitions, built on
[bpmn-js](https://github.com/bpmn-io/bpmn-js) with the same Camunda 7-compatible moddle/properties-panel stack used by
the [Fluxnova Modeler](https://github.com/finos/fluxnova-modeler) desktop application (Fluxnova 3.1.1 is a fork of
Camunda 7 and keeps the `http://camunda.org/schema/1.0/bpmn` extension namespace).

The `fluxnova-bpmn-moddle.json` and `fluxnova-bpmn-modeler-moddle.json` descriptors are adapted from the Fluxnova
Modeler project (MIT license) so that saved definitions carry the Fluxnova modeler metadata
(`modeler:executionPlatform`, `modeler:executionPlatformVersion`).

The bundled assets live in `../resources/META-INF/resources/fluxnova-modeler/vendor` and are generated offline
from `app.js` with the pinned dependency versions below:

```bash
npm install --no-audit --no-fund \
  bpmn-js@18.33.1 \
  bpmn-js-properties-panel@5.65.4 \
  camunda-bpmn-moddle@8.0.2 \
  @bpmn-io/properties-panel \
  camunda-bpmn-js-behaviors \
  esbuild@0.28.2

./node_modules/.bin/esbuild app.js \
  --bundle --minify --format=iife --target=es2017 --legal-comments=inline \
  --outfile=fluxnova-modeler.bundle.js
```

The static CSS and BPMN icon font assets are copied from `bpmn-js/dist/assets` and
`@bpmn-io/properties-panel/dist/assets` (the `assets/properties-panel.css` entry is only a compatibility
`@import` shim).
