#!/usr/bin/env bash
# Licensed to the Apache Software Foundation (ASF) under one
# or more contributor license agreements.  See the NOTICE file
# distributed with this work for additional information
# regarding copyright ownership.  The ASF licenses this file
# to you under the Apache License, Version 2.0 (the
# "License"); you may not use this file except in compliance
# with the License.  You may obtain a copy of the License at
#
#   http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing,
# software distributed under the License is distributed on an
# "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
# KIND, either express or implied.  See the License for the
# specific language governing permissions and limitations
# under the License.

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "${SCRIPT_DIR}/../../../../.." && pwd)"
POM="${ROOT_DIR}/fit/core-reference/pom.xml"
IT_SOURCE_DIR="${ROOT_DIR}/fit/core-reference/src/test/java/org/apache/syncope/fit/core"
AGENT_DIR="${AGENT_DIR:-${ROOT_DIR}/docker/core-native/target/native-image-agent}"
MVN_LOG="${ROOT_DIR}/docker/core-native/target/native-image-agent-training.log"
FAILSAFE_SUMMARY="${ROOT_DIR}/fit/core-reference/target/failsafe-reports/failsafe-summary.xml"

usage() {
  cat <<EOF
Usage: $(basename -- "$0") [--merge] [--class-define-support] [Maven arguments...]

Collect GraalVM Native Image metadata from the Core integration tests.

  --merge                   merge into the existing metadata in ${AGENT_DIR}
                            (default: discard it and start a fresh collection)
  --class-define-support    also capture classes defined at run time; much slower,
                            use only when predefined classes are needed

Environment:
  GRAALVM_HOME  GraalVM JDK with native-image-agent available (required)
  MVN           Maven executable (default: mvn)
  AGENT_DIR     metadata output directory
EOF
}

if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]; then
  usage
  exit 0
fi

if [[ -z "${GRAALVM_HOME:-}" ]]; then
  echo "GRAALVM_HOME must point to a GraalVM JDK with native-image-agent available" >&2
  exit 1
fi

MVN="${MVN:-mvn}"
MERGE=false
CLASS_DEFINE_SUPPORT=false
while [[ "${1:-}" == "--merge" || "${1:-}" == "--class-define-support" ]]; do
  case "${1}" in
    --merge)
      MERGE=true
      ;;
    --class-define-support)
      CLASS_DEFINE_SUPPORT=true
      ;;
  esac
  shift
done

IT_TESTS="$(
  find "${IT_SOURCE_DIR}" \
    -maxdepth 1 -name '*ITCase.java' ! -name 'Abstract*' \
    -printf '%f\n' | sed 's/\.java$//' | sort | paste -sd, -
)"

if [[ -z "${IT_TESTS}" ]]; then
  echo "No integration tests found under org.apache.syncope.fit.core" >&2
  exit 1
fi

mkdir -p "$(dirname -- "${MVN_LOG}")"
if [[ "${MERGE}" == true ]]; then
  AGENT_CONFIG="config-merge-dir=${AGENT_DIR}"
  echo "Merging Native Image metadata in ${AGENT_DIR}"
else
  rm -rf "${AGENT_DIR}"
  AGENT_CONFIG="config-output-dir=${AGENT_DIR}"
  echo "Collecting fresh Native Image metadata in ${AGENT_DIR}"
fi
if [[ "${CLASS_DEFINE_SUPPORT}" == true ]]; then
  AGENT_CONFIG="${AGENT_CONFIG},experimental-class-define-support"
  echo "Capturing classes defined at run time"
fi
mkdir -p "${AGENT_DIR}"

echo "Running ITs: ${IT_TESTS}"

set +e
JAVA_HOME="${GRAALVM_HOME}" PATH="${GRAALVM_HOME}/bin:${PATH}" \
  "${MVN}" -U -f "${POM}" clean verify \
  -P '!all' \
  -Dcargo.container.timeout=60000 \
  -Dnative.agent.jvmargs="-agentlib:native-image-agent=${AGENT_CONFIG},config-write-period-secs=60" \
  -Dit.test="${IT_TESTS}" \
  "$@" 2>&1 | tee "${MVN_LOG}"
MVN_STATUS=${PIPESTATUS[0]}
set -e

if [[ "${MVN_STATUS}" -ne 0 ]]; then
  # Cargo can fail to reap Tomcat when an embedded LDAP listener leaves non-daemon threads behind.
  # Treat that as a warning only when all integration tests actually completed successfully.
  if grep -Fq 'Failed to stop the Tomcat' "${MVN_LOG}" \
      && [[ -f "${FAILSAFE_SUMMARY}" ]] \
      && grep -Eq '<completed>[1-9][0-9]*</completed>' "${FAILSAFE_SUMMARY}" \
      && ! grep -Eq '<(errors|failures)>[1-9][0-9]*</' "${FAILSAFE_SUMMARY}"; then
    echo
    echo "WARNING: Cargo failed to stop Tomcat; integration tests completed successfully."
  else
    exit "${MVN_STATUS}"
  fi
fi

echo
echo "Native Image metadata available in ${AGENT_DIR}"
echo "Maven log: ${MVN_LOG}"
echo "Review/filter it, then merge the relevant entries into docker/core-native/src/main/resources/META-INF/native-image/"
echo "In particular, keep only the required agent-extracted-predefined-classes/*.classdata files and their entries in predefined-classes-config.json."
