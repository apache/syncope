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
import { readFile, writeFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const projectDir = dirname(fileURLToPath(import.meta.url));
const packageJson = JSON.parse(await readFile(resolve(projectDir, 'package.json'), 'utf8'));
const version = process.env.FLUXNOVA_MODELER_VERSION || packageJson.fluxnovaModelerVersion;

const files = [
  'fluxnova-bpmn-moddle.json',
  'fluxnova-bpmn-modeler-moddle.json'
];

for (const file of files) {
  const url = `https://raw.githubusercontent.com/finos/fluxnova-modeler/v${version}/client/src/moddle/${file}`;
  const response = await fetch(url);
  if (!response.ok) {
    throw new Error(`Could not fetch ${url}: ${response.status} ${response.statusText}`);
  }

  const content = await response.text();
  JSON.parse(content);
  await writeFile(resolve(projectDir, file), content, 'utf8');
  console.log(`Updated ${file} from finos/fluxnova-modeler v${version}`);
}
