# Service Desk REST-first MVP Design

## Intent

Bring the existing учебный Service Desk to a demonstrable MVP in which a user can authenticate, the application enforces all five existing roles, administrators can maintain the reference data needed for work, and users can create and read requests within their permitted scope.

The repository documentation and the copy-ready listings in `Docs/Code` are the product source of truth. The implementation should correct the current permissive security configuration and complete the existing modules instead of introducing a new architecture.

## Goals

- Provide working database-backed authentication through Spring Security session/form login.
- Enforce authorization both at the HTTP boundary and in services through method security.
- Support the existing roles: `TEACHER`, `DEPARTMENT_HEAD`, `DEPARTMENT_STAFF`, `DUTY_OFFICER`, and `ADMIN`.
- Provide a stable `/api/v1` JSON API with validation, pagination, DTOs, and consistent errors.
- Provide a complete server-rendered Thymeleaf interface for the same MVP capabilities, sharing services and authorization with the REST API.
- Keep every page in one responsive visual system derived from the existing request-details page.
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
- OpenAPI generation, CI, metrics, and production deployment hardening beyond what is needed to run the MVP reliably.

The existing workflow, notification, and dashboard interfaces may remain as unused placeholders.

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
- The supported human interface is server-rendered Thymeleaf. MVC controllers call the same application services as REST controllers and never duplicate role or scope rules.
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
- The application must always retain at least one `ADMIN`. Demoting the last administrator, including self-demotion, returns a stable `409` conflict.
- Existing `PATCH` user, catalog, and audience endpoints accept a complete editable representation rather than JSON Merge Patch. Required fields must be present; nullable fields may be sent as `null` to clear them. This limitation is documented in the API and reflected by the MVC forms.

## Approaches considered

### 1. Pure REST-first completion

Implement the target modules and security around `/api/v1`, using the repository's reference implementation as a starting point and filling its documented production gaps. This gives a coherent backend contract and alignment with `Docs/09-rest-api.md`.

Tradeoff: it is simple to test with MockMvc/Postman but does not meet the clarified requirement for a coherent site.

### 2. MVC-first repair

Keep `/requests` and Thymeleaf as the primary product surface and add role checks around the current forms.

Tradeoff: this is initially smaller, but it preserves client-supplied author IDs and entity-oriented service boundaries unless the same backend refactor is also performed. It diverges from the documented target API and leaves administration incomplete.

### 3. Hybrid REST and Thymeleaf release — selected after scope clarification

Complete the REST API while adapting and extending the existing pages over the same services, using the request-details page as the visual reference.

Tradeoff: maintaining both controller surfaces adds web tests, but no business behavior is duplicated. This is larger than a pure REST MVP, but the user explicitly requires a coherent site and the existing pages provide a useful starting point.

## Architecture

The application remains a modular Spring Boot monolith. Each in-scope domain exposes DTO-based service interfaces plus REST and MVC controllers. Controllers validate transport input and delegate; services own transactions, lookups, business checks, and role-aware scope; repositories own database queries and eager-fetch plans needed for mapping.

Cross-cutting web behavior lives in `common`: `ApiError`, `PageResponse`, domain exceptions, pagination validation, and `ApiExceptionHandler`. Security exposes an `AuthenticatedUser` principal and a small `CurrentUser` interface so business services do not read raw request parameters or depend directly on `SecurityContextHolder`.

No domain event is required for request creation because notifications are excluded. A `Clock` bean is used for deterministic due-date calculation.

Thymeleaf uses reusable fragments for the top bar, role-aware navigation, flash messages, form fields, status badges, pagination, and the page footer. A single `app.css` owns layout and components; page CSS is added only where a genuinely page-specific structure is needed. This replaces copied headers and inline styles in the existing templates.

## Interface design system

The existing request-details page is the visual reference, not an immutable implementation. Its indigo identity, cool gray canvas, white work surfaces, compact top bar, clear status colors, and two-column detail layout are retained. The generic parts are refined: fewer nested cards, quieter shadows, consistent controls, and buttons whose shape reflects hierarchy rather than using pills everywhere.

### Tokens

- Canvas `#F4F5F9`: application background.
- Surface `#FFFFFF`: navigation, tables, forms, and primary content panels.
- Ink `#111827`: primary text and headings.
- Muted `#6B7280`: metadata and secondary labels.
- MIIT indigo `#4F46E5`: brand, focus, active navigation, and primary actions.
- Rule `#E5E7EB`: borders and row separation.
- Status colors retain the existing amber, blue, green, red, and gray mappings and always include readable text, not color alone.

Typography uses the existing `Inter`, `Segoe UI`, Arial system stack so the site has no runtime font dependency. Headings use a restrained `36/28/22px` scale; body text uses `16px`; metadata uses `13–14px`. Content is left-aligned and prose lines stay under roughly 80 characters.

### Layout

Desktop list and administration pages use a 1200px centered work area with a 64px shared top bar:

```text
+------------------------------------------------------------------+
| logo  Service Desk       Catalog  Requests  Admin  Profile  Exit |
+------------------------------------------------------------------+
| Page title and short context                        Primary action |
| filters/search                                                      |
| +--------------------------------------------------------------+ |
| | table/list with real empty and error states                  | |
| +--------------------------------------------------------------+ |
|                         pagination                               |
+------------------------------------------------------------------+
```

Detail and edit pages use the established main-plus-aside composition:

```text
+------------------------------------------------------------------+
| breadcrumbs                                                       |
| title                                             status          |
| +--------------------------------------+ +---------------------+ |
| | primary information / form          | | context / actions   | |
| | secondary section                   | | related data        | |
| +--------------------------------------+ +---------------------+ |
+------------------------------------------------------------------+
```

