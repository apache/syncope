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
# Apache Syncope - AGENTS.md

This document provides context and guidelines for AI agents interacting with the Apache Syncope codebase.

## Project Overview

Apache Syncope is a unified identity management platform that enables consistent management of identities, attributes, group membership, relationships, and authorization across multiple applications and directories (LDAP, Active Directory, databases, SCIM, cloud IdPs).

**License:** Apache-2.0
**Inception Year:** 2010
**Website:** https://syncope.apache.org/
**Build JDK:** OpenJDK 21 (CI also runs on 27)
**Maven:** 3.9.5+ (CI uses 3.9.x)

## Architecture: Three Domains + Keymaster

Since 4.x the codebase is organized around three parallel domains sharing the same layering:

- **idrepo** - Users, Groups, AnyObjects, Realms, types, schemas, policies
- **idm** - Identity management extensions (roles, delegations, etc.)
- **am** - Access management (auth modules, OIDC clients, SAML SP, MFA, routes)

Each domain is split into `common/<domain>` (API contracts), `core/<domain>` (server logic + REST), `client/<domain>` (Wicket UIs).
**Keymaster** provides key management / encryption and lives in `common/keymaster` + `core/self-keymaster-starter`.
**SRA** (Secure Remote Access) is a security-enabled API gateway / reverse proxy built on Spring Cloud Gateway; it lives in `sra/` and is configured via `SRARoute` entities and auth policies, supporting CAS, OAuth 2.0, OIDC and SAML 2.0 client profiles.

Typical request flow: `client` → JAX-RS interface (`common/*/rest-api`) → implementation (`core/*/rest-cxf`) → logic (`core/*/logic`) → DAO (`core/persistence-api` → `core/persistence-jpa`) → database.

## Multi-Module Maven Structure

```
root (parent POM)
├── common/
│   ├── keymaster/            - Key management
│   │   ├── client-api/
│   │   ├── client-zookeeper/
│   │   └── self/
│   ├── idrepo/
│   │   ├── lib/              - Shared beans, TOs, utilities
│   │   └── rest-api/         - JAX-RS annotated service interfaces
│   ├── idm/
│   │   ├── lib/
│   │   └── rest-api/
│   └── am/
│       ├── lib/
│       └── rest-api/
├── core/
│   ├── idrepo/               - logic/ + rest-cxf/
│   ├── idm/                  - logic/ + rest-cxf/
│   ├── am/                   - logic/ + rest-cxf/
│   ├── persistence-api/      - Entity + DAO interfaces
│   ├── persistence-common/   - Shared persistence code
│   ├── persistence-jpa/      - OpenJPA entities and DAOs
│   ├── persistence-jpa-upgrader/ - JPA schema / data upgrade tooling
│   ├── persistence-neo4j/    - Neo4j persistence
│   ├── provisioning-api/     - Provisioning interfaces
│   ├── provisioning-java/    - Provisioning managers, push/pull
│   ├── workflow-api/         - Workflow interfaces
│   ├── workflow-java/        - Workflow logic
│   ├── spring/               - Spring Boot auto-configuration, security
│   ├── starter/              - Spring Boot starter
│   ├── self-keymaster-starter/
│   └── metrics-starter/      - Micrometer / metrics
├── client/
│   ├── idrepo/               - common-ui/, console/, enduser/, lib/
│   ├── idm/                  - console/, lib/
│   └── am/                   - console/, enduser/, lib/
├── sra/                      - Secure Remote Access API gateway (Spring Cloud Gateway)
├── wa/                       - Web Access (legacy): bootstrap/, starter/ with CAS
├── fit/                      - Functional integration tests
│   ├── build-tools/
│   ├── persistence-embedded/
│   ├── core-reference/
│   ├── console-reference/
│   ├── enduser-reference/
│   └── wa-reference/
├── ext/
│   ├── flowable/             - Workflow engine integration (Flowable)
│   ├── saml2sp4ui/           - SAML 2.0 Service Provider for UIs
│   ├── oidcc4ui/             - OpenID Connect for UIs
│   ├── elasticsearch/        - Elasticsearch persistence
│   ├── opensearch/           - OpenSearch persistence
│   ├── scimv2/               - SCIM v2 API
│   └── openfga/              - OpenFGA authorization
├── standalone/               - Standalone distribution
├── docker/                   - Docker images (console/, core/, enduser/, sra/, wa/)
├── archetype/                - Maven archetype
└── src/main/asciidoc/        - Reference guide / getting started sources
```

