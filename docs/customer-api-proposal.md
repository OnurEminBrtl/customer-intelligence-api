# Task #02 - Customer API proposal

Status: customer model explicitly approved by the developer on 2026-11-30. Customer implementation and real PostgreSQL verification passed before proceeding to Task #03; its order deletion guard is documented below.

## Proposed model

| Field | Type | Proposed rule |
|---|---|---|
| id | UUID | Server generated, immutable |
| firstName | String | Required, trimmed, 1-100 characters |
| lastName | String | Required, trimmed, 1-100 characters |
| email | String | Required, valid email, up to 254 characters; trimmed and lowercased with Locale.ROOT; unique in PostgreSQL |
| createdAt | Instant | Server generated, UTC, immutable |
| updatedAt | Instant | Server generated, UTC; updated on edits |

API boundaries use request/response DTOs. Clients cannot set identifiers or audit timestamps. Phone, address, segments, marketing consent and orders are outside this task. A customer record does not imply permission to contact that person.

## Proposed HTTP contract

Base path: `/api/v1/customers`.

| Method / path | Success | Behavior |
|---|---|---|
| POST / | 201 + Location + response DTO | Create a customer |
| GET /{id} | 200 + response DTO | Fetch an existing customer |
| GET / | 200 + paginated response | Zero-based page; default size 20, maximum 100; stable createdAt/id ordering |
| PUT /{id} | 200 + response DTO | Replace all editable fields; no upsert |
| DELETE /{id} | 204 | Permanently delete an existing customer without orders; 409 when orders exist |

Missing customer: 404. Invalid input, malformed JSON/UUID or invalid pagination: 400. Duplicate normalized email: 409, enforced by a named database unique constraint as well as an informative service check. Unsupported media types/methods retain appropriate HTTP statuses. Consistent problem responses must not echo rejected personal data or SQL details.

Task #03 adds a foreign-key deletion guard: customers with orders cannot be deleted. Revisit retention requirements before real use. No campaign sending or marketing-consent inference is included.

## Planned files and boundaries

- `pom.xml`: Boot-managed JPA, validation, PostgreSQL driver, Flyway core/PostgreSQL module; minimal compatible API documentation support when selected.
- `customer/domain/Customer.java`, `customer/dto/*`, `customer/repository/CustomerRepository.java`, `customer/service/CustomerService.java`, `customer/controller/CustomerController.java`.
- `common/error/*`: consistent errors, not-found/conflict handling and validation mapping.
- `src/main/resources/db/migration/V1__create_customers.sql`: explicit schema, constraints and audit timestamps.
- `application.yml` and documented environment variables: external PostgreSQL credentials, Hibernate schema validation, Flyway schema ownership, no open-session-in-view dependency.
- Relevant service, HTTP validation and real PostgreSQL integration tests, plus reproducible local database test instructions.
- README, requirements, decisions and task records updated to reflect actual implementation/results.

## Database environment and verification plan

The developer explicitly requested a fresh installation instead of the old internship-related PostgreSQL 15.17. A separate PostgreSQL 17.12 installation is now under ignored .tools; no old server, saved connection, credential or database is used. Docker is not required.

Local verification: use only the newly installed project-local PostgreSQL 17.12 binaries to create a separate temporary cluster under ignored build/test output, bind only to loopback and use a separate port with generated temporary credentials. Provide reproducible lifecycle instructions/helper code and cleanly stop only that temporary instance. No Docker installation, global service configuration or existing database modification is planned. Validate the actual migration and persistence behavior against PostgreSQL; do not claim an H2 test proves PostgreSQL compatibility.

The customer model has been confirmed. Database execution uses new project-owned clusters and generated credentials with SCRAM authentication. The old PostgreSQL Windows service stays untouched.

## Acceptance criteria

- Confirmed model and HTTP behavior are documented and implemented without additional business modules.
- CRUD uses DTOs, constructor injection, transaction boundaries and persistent PostgreSQL records.
- Flyway creates the schema; Hibernate validates it rather than silently updating it.
- Validation covers blanks, invalid email, length limits, malformed payloads and pagination limits.
- Normalized email uniqueness is enforced by the database, including update conflicts and concurrency-safe conflict handling.
- Tests verify create/read/list/update/delete, missing records, invalid requests, duplicate email and migration/constraint behavior.
- Maven Wrapper test/build commands and real HTTP/database results are recorded honestly.
- No credentials or real personal data are added to source, logs or commits. The local API remains clearly labeled as unsecured.
- Developer review explains entity versus DTO, database constraints versus service validation, transactions and migrations, and why customer identity is distinct from marketing consent.
