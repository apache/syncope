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

# A Native Image executable is not statically linked: it depends on the glibc of the JDK used to build it, so the
# base image must provide a glibc which is not older than the build host one. It also links against FreeType and
# BZip2 (via libfontmanager, used for report generation), which Native Image does not bundle: they are taken from
# a Debian build stage instead.
FROM debian:trixie-slim AS runtime-libs
RUN apt-get update \
    && apt-get install -y --no-install-recommends libbz2-1.0 libfreetype6 \
    && rm -rf /var/lib/apt/lists/* \
    && mkdir -p /runtime-libs \
    && cp -a /lib/x86_64-linux-gnu/libbz2.so.1* \
             /lib/x86_64-linux-gnu/libbrotlicommon.so.1* \
             /lib/x86_64-linux-gnu/libbrotlidec.so.1* \
             /lib/x86_64-linux-gnu/libfreetype.so.6* \
             /lib/x86_64-linux-gnu/libpng16.so.16* \
             /runtime-libs/

# Distroless: glibc (2.41), zlib, CA certificates, nsswitch and the non-root user 65532 - no shell, no package
# manager, about a third of the size of ubuntu:24.04.
FROM gcr.io/distroless/base-debian13:nonroot
LABEL org.opencontainers.image.authors="dev@syncope.apache.org"

# FreeType and its dependencies: glibc and zlib are already provided by the distroless base image.
COPY --from=runtime-libs /runtime-libs/ /usr/lib/x86_64-linux-gnu/

# Native Image emits the executable together with the JDK native libraries it needs (awt, fontmanager, ...)
COPY --chown=65532:65532 conf/ /opt/syncope/conf/
COPY --chown=65532:65532 bundles/ /opt/syncope/bundles/
COPY --chown=65532:65532 syncope lib*.so /opt/syncope/bin/

ENV LD_LIBRARY_PATH=/opt/syncope/bin
ENV SPRING_PROFILES_ACTIVE=docker,postgresql
ENV SPRING_CONFIG_ADDITIONAL_LOCATION=optional:file:/opt/syncope/conf/

WORKDIR /opt/syncope
USER nonroot

EXPOSE 8080
ENTRYPOINT ["/opt/syncope/bin/syncope", "-Dsyncope.connid.location=file:/opt/syncope/bundles"]
