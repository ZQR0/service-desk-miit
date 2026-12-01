# Service Desk REST-first MVP Design

## Intent

Bring the existing учебный Service Desk to a demonstrable MVP in which a user can authenticate, the application enforces all five existing roles, administrators can maintain the reference data needed for work, and users can create and read requests within their permitted scope.

The repository documentation and the copy-ready listings in `Docs/Code` are the product source of truth. The implementation should correct the current permissive security configuration and complete the existing modules instead of introducing a new architecture.

## Goals

- Provide working database-backed authentication through Spring Security session/form login.
- Enforce authorization both at the HTTP boundary and in services through method security.
- Support the existing roles: `TEACHER`, `DEPARTMENT_HEAD`, `DEPARTMENT_STAFF`, `DUTY_OFFICER`, and `ADMIN`.
- Provide a stable `/api/v1` JSON API with validation, pagination, DTOs, and consistent errors.
- Let an administrator create and maintain users and catalog entries.
- Let authenticated users read audiences and let administrators maintain them.
- Let an authenticated user create a request as themself, never as an arbitrary supplied user.
- Restrict request lists and details to each role's allowed scope.
- Supply usable local development accounts with BCrypt passwords.
- Preserve a clean Flyway upgrade path and verify the release with automated tests and a Docker-backed smoke check where the environment permits it.

## Non-goals

- Dashboard and reporting.
- Workflow actions or arbitrary status changes, including approval, rejection, assignment, start, completion, and cancellation.
- Notifications, email, chat, or SSE.
- Checklists.
- JWT/OAuth2 authentication.
- A new frontend or further development of the existing Thymeleaf pages.
- OpenAPI generation, CI, metrics, and production deployment hardening beyond what is needed to run the MVP reliably.

The existing workflow, notification, and dashboard interfaces may remain as unused placeholders. Existing Thymeleaf resources may remain in the repository, but they are not part of MVP acceptance.

## Anti-goals

- Do not expose JPA entities or password hashes through controllers.
- Do not trust `userId`, role, status, executor, or approval data supplied by a client when creating a request.
- Do not disable CSRF for the session-based API.
- Do not implement authorization only by hiding data in the UI.
- Do not physically delete catalog services or audiences that may be referenced by historical requests.
- Do not rewrite already-applied migrations `V1` through `V4`; schema and seed corrections use new migrations.
- Do not expand the MVP into the excluded modules merely because their schema already exists.

## Constraints and source decisions

- Java 21, Spring Boot 3.5.7, Gradle wrapper, PostgreSQL, Flyway, Spring Data JPA, Spring Security, Jakarta Validation.
- The API contract is REST-first under `/api/v1`; browser form login remains the authentication mechanism.
- PostgreSQL remains the persistence database; repository behavior must not be validated against H2.
- Existing role and request-status names in `V1__init.sql` remain unchanged.
- A department head is any user with role `DEPARTMENT_HEAD` assigned to that department, matching the documented MVP option A.
- Request creation always starts in `PENDING_HEAD`; because workflow is out of scope, the MVP contains no endpoint that changes this status.
- Catalog deactivation is soft deletion through an `active` flag.
- Audiences receive an `active` flag for the same historical-data safety and consistent administration behavior. Existing rows are backfilled to active.
- Pagination defaults to page `0`, size `20`, with size constrained to `1..100`. Public controller sort fields are explicitly whitelisted.
- API error messages can remain in clear English while domain data and existing UI text remain Russian; stable error codes are the machine contract.
- Role or department changes made by an administrator take effect on the user's next HTTP request, including an already-authenticated session. A small security-context refresh filter reloads the principal from the database once per request; the accepted MVP tradeoff is one indexed user lookup per authenticated request.
- `TEACHER`, `DEPARTMENT_HEAD`, and `DEPARTMENT_STAFF` must have a department. `DUTY_OFFICER` and `ADMIN` may have no department. User create/update validation rejects an invalid role/department combination with a stable business error.

