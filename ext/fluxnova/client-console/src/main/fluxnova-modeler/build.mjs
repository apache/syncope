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
import { createRequire } from 'node:module';
import { cp, mkdir, rm } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { build } from 'esbuild';

const projectDir = dirname(fileURLToPath(import.meta.url));
const require = createRequire(import.meta.url);
const outDir = resolve(projectDir, '../resources/META-INF/resources/fluxnova-modeler');
const vendorDir = resolve(outDir, 'vendor');
const assetsDir = resolve(vendorDir, 'assets');

const packageDir = (name) => dirname(require.resolve(`${name}/package.json`));

await rm(assetsDir, { recursive: true, force: true });
await mkdir(assetsDir, { recursive: true });

await cp(resolve(packageDir('camunda-bpmn-js'), 'dist/assets'), assetsDir, { recursive: true });

await build({
  entryPoints: [resolve(projectDir, 'app.js')],
  bundle: true,
  minify: true,
  format: 'iife',
  target: 'es2017',
  legalComments: 'inline',
  outfile: resolve(vendorDir, 'fluxnova-modeler.bundle.js')
});