Note: Kubernetes Helm charts are **not** a top-level module; they live under `docker/src/main/resources/kubernetes/`.

## Key Technologies and Dependencies

Exact dependency versions are defined in the root `pom.xml` (`<properties>` and
`<dependencyManagement>`) and module POMs; consult those files, `mvn help:evaluate`, or
`mvn dependency:tree` rather than duplicating version numbers here.

### Core stack

- **Java 21 / Jakarta EE** - compiled with `<release>21</release>`.
- **Spring Boot** - BOM, auto-configuration and embedded Tomcat.
- **Apache CXF** - JAX-RS (REST) endpoints.
- **OpenJPA** - JPA provider (not Hibernate).
- **Spring Security** - authentication/authorization in core and clients (no Apache Shiro).
- **Apache Wicket** - Console / Enduser UIs (not React/Vue/Angular).
- **Swagger / OpenAPI** - annotations and Swagger UI.
- **Spring Cloud Gateway** - SRA API gateway.

### Security & identity protocols

- **Pac4j** - SAML 2.0 (`ext/saml2sp4ui`, SRA) and OpenID Connect (`ext/oidcc4ui`)
- **CAS** / CAS client - used by the `wa` module and SRA CAS client profile
- **OpenFGA** - relationship-based authorization, `ext/openfga`
- **SCIM v2** - `ext/scimv2`
- **BouncyCastle**, **Nimbus JOSE+JWT** - crypto/JWT support

### Persistence, search, workflow

- **OpenJPA** with `jakarta.persistence` annotations
- **Spring Data JPA** - `SyncopeJPARepository` extends `SimpleJpaRepository`
- **Neo4j** - `core/persistence-neo4j`
- **Elasticsearch / OpenSearch** - optional persistence
- **Flowable** - workflow engine (`ext/flowable`); legacy Flowable UI modeler dependencies also referenced
- **Debezium** - CDC integration

### Connectors (ConnId bundles, configured via `connid.*.version`)

ConnId bundles in `fit/build-tools`: LDAP, Active Directory, Azure, SCIM, Okta, ServiceNow,
Database, CSV directory, Kafka, REST, Google Apps, SOAP, LDUP.

### Apache Commons

`commons-lang3`, `commons-text`, `commons-codec`, `commons-jexl3` are pinned in the root POM;
others (`commons-io`, `commons-collections4`, ...) are managed transitively by the Spring Boot BOM.

### Testing stack

- **JUnit Jupiter** + **Mockito** + **AssertJ** - unit tests
- **Spring Boot Test** - context/integration tests
- **Testcontainers** - `core/persistence-jpa` DB profiles and `ext/openfga/client-openfga`
  (FIT uses embedded PostgreSQL + Cargo instead)
- **Awaitility** - polling / waits in FIT
- **JaCoCo** - coverage

## Agent Guidelines

### Code Quality Standards

1. **Module boundaries**
   - `common/<domain>/rest-api`: JAX-RS **interfaces** only (annotations live here)
   - `core/<domain>/rest-cxf`: implementations, extend `Abstract*Service`
   - `core/<domain>/logic`: business logic, classes usually named `*Logic` / `*LogicOp`
   - `core/persistence-api`: entity and DAO **interfaces**
   - `core/persistence-jpa`: JPA entities (`JPA*`) and DAO implementations (`JPA*DAO`)
   - `ext/*`: optional integrations; keep core free of optional dependencies

2. **Persistence**
   - JPA provider is **OpenJPA**, annotations are `jakarta.persistence.*`
   - Entity interfaces live in `core/persistence-api/entity`, implementations in `core/persistence-jpa/entity`
   - DAO interfaces in `core/persistence-api/dao`, implementations in `core/persistence-jpa/dao`
   - Never mix raw SQL in business logic; use DAOs / JPQL / Criteria

3. **Security-first**
   - Use the existing Spring Security configuration (`core/spring`) and the domain auth modules
   - Validate inputs via Bean Validation (`jakarta.validation`) and existing validators
   - Use parameterized JPA/JPQL queries only; never concatenate user input
   - Never log secrets, passwords, tokens, or key material