## Approaches considered

### 1. REST-first completion — selected

Implement the target modules and security around `/api/v1`, using the repository's reference implementation as a starting point and filling its documented production gaps. This gives a coherent backend contract, is straightforward to test with MockMvc/Postman, and matches `Docs/09-rest-api.md`.

Tradeoff: the existing Thymeleaf screens will no longer be the primary supported experience.

### 2. MVC-first repair

Keep `/requests` and Thymeleaf as the primary product surface and add role checks around the current forms.

Tradeoff: this is initially smaller, but it preserves client-supplied author IDs and entity-oriented service boundaries unless the same backend refactor is also performed. It diverges from the documented target API and leaves administration incomplete.

### 3. Hybrid REST and Thymeleaf release

Complete the REST API while adapting all existing pages to the same services.

Tradeoff: this provides the broadest demo but nearly doubles controller and acceptance-test work without supporting the stated MVP priorities.

## Architecture

The application remains a modular Spring Boot monolith. Each in-scope domain exposes DTO-based service interfaces and REST controllers. Controllers validate transport input and delegate; services own transactions, lookups, business checks, and role-aware scope; repositories own database queries and eager-fetch plans needed for mapping.

Cross-cutting web behavior lives in `common`: `ApiError`, `PageResponse`, domain exceptions, pagination validation, and `ApiExceptionHandler`. Security exposes an `AuthenticatedUser` principal and a small `CurrentUser` interface so business services do not read raw request parameters or depend directly on `SecurityContextHolder`.

No domain event is required for request creation because notifications are excluded. A `Clock` bean is used for deterministic due-date calculation.

## Authentication and authorization

### Authentication contract

- `GET /login` serves Spring Security's login form.
- `POST /login` authenticates a database user, creates an HTTP session, and returns `204 No Content` on success or a JSON `401` on failure.
- `POST /logout` invalidates the session and returns `204 No Content`.
- `GET /api/v1/auth/me` returns the authenticated user's ID, login, role, and nullable department ID, never credentials.
- `GET /api/v1/auth/csrf` materializes and returns the current CSRF token for API clients; the same token is also available through the configured `XSRF-TOKEN` cookie.
- Anonymous API access returns JSON `401`; authenticated access outside role/scope returns JSON `403` unless revealing object existence would leak data, in which case request reads return `404`.
- CSRF uses `CookieCsrfTokenRepository`; all state-changing session requests require the token.
- Method security is enabled. Administrative mutations are protected at service level in addition to URL/controller rules.
- HTTP Basic authentication is not enabled; the supported contract is the form-login session and CSRF token.
- On every authenticated request, the application reloads the principal by database ID and replaces the session authentication when the login, password hash, role, or department changed. A deleted current user has their session invalidated and receives `401`.

### Role matrix

| Capability | TEACHER | DEPARTMENT_HEAD | DEPARTMENT_STAFF | DUTY_OFFICER | ADMIN |
| --- | --- | --- | --- | --- | --- |
| Read own profile | yes | yes | yes | yes | yes |
| Administer users | no | no | no | no | yes |
| Read active catalog/audiences | yes | yes | yes | yes | yes |
| Administer catalog/audiences | no | no | no | no | yes |
| Create request as current user | yes | yes | yes | yes | yes |
| List/read requests | own authored | authors in own department | authors in own department | assigned to self | all |

Creating a request is allowed for every authenticated role because the documentation defines it as an authenticated endpoint. Role-specific lifecycle behavior belongs to the excluded workflow module.

## Common API behavior

- All responses use DTOs.
- Create endpoints return `201 Created`, a `Location` header, and the created DTO.
- Successful updates return the updated DTO; successful deactivation and password reset return `204 No Content`.
- Validation failures return `400` with code `VALIDATION_FAILED` and field errors.
- Malformed JSON, invalid enum/date/number input, pagination outside limits, and unsupported sort fields return stable `400` errors.
- Missing resources return `404`; duplicate names/logins return `409`; optimistic/domain conflicts return `409`.
- Unexpected failures return a generic `500` payload without exception messages, SQL, or stack traces.
- Page responses expose `content`, `page`, `size`, `totalElements`, and `totalPages`.

