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

Browser-based BPMN modeler used by the Apache Syncope Console to edit Fluxnova process definitions. It is built on
[`camunda-bpmn-js`](https://github.com/camunda/camunda-bpmn-js), using the Camunda 7-compatible modelling stack that the
[Fluxnova Modeler](https://github.com/finos/fluxnova-modeler) desktop application is based on (Fluxnova 3.1.1 is a fork
of Camunda 7 and keeps the `http://camunda.org/schema/1.0/bpmn` extension namespace).

## Dependencies and upstream tracking

`package.json` and `package-lock.json` pin the frontend dependencies. The declared dependency ranges follow
[`finos/fluxnova-modeler`](https://github.com/finos/fluxnova-modeler) `client/package.json` (currently aligned with
Fluxnova Modeler `v1.3.3`, tracked by `fluxnovaModelerVersion` in `package.json`).

The `fluxnova-bpmn-moddle.json` and `fluxnova-bpmn-modeler-moddle.json` descriptors are copied verbatim from
`client/src/moddle/` of the matching Fluxnova Modeler tag (MIT license), so that saved definitions carry the Fluxnova
modeler metadata (`modeler:executionPlatform`, `modeler:executionPlatformVersion`). To refresh them for a new upstream
tag:

```bash
# optionally override the version from package.json
FLUXNOVA_MODELER_VERSION=1.3.3 npm run sync-upstream-moddle
```

When upgrading the modeler dependencies, compare `package.json` with the upstream `client/package.json`, update the
ranges and `fluxnovaModelerVersion`, run `npm install`, and rebuild the committed assets.

## Build

The generated bundle, copied CSS/fonts and `index.html` are committed under
`../resources/META-INF/resources/fluxnova-modeler/` so that normal Maven builds do not require Node.js or network
access. To regenerate them:

```bash
npm ci
npm run build
```

`build.mjs` bundles `app.js` with esbuild into `vendor/fluxnova-modeler.bundle.js` and copies
`camunda-bpmn-js/dist/assets` into `vendor/assets`.

Third-party component attribution is listed in `index.html` and the corresponding `LICENSE`/`NOTICE` files.