4. **Testing**
   - Unit tests: JUnit Jupiter + Mockito in the same module under `src/test/java`
   - Integration/FIT: `fit/core-reference`, `fit/console-reference`, `fit/enduser-reference`, `fit/wa-reference`
     (see [Integration Tests (FIT)](#integration-tests-fit) for commands)
   - Embedded DB tests: `fit/persistence-embedded`
   - Prefer meaningful coverage of logic-bearing classes; exceptions, annotations, enums and
     Spring `@Configuration` classes are lower priority
   - Test-only changes: run the affected module's tests and Checkstyle
   - Production behavior changes: also run `fit/core-reference` when feasible (and `fit/wa-reference` for WA/SRA changes)
   - Tests must be independent: never rely on class execution order
   - **Neo4j persistence tests** (`core/persistence-neo4j`) require the `-Pneo4j` profile and a
     running Docker daemon: they start Neo4j containers via the `docker-maven-plugin` and run
     through `maven-failsafe-plugin` (integration tests), e.g.
     `mvn -pl core/persistence-neo4j -Pneo4j verify`. Use `-Dit.test=...` to select individual
     tests (surefire's `-Dtest=...` does not apply).
   - **OpenFGA client tests** (`ext/openfga/client-openfga`) use Testcontainers and are skipped
     by default: run `mvn -pl ext/openfga/client-openfga -Popenfga test` (Docker daemon required).

5. **No compiler warnings**
   - Produce clean compilation output: zero compiler warnings (unchecked, deprecation, raw types, etc.).
   - Fix root causes rather than suppressing warnings with `@SuppressWarnings`.
   - Verify by running `mvn -pl <module> test-compile` and checking for warnings.

6. **Modernizer rules**
   - Code must pass the `modernizer:modernizer` check (e.g. prefer `java.util.Map.of()` over traditional map construction).
   - Verify by running `mvn -pl <module> modernizer:modernizer` and fixing any reported violations.

### Common Code Patterns

#### JAX-RS service interface (`common/<domain>/rest-api`)

```java
package org.apache.syncope.common.rest.api.service;

@Tag(name = "Groups")
@Path("groups")
public interface GroupService extends AnyService<GroupTO> {

    @Override
    GroupTO read(String key);
}
```

REST interfaces use standard JAX-RS annotations (`@GET`, `@POST`, `@PATCH`, `@Produces`, `@Consumes`)
with `MediaType.APPLICATION_JSON` on individual methods where needed.

#### REST implementation (`core/<domain>/rest-cxf/.../service`)

```java
public class GroupServiceImpl extends AbstractAnyService<GroupTO, GroupCR, GroupUR> implements GroupService {

    protected final GroupDAO groupDAO;

    protected final GroupLogicOp logic;

    public GroupServiceImpl(
            final AnySearchCondVisitor searchCondVisitor,
            final GroupDAO groupDAO,
            final GroupLogicOp logic) {

        super(searchCondVisitor);
        this.groupDAO = groupDAO;
        this.logic = logic;
    }
}
```

There are **no** `@RestResource` / `@RestMethod` annotations; use standard JAX-RS plus the `JAXRSService` interfaces.

#### JPA entity (`core/persistence-jpa/.../entity`)

```java
package org.apache.syncope.core.persistence.jpa.entity;

@Entity
@Table(name = JPADelegation.TABLE, uniqueConstraints =
        @UniqueConstraint(columnNames = { "delegating_id", "delegated_id" }))
@Cacheable
@DelegationCheck
public class JPADelegation extends AbstractGeneratedKeyEntity implements Delegation {
    public static final String TABLE = "Delegation";

    @ManyToOne(optional = false)
    private JPAUser delegating;

    @NotNull
    @Column(nullable = false)
    private OffsetDateTime startDate;
}
```

#### DAO (`core/persistence-api/dao` + `core/persistence-jpa/dao`)

```java
public interface GroupDAO extends AnyDAO<Group> { ... }

// implementation in core/persistence-jpa/dao, e.g. JPAGroupDAO
```

#### Provisioning (`core/provisioning-java`)

```java
public class DefaultGroupProvisioningManager implements GroupProvisioningManager {
    // push / pull / deprovision logic
}
```

#### Client UI (`client/<domain>`)

The Console and Enduser are **Apache Wicket** applications on Spring Boot
(`wicket-spring-boot-starter`), not React/Vue/Angular.

#### Unit tests in `core/spring`

`core/spring` hosts pure unit tests for security (JWS, MFA, throttling, role authorization,
encryptor), Groovy sandbox / implementations and password rules. Follow these patterns:

- Use JUnit Jupiter + Mockito; plain `mock(...)` is fine, `MockitoExtension` is optional.
- Put the test in the same package as the class under test when protected members need to be
  exercised (for example filters' `doFilterInternal` or rules' `enforce`).
- Use `@SpringJUnitConfig(classes = { SpringTestConfiguration.class })` when the test needs a
  Spring context (for example `ApplicationContextProvider`, Groovy whitelist or encryptor).
- Use `mockStatic(...)` for static collaborators where needed (for example `AuthContextUtils` in
  logic/provisioning tests).
- Save and restore global static state in `@BeforeEach` / `@AfterEach`:
  - `ApplicationContextProvider` (application context **and** bean factory)
  - `SecurityContextHolder` (call `clearContext()`)
  - JCache caches used by throttlers
- Do **not** leave `ApplicationContextProvider` set to `null`: Spring Test caches application
  contexts and will not re-invoke `ApplicationContextAware` on a cached context, which can break
  unrelated tests in the same module run.
- For time-dependent throttlers, override the clock supplier instead of sleeping.
- Respect Checkstyle `ImportOrder`: static imports first (alphabetical, separate group), then
  non-static imports alphabetically.

## Build Commands

### Maven

```bash
# Fast local build (skip tests)
mvn clean install -DskipTests

# Full build including unit + integration (FIT) tests - slow
mvn clean install

# Everything except the FIT integration tests
mvn clean install -DskipITs

# Single module + required upstream modules
mvn clean install -pl core/idrepo -am

# Tests only (ignore failures to inspect all)
mvn test -Dmaven.test.failure.ignore=true

# Unit tests for one module plus Checkstyle
mvn -pl core/spring test checkstyle:check

# Single test class / selected test classes
mvn -pl core/spring -Dtest=MyTest test
mvn -pl core/spring -Dtest='MyTest,OtherTest' -DfailIfNoTests=false test

# Disable Maven build cache (avoids stale results when verifying fixes)
mvn -pl <module> ... -Dmaven.build.cache.enabled=false

# JPA persistence tests against a real DBMS via Docker/Testcontainers (default: embedded PostgreSQL)
mvn -pl core/persistence-jpa -Pmysql test
mvn -pl core/persistence-jpa -Pmariadb test
mvn -pl core/persistence-jpa -Poracle test

# OpenFGA client tests (Testcontainers / Docker; skipped by default)
mvn -pl ext/openfga/client-openfga -Popenfga test

# Static checks used by CI
mvn checkstyle:check tools:verify-legal-files modernizer:modernizer apache-rat:check

# Site / docs (AsciiDoc reference guide)
mvn clean generate-resources site-deploy -Psite

# Docker profile (adds docker/ module)
mvn clean install -Pdocker
```

### Integration Tests (FIT)

The `fit/` modules are part of the default reactor and are **not** unit tests: they start an
embedded PostgreSQL, deploy WARs into a Cargo-managed Tomcat (`tomcat.version` in root POM) and
exercise the REST API, the Console (WicketTester, in-process) and the Enduser. A plain
`mvn clean install` therefore runs them too - use `-DskipITs` (or `-DskipTests`) to skip them.
Payara and WildFly are also supported via the `payara-it` / `wildfly-it` profiles.

| Module | Content |
|--------|---------|
| `fit/build-tools` | Shared WAR deployed by all FIT setups (ConnId bundles, test resources) |
| `fit/persistence-embedded` | Embedded PostgreSQL (`io.zonky.test`) behind the `embedded` Spring profile |
| `fit/core-reference` | **All IT sources**: Core REST (`org.apache.syncope.fit.core`), Console (`...fit.console`), Enduser (`...fit.enduser`) |
| `fit/console-reference` | Console WAR (deployed by `fit/wa-reference`) |
| `fit/enduser-reference` | Enduser WAR (deployed by `fit/wa-reference`) |
| `fit/wa-reference` | WA WAR plus UI ITs (`OIDCC4UIITCase`, `OpenFGAUIITCase`, `SAML2SP4UIITCase`, `org.apache.syncope.fit.ui`) and SRA ITs (`CASSRAITCase`, `OAUTH2SRAITCase`, `OIDCSRAITCase`, `SAML2SRAITCase`, `org.apache.syncope.fit.sra`) |

FIT modules resolve project artifacts from the local repository (not from a reactor), so
install everything first - this is exactly what CI does before running any FIT job:

```bash
mvn -U -T 1C -P 'skipTests,all'
```

Core FIT runs `maven-failsafe-plugin` (`*ITCase`) during `verify`, deploying the WAR to
`http://localhost:9080/syncope` (property `cargo.servlet.port`):

```bash
# Default: embedded PostgreSQL + all extensions (Spring profile "embedded,all")
mvn -f fit/core-reference/pom.xml verify

# Single IT / several ITs - -Dit.test is failsafe; -Dtest only reaches surefire
mvn -f fit/core-reference/pom.xml verify -Dit.test=RESTITCase
mvn -f fit/core-reference/pom.xml verify -Dit.test='RESTITCase,UserITCase'

# Same flags as CI, to silence unrelated plugins
mvn -f fit/core-reference/pom.xml verify -Dit.test=RESTITCase \
  -Dinvoker.streamLogs=true -Dmodernizer.skip=true -Drat.skip=true \
  -Dcheckstyle.skip=true -Djacoco.skip=true
```

Backend-specific runs use the `*-it` profiles below. They start containers with
`docker-maven-plugin` (Docker daemon required). `elasticsearch-it`, `opensearch-it`,
`mysql-it`, `mariadb-it` and `oracle-it` restrict failsafe to
`org/apache/syncope/fit/core/*ITCase` (Console/Enduser ITs are not run); `debezium-it` and
`syncrepl-it` run only `DebeziumITCase` / `SyncReplITCase`; `zookeeper-it`, `neo4j-it`,
`payara-it` and `wildfly-it` run the full suite:

| Profile | Spring profile / container |
|---------|----------------------------|
| `zookeeper-it` | `embedded,zookeeper` - ZooKeeper (keymaster) |
| `elasticsearch-it` | `embedded,elasticsearch` - Elasticsearch |
| `opensearch-it` | `embedded,opensearch` - OpenSearch |
| `mysql-it` | `embedded,mysql` - MySQL |
| `mariadb-it` | `embedded,mariadb` - MariaDB |
| `oracle-it` | `embedded,oracle` - Oracle |
| `neo4j-it` | `embedded,neo4j` - Neo4j |
| `payara-it` | `embedded,payara` - Payara |
| `wildfly-it` | `embedded,wildfly` - WildFly |
| `debezium-it` | MySQL + Kafka Connect, only `DebeziumITCase` |
| `syncrepl-it` | OpenLDAP, only `SyncReplITCase` |

```bash
mvn -f fit/core-reference/pom.xml -P mysql-it
mvn -f fit/core-reference/pom.xml -P elasticsearch-it
```

#### External search backends: index refresh and IT timing

When the `elasticsearch-it` / `opensearch-it` profile is active, `AnySearchDAO` is backed by the
external index. User / Group / AnyObject documents are written by
`ElasticsearchIndexManager#entity` / `OpenSearchIndexManager#entity`, which are
`@TransactionalEventListener`s invoked after commit; unlike the Realm branch, they do **not**
pass `refresh(Refresh.True)`. Changes therefore become searchable only after the index refresh
interval (default 1s), which can be longer on loaded CI runners.

This makes ITs that assert exact counts immediately after create / update / delete racy; many
existing ITs use ad-hoc `Thread.sleep(2000)` blocks guarded by `IS_EXT_SEARCH_ENABLED`, which are
not real readiness checks. Prefer Awaitility polling until the expected state is observed,
re-reading all involved values inside the retry loop. Also note that with external search
`orderBy` does not participate in `AnySearchDAO.count(...)`, so comparing two counts only checks
whether the index changed between the two requests. These failures typically reproduce only in
CI (containerised ES/OS with limited heap), not locally.

WA FIT deploys Core, Console, Enduser and WA WARs over HTTPS (9443), starts `httpbin` and
`openfga` containers; the SRA ITs additionally launch `sra/target/syncope-sra.jar` on port 8080:

```bash
mvn -f fit/wa-reference/pom.xml verify -Dit.test=OIDCC4UIITCase
mvn -f fit/wa-reference/pom.xml verify -Dit.test=OpenFGAUIITCase
mvn -f fit/wa-reference/pom.xml verify -Dit.test=org.apache.syncope.fit.sra.OIDCSRAITCase
mvn -f fit/wa-reference/pom.xml verify -Dit.test=org.apache.syncope.fit.sra.OAUTH2SRAITCase
mvn -f fit/wa-reference/pom.xml verify -Dit.test=org.apache.syncope.fit.sra.CASSRAITCase

# SAML2SP4UI additionally needs the test keystore on its test classpath
mkdir -p fit/wa-reference/target/test-classes
cp fit/core-reference/src/test/resources/saml.keystore.jks fit/wa-reference/target/test-classes/
mvn -f fit/wa-reference/pom.xml verify -Dit.test=SAML2SP4UIITCase

# SRA SAML 2.0 profile
mvn -f fit/wa-reference/pom.xml verify -Dit.test=org.apache.syncope.fit.sra.SAML2SRAITCase
```

`-P debug` and `-P hotswap` (all `fit/*-reference` modules) change the default goal to
`clean verify cargo:run`: Tomcat stays in the foreground with JDWP on port 8000 for interactive
debugging (`debug` also exists in `client/*`, `wa`, `sra` and `core/self-keymaster-starter`).

Reports: `target/failsafe-reports/`; Cargo/Tomcat logs under `target/log/`.

### Profiles

| Profile | Purpose |
|---------|---------|
| `skipTests` | Skip tests via profile (used by CI build step) |
| `docker` | Adds the `docker` module / image build |
| `site` | AsciiDoc site generation and deployment |
| `apache-release` | Release signing / deploy with module publishing disabled where appropriate |
| `mysql`, `mariadb`, `oracle` | `core/persistence-jpa` only: run its tests against the matching DBMS via Testcontainers instead of embedded PostgreSQL |
| `openfga` | `ext/openfga/client-openfga` only: enable tests against OpenFGA via Testcontainers |
| `neo4j` | `core/persistence-neo4j` only: run its integration tests against Neo4j containers via the `docker-maven-plugin` |
| `zookeeper-it`, `elasticsearch-it`, `opensearch-it`, `mysql-it`, `mariadb-it`, `oracle-it`, `neo4j-it`, `payara-it`, `wildfly-it`, `debezium-it`, `syncrepl-it` | `fit/core-reference` only: run FIT against the matching backend/container - see [Integration Tests (FIT)](#integration-tests-fit) |
| `debug`, `hotswap` | `fit/*-reference` only: start the container for interactive debugging instead of running ITs |
| `all` | `fit/core-reference` only: active by default, adds extension modules and enables `embedded,all` Spring profile |

### Docker Compose

Compose files live in `docker/src/main/resources/docker-compose/`:

```bash
cd docker/src/main/resources/docker-compose

docker compose -f docker-compose-all.yml up -d --build        # full stack, PostgreSQL
docker compose -f docker-compose-postgresql.yml up -d
docker compose -f docker-compose-mysql.yml up -d
docker compose -f docker-compose-mariadb.yml up -d
docker compose -f docker-compose-oracle.yml up -d
docker compose -f docker-compose-ha.yml up -d                 # HA setup
```

`docker-compose-all.yml` is the full deployment (Core, Console, Enduser, WA, SRA, Keymaster/Zookeeper)
on **PostgreSQL**, not MySQL.

### Kubernetes (Helm)

```bash
kubectl apply -f docker/src/main/resources/kubernetes/syncope/
# or Helm
helm install syncope ./docker/src/main/resources/kubernetes/syncope
helm install postgres ./docker/src/main/resources/kubernetes/postgres
```

Charts: `docker/src/main/resources/kubernetes/syncope/` (Core, Console, Enduser)
and `docker/src/main/resources/kubernetes/postgres/`.

## Database Support

- **PostgreSQL** - default for Docker/K8s
- **MySQL**, **MariaDB**, **Oracle**
- **Neo4j** - via `core/persistence-neo4j` (GitHub Actions workflow `neo4j.yml`)
- **Elasticsearch / OpenSearch** - via `ext/elasticsearch` / `ext/opensearch`
- Embedded DB for tests - `fit/persistence-embedded`

Spring profiles select the database in Docker (`docker,postgresql,saml2`, `docker,mysql`, ...).

## CI / Quality Gates

CI is on **GitHub Actions** (`.github/workflows/`), not Jenkins:

- `crosschecks.yml` - build + validate + test matrix on JDK 21 and 27, Linux/Windows/macOS
- `codeql-analysis.yml` - CodeQL security analysis
- `dockerhub.yml` - Docker image publication (`-P 'skipTests,all,docker'`)
- `fit_Tomcat_PostgreSQL.yml` (default `fit/core-reference`), `fit_Elasticsearch.yml`, `fit_OpenSearch.yml`, `fit_Zookeeper.yml`, `fit_Payara.yml`, `fit_Wildfly.yml`, `fit_Tomcat_LiveSync.yml` (`debezium-it` + `syncrepl-it`)
- `fit_WA_OIDCC4UI.yml`, `fit_WA_OpenFGA.yml` (also runs `ext/openfga/client-openfga` with `-Popenfga`), `fit_WA_SAML2SP4UI.yml`, `fit_WA_SRA_CASClient.yml`, `fit_WA_SRA_OAuth2.yml`, `fit_WA_SRA_OIDC.yml`, `fit_WA_SRA_SAML2.yml`
- `mysql.yml`, `mariadb.yml`, `oracle.yml`, `neo4j.yml` - `core/persistence-jpa` (or `-neo4j`) tests + the matching `fit/core-reference` `*-it` profile

Every FIT job starts with `mvn -U -T 1C -P 'skipTests,all'` and then runs
the corresponding `mvn -f fit/...` command (see [Integration Tests (FIT)](#integration-tests-fit)).

Quality tooling: Checkstyle, Modernizer, Apache RAT, JaCoCo, Maven Enforcer.

## Troubleshooting

1. **JDK errors** - build requires JDK 21 (`targetJdk=21`); older JDKs fail at compile.
1. **Checkstyle/Modernizer/RAT failures** - run the same goals as CI (see Build Commands) before submitting.
1. **FIT failures** - default FIT needs no Docker (embedded PostgreSQL via `fit/persistence-embedded`);
   the `*-it` profiles and `fit/wa-reference` start containers with `docker-maven-plugin` (WA also
   needs `httpbin` and `openfga`), so Docker must be running and its images reachable. Install the
   project first (`-P 'skipTests,...'`), otherwise FIT resolves stale artifacts from the local repository.
1. **Docker stack issues** - use the compose files under `docker/src/main/resources/docker-compose/`
   and check `SPRING_PROFILES_ACTIVE` matches the chosen database.
1. **UI changes** - Console/Enduser are Wicket apps; rebuild `client/<domain>` and use the
   `*-reference` FIT modules for regression checks.
1. **Test order interference** - if a test fails only in the full module run, look for global
   static state (`ApplicationContextProvider`, `SecurityContextHolder`, JCache) that was not
   saved and restored around the test.
1. **External-search FIT failures (counts / visibility)** - `elasticsearch-it` and
   `opensearch-it` index writes are near-real-time (no forced refresh for Users / Groups /
   AnyObjects), so exact-count assertions right after mutations can fail only in CI; see
   [External search backends](#external-search-backends-index-refresh-and-it-timing).

## Repository Information

- **Main Repository:** https://github.com/apache/syncope/
- **CI:** GitHub Actions - https://github.com/apache/syncope/actions
- **Issue Tracker:** https://issues.apache.org/jira/browse/SYNCOPE
- **Mailing Lists:** `user@syncope.apache.org`, `dev@syncope.apache.org`, `commits@syncope.apache.org`
  - Archives: https://lists.apache.org/list.html?dev@syncope.apache.org
- **Website & Docs:** https://syncope.apache.org/

## For AI Agents Working with Syncope

1. **Respect the domain layering**: `common/<domain>/rest-api` → `core/<domain>/rest-cxf` → `core/<domain>/logic` → DAO.
2. **JPA is OpenJPA + Jakarta Persistence**: do not introduce Hibernate-specific APIs.
3. **No Shiro**: authentication/authorization is Spring Security (core/clients) plus Pac4j and OpenFGA.
4. **UIs are Apache Wicket**, not SPA frameworks.
5. **Optional features belong in `ext/`**; core must not depend on them.
6. **Keep JDK 21 compatibility** and run Checkstyle/Modernizer/RAT-compatible code.
7. **Keep unit tests order-independent** and restore global static state
   (`ApplicationContextProvider`, `SecurityContextHolder`, JCache) after each test.

---

*This AGENTS.md was generated for Apache Syncope 4.x to assist AI agents and developers working with the codebase.*