## Users module

- Replace `AppUserRepository` with `UserRepository` and case-insensitive login lookup.
- Add `RoleName` for safe comparisons while keeping the normalized `role` table.
- Implement DTOs and mapper without password or relationship collections.
- Implement user create, read, department-filtered list, update, and password reset.
- Normalize login and names; hash raw passwords with BCrypt.
- Duplicate logins are rejected case-insensitively.
- Validate department assignment by role: teacher and department roles require it; duty officer and admin may omit it.
- Role and department reference endpoints are read-only for authenticated users so clients can populate forms; user mutation endpoints remain admin-only.
- `GET /api/v1/users/me` returns the full current user's safe profile. `/api/v1/auth/me` remains the compact security identity endpoint.

## Catalog and audiences

Catalog endpoints provide paginated active search to all authenticated users. Admins may include inactive entries, create, update, and deactivate entries. Name uniqueness is case-insensitive. A request can reference only an active service.

Audience endpoints mirror the same shape: authenticated active search/read and admin create/update/deactivate. Audience number uniqueness is case-insensitive. A request can reference only an active audience.

The new active columns are added in one new migration with `NOT NULL DEFAULT true`, preserving all existing data.

## Requests

- `POST /api/v1/requests` accepts only `audienceId`, `serviceId`, and optional description up to 4000 characters.
- The author comes from `CurrentUser`; initial status comes from the status repository.
- The service deadline is snapshotted and `dueAt` is calculated from the injected UTC clock.
- `GET /api/v1/requests` returns the role-scoped page.
- `GET /api/v1/requests/{id}` applies the same scope and returns `404` for inaccessible IDs.
- DTOs include author summary, audience, service, status, description, nullable approver/executor, timestamps, due date, and version.
- Repository queries use entity graphs for data needed by mappers and add a stable ID tie-breaker to pageable sorting.
- Existing `/requests` MVC handlers are removed or isolated from the supported API so they cannot bypass `CurrentUser` or expose broader data.

## Seed accounts and local usability

A new migration replaces `CHANGE_ME` in the six existing local seed users with a valid BCrypt hash for one documented development-only password. The README lists the logins, role of each account, and the shared local password, with an explicit warning that these credentials are not for production.

The migration updates only rows whose hash is still `CHANGE_ME`, so it does not overwrite passwords already changed on an upgraded development database.

## Verification

Automated coverage includes:

- unit tests for mappers, normalization, duplicate handling, password hashing, due-date calculation, and each role's request scope;
- security tests for login success/failure, logout, `/auth/me`, anonymous `401`, wrong-role `403`, method security, and CSRF rejection/acceptance;
- controller tests for validation, status codes, locations, stable errors, pagination limits, and absence of password data;
- repository/integration tests against PostgreSQL for case-insensitive lookup, Flyway migrations, active filtering, entity graphs, and scoped request queries;
- an end-to-end chain: authenticate, read identity/reference data, create a request, verify visibility for each role, log out, and verify the session is rejected.

Release verification runs `./gradlew clean test`. When Docker is available, it also rebuilds the application with Compose on a clean database and performs the end-to-end smoke chain.

## Builder decisions left open

- Exact package normalization can follow the existing tree where moving every class would create noise; new code should use lowercase `dto`, `mapper`, `service`, `repository`, and `controller` packages.
- Old DTOs and tests may be replaced rather than maintained as compatibility aliases because there is no published external client in the repository.
- Testcontainers can be introduced if Docker is available in the execution environment; otherwise PostgreSQL-backed verification is performed through the Compose smoke test and unit/web tests remain part of the default suite.
- The exact shared development password may be generated during implementation, provided it is at least eight characters and documented.