Below 860px, navigation wraps into a compact menu row, titles and actions stack, tables gain horizontal scrolling, and the two columns become one. Keyboard focus is always visible, controls have explicit labels, and reduced-motion preferences are respected.

### Pages and navigation

- `/login`: branded login form with validation/failure state and development-account hint only in the local profile.
- `/`: role-aware redirect to `/requests`.
- `/requests`, `/requests/new`, `/requests/{id}`: scoped list, create form, and details.
- `/catalog`: searchable active service catalog for every authenticated user.
- `/profile`: safe current-user profile and role/department information.
- `/profile/password`: self-service password change requiring the current password.
- `/admin/users`, create/edit/password pages: administrator-only account management.
- `/admin/catalog`, create/edit pages: administrator-only catalog management and deactivation.
- `/admin/audiences`, create/edit pages: administrator-only audience management and deactivation.

The top navigation shows Catalog, Requests, and Profile for all authenticated users, adds Administration for `ADMIN`, and posts logout through a CSRF-protected form. Hidden links are a usability measure only; server authorization remains authoritative.

### Design self-review

The source page resembles a generic rounded-card application. To keep faith with the reference without multiplying that default, the implementation reserves elevated cards for grouped detail/context, uses flatter bordered surfaces for tables and forms, and uses the indigo service icon/brand block as the single strong visual motif. Decorative gradients, animation sequences, icon libraries, and unnecessary dashboard-like statistics are excluded.

## Authentication and authorization

### Authentication contract

- `GET /login` serves the custom Thymeleaf login page in the shared design.
- `POST /login` authenticates a database user and creates an HTTP session. Browser form success redirects to `/requests`; failed browser login redirects to `/login?error`. API access continues to receive JSON `401` from protected `/api/**` resources.
- `POST /logout` invalidates the session. Browser logout redirects to `/login?logout`; API authentication failures remain JSON.
- `GET /api/v1/auth/me` returns the authenticated user's ID, login, role, and nullable department ID, never credentials.
- `GET /api/v1/auth/csrf` materializes and returns the current CSRF token for API clients; the same token is also available through the configured `XSRF-TOKEN` cookie.
- Anonymous API access returns JSON `401`; authenticated access outside role/scope returns JSON `403` unless revealing object existence would leak data, in which case request reads return `404`.
- CSRF uses `CookieCsrfTokenRepository`; all state-changing session requests require the token.
- Method security is enabled. Administrative mutations are protected at service level in addition to URL/controller rules.
- HTTP Basic authentication is not enabled; the supported contract is the form-login session and CSRF token.
- On every authenticated request, the application reloads the principal by database ID and replaces the session authentication when the login, role, or department changed. A changed password hash or deleted current user invalidates that session and produces `401`, requiring a fresh login.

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
- Reject a role update that would leave the system without an administrator.
- Separate password commands: an administrator may reset any user's password without the old value; a user may change only their own password and must provide the current password. Both paths invalidate the affected user's other authenticated sessions through the next-request principal refresh.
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
- `GET /api/v1/requests/{id}/history` returns read-only status history under the same visibility rule. Request creation writes the initial `null -> PENDING_HEAD` entry in the same transaction.
- DTOs include author summary, audience, service, status, description, nullable approver/executor, timestamps, due date, and version.
- Repository queries use entity graphs for data needed by mappers and add a stable ID tie-breaker to pageable sorting.
- Existing `/requests` MVC handlers are removed or isolated from the supported API so they cannot bypass `CurrentUser` or expose broader data.
- Replacement MVC handlers use `/requests`, never accept an author ID, and delegate to the same create/read/scope service methods as REST.

## Seed accounts and local usability

A new migration replaces `CHANGE_ME` in the six existing local seed users with a valid BCrypt hash for one documented development-only password. The README lists the logins, role of each account, and the shared local password, with an explicit warning that these credentials are not for production.

The migration updates only rows whose hash is still `CHANGE_ME`, so it does not overwrite passwords already changed on an upgraded development database.

## Verification

Automated coverage includes:

- unit tests for mappers, normalization, duplicate handling, password hashing, due-date calculation, and each role's request scope;
- service tests for the last-admin invariant, current-password verification, admin password reset, and atomic initial history creation;
- security tests for login success/failure, logout, `/auth/me`, anonymous `401`, wrong-role `403`, method security, and CSRF rejection/acceptance;
- controller tests for validation, status codes, locations, stable errors, pagination limits, and absence of password data;
- MVC tests for the custom login page, shared role-aware navigation, every listed page, form validation/CSRF, admin-only pages, redirects, flash messages, empty states, and mobile-safe markup hooks;
- repository/integration tests against PostgreSQL for case-insensitive lookup, Flyway migrations, active filtering, entity graphs, and scoped request queries;
- an end-to-end chain: authenticate, read identity/reference data, create a request, verify visibility for each role, log out, and verify the session is rejected.

Release verification runs `./gradlew clean test`. When Docker is available, it also rebuilds the application with Compose on a clean database and performs the end-to-end smoke chain.

## Builder decisions left open

- Exact package normalization can follow the existing tree where moving every class would create noise; new code should use lowercase `dto`, `mapper`, `service`, `repository`, and `controller` packages.
- Old DTOs and tests may be replaced rather than maintained as compatibility aliases because there is no published external client in the repository.
- Testcontainers can be introduced if Docker is available in the execution environment; otherwise PostgreSQL-backed verification is performed through the Compose smoke test and unit/web tests remain part of the default suite.
- The exact shared development password may be generated during implementation, provided it is at least eight characters and documented.

