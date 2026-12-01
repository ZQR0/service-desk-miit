# Service Desk MVP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver a secure, role-aware Service Desk MVP with a complete `/api/v1` contract and a unified Thymeleaf site for users, reference data, and request creation/read flows.

**Architecture:** Keep the modular Spring Boot monolith and replace entity-facing contracts with DTO-backed services. REST and MVC controllers share the same transactional services; Spring Security supplies the current database identity, and all request visibility is enforced in the request service. A shared Thymeleaf shell and one CSS design system extend the existing request-details visual language across the site.

**Tech Stack:** Java 21, Spring Boot 3.5.7, Spring MVC, Spring Data JPA, Spring Security, Thymeleaf, Jakarta Validation, Flyway, PostgreSQL, Gradle, JUnit 5, Mockito, MockMvc.

**Spec:** `Docs/superpowers/specs/2026-12-01-rest-first-mvp-design.md`

## Global Constraints

- Do not implement Dashboard, Workflow actions, Notifications, or Checklists.
- Keep role names exactly `TEACHER`, `DEPARTMENT_HEAD`, `DEPARTMENT_STAFF`, `DUTY_OFFICER`, and `ADMIN`.
- Keep request status names exactly as seeded by `V1__init.sql`; new requests start as `PENDING_HEAD`.
- Do not edit Flyway migrations `V1` through `V4`; add `V5__mvp_reference_data.sql`.
- Session/form login and CSRF are mandatory; HTTP Basic and JWT are out of scope.
- REST controllers and MVC controllers return/use DTOs and call shared services; neither serializes JPA entities.
- `TEACHER`, `DEPARTMENT_HEAD`, and `DEPARTMENT_STAFF` require a department; `DUTY_OFFICER` and `ADMIN` may omit it.
- Preserve at least one administrator.
- Pageable inputs use page `0`, size `20` by default, size `1..100`, whitelisted sorts, and an ID tie-breaker.
- All pages use the tokens, layout, responsive behavior, and accessibility requirements in the spec.
- The development password for seeded users is `ServiceDesk2026!`; its BCrypt hash is stored only in migration `V5` and README documentation clearly marks it local-only.

## Review Focus

- An authenticated session whose role/department changed must use the new authorization on its next request; Task 3 adds filter tests for both promotion and demotion.
- A changed password or deleted current user must invalidate an old session; Task 3 adds API and browser-path filter tests.
- A request ID outside the caller's role scope must look absent (`404`), not forbidden; Task 6 adds tests for every role.
- A non-admin must never reveal inactive catalog/audience entries by setting a query flag; Tasks 4 and 5 add service and controller tests.
- The sole administrator cannot be demoted, including self-demotion; Task 2 adds an invariant test and a `409` web/API assertion.

---

## File Structure

- `common/*`: stable API errors, exceptions, page responses, pageable validation, and REST/MVC exception handling.
- `users/*`: entities/repositories plus DTOs, mapper, service, REST controller, MVC controller, and reference endpoints.
- `security/*`: database principal, current-user abstraction, session refresh, handlers, config, and auth/profile endpoints.
- `catalog/*`: active catalog CRUD/search with REST and MVC adapters.
- `requests/*`: audience CRUD/search and request create/read/history with REST and MVC adapters.
- `templates/fragments/*` and `static/css/app.css`: shared visual system; domain templates contain only page structure.
- `V5__mvp_reference_data.sql`: active flags and usable local password hashes.

### Task 1: Common API, pagination policy, and MVP migration

**Files:**
- Create: `src/main/java/ru/miit/servicedesk/common/ApiError.java`
- Create: `src/main/java/ru/miit/servicedesk/common/PageResponse.java`
- Create: `src/main/java/ru/miit/servicedesk/common/NotFoundException.java`
- Create: `src/main/java/ru/miit/servicedesk/common/ConflictException.java`
- Create: `src/main/java/ru/miit/servicedesk/common/BusinessRuleException.java`
- Create: `src/main/java/ru/miit/servicedesk/common/InvalidRequestException.java`
- Create: `src/main/java/ru/miit/servicedesk/common/PageablePolicy.java`
- Create: `src/main/java/ru/miit/servicedesk/common/ApiExceptionHandler.java`
- Create: `src/main/resources/db/migration/V5__mvp_reference_data.sql`
- Modify: `build.gradle`
- Test: `src/test/java/ru/miit/servicedesk/common/PageablePolicyTest.java`
- Test: `src/test/java/ru/miit/servicedesk/common/ApiExceptionHandlerTest.java`

**Interfaces:**
- Produces: `PageResponse.from(Page<S>, Function<S,T>)`.
- Produces: `Pageable PageablePolicy.normalize(Pageable requested, Set<String> allowedSorts)`; rejects invalid page/size/sort and appends ascending `id` when absent.
- Produces: stable `ApiError(code, message, fieldErrors, timestamp)` mappings for validation, malformed input, not found, conflict, access denied, and generic failures.
- Produces: schema columns `service_catalog.active` and `audience.active`, both `NOT NULL DEFAULT true`, plus BCrypt seed hashes updated only where `password_hash = 'CHANGE_ME'`.

- [ ] **Step 1: Add failing common-contract tests**

Assert page defaults/limits, sort whitelisting and ID tie-breaking, plus `400/404/409/500` JSON shapes without leaking exception details.

- [ ] **Step 2: Run the focused tests and verify failure**

Run: `./gradlew test --tests 'ru.miit.servicedesk.common.*'`

Expected: compilation/test failures because common classes do not exist.

- [ ] **Step 3: Implement the common types and exception advice**

Keep the generic `500` message fixed and log the exception server-side. Add `spring-security-test` under `testImplementation` for later web tests.

- [ ] **Step 4: Add migration `V5` and validate its exact SQL contract**

Use the BCrypt hash for `ServiceDesk2026!`; never place the raw password in application configuration.

- [ ] **Step 5: Run focused tests and migration syntax checks**

Run: `./gradlew test --tests 'ru.miit.servicedesk.common.*'`

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add build.gradle src/main/java/ru/miit/servicedesk/common src/main/resources/db/migration/V5__mvp_reference_data.sql src/test/java/ru/miit/servicedesk/common
git commit -m "feat: add common MVP web contracts"
```

### Task 2: Users, roles, departments, and password rules

**Files:**
- Delete: `src/main/java/ru/miit/servicedesk/users/repository/AppUserRepository.java`
- Replace: `src/main/java/ru/miit/servicedesk/users/UserService.java`
- Create: `src/main/java/ru/miit/servicedesk/users/UserRepository.java`
- Create: `src/main/java/ru/miit/servicedesk/users/RoleName.java`
- Create: `src/main/java/ru/miit/servicedesk/users/UserMapper.java`
- Create: `src/main/java/ru/miit/servicedesk/users/UserServiceImpl.java`
- Create: `src/main/java/ru/miit/servicedesk/users/dto/CreateUserRequest.java`
- Create: `src/main/java/ru/miit/servicedesk/users/dto/UpdateUserRequest.java`
- Create: `src/main/java/ru/miit/servicedesk/users/dto/AdminResetPasswordRequest.java`
- Create: `src/main/java/ru/miit/servicedesk/users/dto/ChangeOwnPasswordRequest.java`
- Create: `src/main/java/ru/miit/servicedesk/users/dto/UserDto.java`
- Create: `src/main/java/ru/miit/servicedesk/users/dto/UserSummaryDto.java`
- Create: `src/main/java/ru/miit/servicedesk/users/dto/ReferenceDto.java`
- Modify: `src/main/java/ru/miit/servicedesk/users/RoleRepository.java`
- Modify: `src/main/java/ru/miit/servicedesk/users/DepartmentRepository.java`
- Test: `src/test/java/ru/miit/servicedesk/users/UserServiceImplTest.java`
- Test: `src/test/java/ru/miit/servicedesk/users/UserMapperTest.java`
- Test: `src/test/java/ru/miit/servicedesk/users/RoleNameTest.java`

**Interfaces:**
- `UserDto create(CreateUserRequest request)`.
- `UserDto getById(Long id)` and `UserDto getCurrent(Long currentUserId)`.
- `Page<UserDto> find(String query, Short roleId, Long departmentId, Pageable pageable)`.
- `UserDto update(Long id, UpdateUserRequest request)` using a complete editable payload.
- `void adminResetPassword(Long id, AdminResetPasswordRequest request)`.
- `void changeOwnPassword(Long currentUserId, ChangeOwnPasswordRequest request)` requiring `currentPassword` and `newPassword`.
- `List<ReferenceDto> listRoles()` and `List<ReferenceDto> listDepartments()`.
- Repository produces case-insensitive login lookup, detailed-by-ID lookup, filtered pages, and `countByRole_NameRole(String role)`.

- [ ] **Step 1: Replace mapper tests and add failing service tests**

Cover trim/normalization, BCrypt encoding, duplicate login, missing references, required department by role, optional department for admin/duty officer, current-password mismatch, admin reset, and last-admin demotion.

- [ ] **Step 2: Run user tests and verify failure**

Run: `./gradlew test --tests 'ru.miit.servicedesk.users.*'`

- [ ] **Step 3: Implement repository, enum, DTOs, mapper, and service**

Use a case-insensitive query specification for login/name/last name; never map `passwordHash` or entity collections.

- [ ] **Step 4: Run user tests**

Expected: PASS.

- [ ] **Step 5: Search for obsolete entity-facing contracts**

Run: `rg 'AppUserRepository|UserEntity find|List<UserEntity>' src/main/java`

Expected: no public service/controller contract matches.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/ru/miit/servicedesk/users src/test/java/ru/miit/servicedesk/users
git commit -m "feat: implement secure user management"
```

### Task 3: Session authentication, current identity, and live role refresh

**Files:**
- Replace: `src/main/java/ru/miit/servicedesk/security/SecurityConfig.java`
- Replace: `src/main/java/ru/miit/servicedesk/security/service/DatabaseUserDetailsService.java`
- Delete: `src/main/java/ru/miit/servicedesk/security/dto/DefaultUserDetails.java`
- Create: `src/main/java/ru/miit/servicedesk/security/AuthenticatedUser.java`
- Create: `src/main/java/ru/miit/servicedesk/security/CurrentUser.java`
- Create: `src/main/java/ru/miit/servicedesk/security/SecurityCurrentUser.java`
- Create: `src/main/java/ru/miit/servicedesk/security/PrincipalRefreshFilter.java`
- Create: `src/main/java/ru/miit/servicedesk/security/JsonAuthenticationEntryPoint.java`
- Create: `src/main/java/ru/miit/servicedesk/security/JsonAccessDeniedHandler.java`
- Create: `src/main/java/ru/miit/servicedesk/security/AuthRestController.java`
- Create: `src/main/java/ru/miit/servicedesk/security/LoginPageController.java`
- Create: `src/main/java/ru/miit/servicedesk/users/UserRestController.java`
- Create: `src/main/java/ru/miit/servicedesk/users/ReferenceRestController.java`
- Modify: `src/main/java/ru/miit/servicedesk/ServiceDeskApplication.java`
- Test: `src/test/java/ru/miit/servicedesk/security/DatabaseUserDetailsServiceTest.java`
- Test: `src/test/java/ru/miit/servicedesk/security/PrincipalRefreshFilterTest.java`
- Test: `src/test/java/ru/miit/servicedesk/security/SecurityConfigWebTest.java`

**Interfaces:**
- `AuthenticatedUser(Long id, String username, String password, String role, Long departmentId)` implements `UserDetails` with `ROLE_` authority prefix.
- `CurrentUser`: `id()`, `login()`, `role()`, `departmentId()`.
- `GET /api/v1/auth/me` returns ID/login/role/department; `GET /api/v1/auth/csrf` returns header name, parameter name, and token.
- Admin REST endpoints: `GET/POST /api/v1/users`, `GET/PATCH /api/v1/users/{id}`, `PUT /api/v1/users/{id}/password`; authenticated endpoints: `GET /api/v1/users/me`, `PUT /api/v1/users/me/password`, `GET /api/v1/roles`, `GET /api/v1/departments`.
- `Clock` bean returns `Clock.systemUTC()`.

- [ ] **Step 1: Add failing authentication/principal tests**

Cover case-insensitive trimmed login, exact authority naming, anonymous `401` JSON on `/api/**`, browser redirect to `/login`, CSRF enforcement, login redirect, logout redirect, method security, next-request role refresh, password-change invalidation, deleted-user invalidation, admin-only user mutation, and safe self/reference responses.

- [ ] **Step 2: Run focused security tests and verify failure**

Run: `./gradlew test --tests 'ru.miit.servicedesk.security.*'`

- [ ] **Step 3: Implement principal, identity service, JSON handlers, and refresh filter**

Refresh by database ID once per authenticated request. Replace the authentication for login/role/department changes; clear context and invalidate the session for password/deletion changes. Return JSON for `/api/**` and redirect browser requests. Add the user/reference REST adapters only after `CurrentUser` exists; pass its ID into the Task 2 service for self operations.

- [ ] **Step 4: Implement the filter chain and auth endpoints**

Permit `/login`, `/error`, `/css/**`, and `/js/**`; require authentication elsewhere; use `CookieCsrfTokenRepository.withHttpOnlyFalse()`; enable method security; do not enable HTTP Basic.

- [ ] **Step 5: Run security tests**

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/ru/miit/servicedesk/security src/main/java/ru/miit/servicedesk/ServiceDeskApplication.java src/test/java/ru/miit/servicedesk/security
git commit -m "feat: enforce session authentication and roles"
```

### Task 4: Catalog service and REST contract

**Files:**
- Replace/move: `src/main/java/ru/miit/servicedesk/catalog/**`
- Create: `src/main/java/ru/miit/servicedesk/catalog/dto/CatalogItemRequest.java`
- Create: `src/main/java/ru/miit/servicedesk/catalog/dto/CatalogItemDto.java`
- Create: `src/main/java/ru/miit/servicedesk/catalog/controller/CatalogRestController.java`
- Test: `src/test/java/ru/miit/servicedesk/catalog/CatalogServiceImplTest.java`
- Test: `src/test/java/ru/miit/servicedesk/catalog/CatalogRestControllerTest.java`

**Interfaces:**
- `Page<CatalogItemDto> find(String query, boolean includeInactive, Pageable pageable)`; non-admin callers are forced to active-only.
- `CatalogItemDto getById(Long id)`; regular reads return only active items.
- Admin-only `create`, complete-payload `update`, and `deactivate`.
- REST: `GET/POST /api/v1/catalog`, `GET/PATCH/DELETE /api/v1/catalog/{id}`.

- [ ] **Step 1: Add failing service/controller tests**

Cover active filtering, non-admin `includeInactive=true`, duplicate names, validation, `201 Location`, `403`, CSRF, update, and idempotent soft deactivation.

- [ ] **Step 2: Run catalog tests and verify failure**

Run: `./gradlew test --tests 'ru.miit.servicedesk.catalog.*'`

- [ ] **Step 3: Implement active entity mapping, repository, DTO mapper, service, and REST controller**

- [ ] **Step 4: Run catalog tests**

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/miit/servicedesk/catalog src/test/java/ru/miit/servicedesk/catalog
git commit -m "feat: complete service catalog API"
```

### Task 5: Audience service and REST contract

**Files:**
- Modify: `src/main/java/ru/miit/servicedesk/requests/entity/AudienceEntity.java`
- Replace: `src/main/java/ru/miit/servicedesk/requests/repository/AudienceRepository.java`
- Replace: `src/main/java/ru/miit/servicedesk/requests/service/AudienceService.java`
- Replace: `src/main/java/ru/miit/servicedesk/requests/service/AudienceServiceImpl.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/dto/AudienceRequest.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/dto/AudienceDto.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/controller/AudienceRestController.java`
- Test: `src/test/java/ru/miit/servicedesk/requests/service/AudienceServiceImplTest.java`
- Test: `src/test/java/ru/miit/servicedesk/requests/controller/AudienceRestControllerTest.java`

**Interfaces:**
- `Page<AudienceDto> find(String query, boolean includeInactive, Pageable pageable)` with the same admin-only inactive rule as catalog.
- Admin-only `create`, complete-payload `update`, and `deactivate`.
- REST: `GET/POST /api/v1/audiences`, `GET/PATCH/DELETE /api/v1/audiences/{id}`.

- [ ] **Step 1: Add failing audience service/controller tests**

- [ ] **Step 2: Run focused tests and verify failure**

Run: `./gradlew test --tests '*Audience*'`

- [ ] **Step 3: Implement audience DTO/repository/service/controller**

- [ ] **Step 4: Run focused tests**

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/miit/servicedesk/requests src/test/java/ru/miit/servicedesk/requests
git commit -m "feat: add audience administration API"
```

### Task 6: Role-scoped requests and read-only history

**Files:**
- Replace: `src/main/java/ru/miit/servicedesk/requests/service/RequestService.java`
- Replace: `src/main/java/ru/miit/servicedesk/requests/service/RequestServiceImpl.java`
- Replace: `src/main/java/ru/miit/servicedesk/requests/repository/RequestRepository.java`
- Modify: `src/main/java/ru/miit/servicedesk/requests/entity/RequestEntity.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/entity/RequestStatusHistoryEntity.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/repository/RequestStatusHistoryRepository.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/dto/CreateRequestRequest.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/dto/RequestDto.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/dto/RequestHistoryDto.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/RequestMapper.java`
- Replace: `src/main/java/ru/miit/servicedesk/requests/controller/RequestController.java`
- Test: `src/test/java/ru/miit/servicedesk/requests/service/RequestServiceImplTest.java`
- Test: `src/test/java/ru/miit/servicedesk/requests/controller/RequestRestControllerTest.java`

**Interfaces:**
- `RequestDto create(CreateRequestRequest request)` derives author from `CurrentUser`, checks active audience/service, snapshots deadline, and inserts initial history atomically.
- `RequestDto getById(Long id)`, `Page<RequestDto> findVisible(Pageable pageable)`, and `List<RequestHistoryDto> getHistory(Long id)` all enforce the same role scope.
- REST: `GET/POST /api/v1/requests`, `GET /api/v1/requests/{id}`, `GET /api/v1/requests/{id}/history`.

- [ ] **Step 1: Replace legacy tests with failing DTO/service tests**

Cover current-user authorship, fixed clock due date, inactive references, initial status/history, transactional save order, and list/detail/history scope for all five roles. Every inaccessible detail/history assertion expects not found.

- [ ] **Step 2: Run request service tests and verify failure**

Run: `./gradlew test --tests 'ru.miit.servicedesk.requests.service.RequestServiceImplTest'`

- [ ] **Step 3: Implement entities, repositories, DTOs, mapper, and service**

Entity graphs must include `author.department`; nullable approver/executor mapping must not dereference null.

- [ ] **Step 4: Add failing REST controller tests, then implement the REST controller**

Cover `201 Location`, absence of author/status fields in input, validation, pagination, CSRF, anonymous access, and response contract.

- [ ] **Step 5: Run all request tests**

Run: `./gradlew test --tests 'ru.miit.servicedesk.requests.*'`

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/ru/miit/servicedesk/requests src/test/java/ru/miit/servicedesk/requests
git commit -m "feat: add role-scoped request API"
```

### Task 7: Shared Thymeleaf shell, login, profile, and catalog pages

**Files:**
- Create: `src/main/resources/templates/fragments/layout.html`
- Create: `src/main/resources/templates/fragments/components.html`
- Create: `src/main/resources/templates/login.html`
- Create: `src/main/resources/templates/error/403.html`
- Create: `src/main/resources/templates/error/404.html`
- Create: `src/main/resources/templates/error/500.html`
- Create: `src/main/resources/templates/profile/view.html`
- Create: `src/main/resources/templates/profile/password.html`
- Create: `src/main/resources/templates/catalog/list.html`
- Create: `src/main/resources/static/css/app.css`
- Create: `src/main/resources/messages.properties`
- Create: `src/main/java/ru/miit/servicedesk/web/HomeController.java`
- Create: `src/main/java/ru/miit/servicedesk/web/ProfilePageController.java`
- Create: `src/main/java/ru/miit/servicedesk/catalog/controller/CatalogPageController.java`
- Test: `src/test/java/ru/miit/servicedesk/web/CorePagesWebTest.java`

**Interfaces:**
- Fragments accept active navigation key and render Catalog, Requests, Profile, optional Admin, and CSRF-protected logout.
- Browser routes: `/login`, `/`, `/profile`, `/profile/password`, `/catalog`.

- [ ] **Step 1: Add failing MockMvc view tests**

Assert correct template/model, role-aware Admin link, CSRF logout field, login error/logout states, profile password validation, catalog query preservation, and status text localization.

- [ ] **Step 2: Run core page tests and verify failure**

Run: `./gradlew test --tests 'ru.miit.servicedesk.web.*' --tests '*CatalogPage*'`

- [ ] **Step 3: Implement the shared fragments and design tokens**

Use the exact palette and layout from the spec, visible focus, responsive nav/table rules, no external font/icon dependency, and no inline style attributes.

- [ ] **Step 4: Implement page controllers and templates**

Profile password errors stay on the form; success redirects with a flash message and the next request requires re-login because the password hash changed.

- [ ] **Step 5: Run core page tests**

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/ru/miit/servicedesk/web src/main/java/ru/miit/servicedesk/catalog/controller src/main/resources/templates src/main/resources/static/css src/main/resources/messages.properties src/test/java/ru/miit/servicedesk/web
git commit -m "feat: add unified Service Desk page shell"
```

### Task 8: Request pages in the shared design

**Files:**
- Replace: `src/main/resources/templates/requests/list.html`
- Replace: `src/main/resources/templates/requests/form.html`
- Replace: `src/main/resources/templates/requests/details.html`
- Delete: `src/main/resources/static/css/request-details.css`
- Create: `src/main/java/ru/miit/servicedesk/requests/controller/RequestPageController.java`
- Test: `src/test/java/ru/miit/servicedesk/requests/controller/RequestPageControllerTest.java`

**Interfaces:**
- `GET /requests`, `GET /requests/new`, `POST /requests`, `GET /requests/{id}`.
- The create form contains only audience, service, and description; author never appears as a field or query parameter.

- [ ] **Step 1: Add failing request-page tests**

Assert scoped list model, role-neutral create form, active references only, CSRF, validation redisplay, successful redirect, inaccessible detail `404`, history model, and shared layout fragments.

- [ ] **Step 2: Run request page tests and verify failure**

Run: `./gradlew test --tests '*RequestPageControllerTest'`

- [ ] **Step 3: Implement the MVC controller and templates**

Retain the reference page's service block, status badges, two-column details, participants, and timeline, but remove actions for excluded workflow transitions.

- [ ] **Step 4: Run request page tests**

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/miit/servicedesk/requests/controller src/main/resources/templates/requests src/main/resources/static/css src/test/java/ru/miit/servicedesk/requests/controller
git commit -m "feat: rebuild request pages with current-user scope"
```

### Task 9: Administrator pages for users, catalog, and audiences

**Files:**
- Create: `src/main/java/ru/miit/servicedesk/users/UserPageController.java`
- Create: `src/main/java/ru/miit/servicedesk/catalog/controller/AdminCatalogPageController.java`
- Create: `src/main/java/ru/miit/servicedesk/requests/controller/AdminAudiencePageController.java`
- Create: `src/main/resources/templates/admin/index.html`
- Create: `src/main/resources/templates/admin/users/list.html`
- Create: `src/main/resources/templates/admin/users/form.html`
- Create: `src/main/resources/templates/admin/users/password.html`
- Create: `src/main/resources/templates/admin/catalog/list.html`
- Create: `src/main/resources/templates/admin/catalog/form.html`
- Create: `src/main/resources/templates/admin/audiences/list.html`
- Create: `src/main/resources/templates/admin/audiences/form.html`
- Test: `src/test/java/ru/miit/servicedesk/web/AdminPagesWebTest.java`

**Interfaces:**
- Browser routes under `/admin/**`, all protected by `hasRole('ADMIN')` at controller and service boundaries.
- Form POST handlers map validated form objects to the same create/update/deactivate/password commands used by REST.

- [ ] **Step 1: Add failing admin-page authorization and form tests**

Cover anonymous redirect, all four non-admin roles receiving `403`, admin success, validation redisplay, duplicate conflicts, last-admin conflict, deactivation, password reset, and CSRF.

- [ ] **Step 2: Run admin page tests and verify failure**

Run: `./gradlew test --tests 'ru.miit.servicedesk.web.AdminPagesWebTest'`

- [ ] **Step 3: Implement controllers and shared-design templates**

List screens use the flat table/search pattern; forms use the main-plus-aside pattern. Deactivation and password reset are explicit POST forms, never GET links.

- [ ] **Step 4: Run admin page tests**

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/miit/servicedesk/users src/main/java/ru/miit/servicedesk/catalog/controller src/main/java/ru/miit/servicedesk/requests/controller src/main/resources/templates/admin src/test/java/ru/miit/servicedesk/web
git commit -m "feat: add role-protected administration pages"
```

### Task 10: End-to-end cleanup, documentation, and release verification

**Files:**
- Modify: `README.md`
- Modify: `Docs/09-rest-api.md`
- Modify: `src/main/resources/application-local.yml`
- Modify: `src/main/resources/application-docker.yml`
- Delete: obsolete DTO/mapper/template placeholder files proven unused by `rg`
- Test: `src/test/java/ru/miit/servicedesk/MvpApplicationTest.java`

**Interfaces:**
- README documents browser routes, role accounts, local password, login/CSRF API flow, profile selection, and excluded modules.
- Acceptance test proves login -> identity -> catalog/audience -> create request -> scoped read -> logout.

- [ ] **Step 1: Add the failing MVP application test**

Use MockMvc with real security wiring and mocked/persisted application dependencies as appropriate; assert all major route contracts and no password fields in responses.

- [ ] **Step 2: Remove obsolete code and update documentation**

Run `rg` before every deletion; preserve placeholder interfaces for excluded modules if they compile and do not expose endpoints.

- [ ] **Step 3: Run the complete clean test suite**

Run: `./gradlew clean test`

Expected: `BUILD SUCCESSFUL`, no skipped security tests, no test failure.

- [ ] **Step 4: Verify source hygiene**

Run: `rg 'permitAll\(\).*anyRequest|csrf\(csrf -> csrf.disable|authorId' src/main/java src/main/resources/templates`

Expected: no permissive security chain, no disabled CSRF, and no request-author input in supported controllers/templates.

Run: `git diff --check`

Expected: no whitespace errors.

- [ ] **Step 5: Build and smoke-test with Docker Compose when Docker is available**

Run: `docker compose build app` followed by `docker compose up -d postgres redis app`, then verify login and the browser/API acceptance chain against a clean database. Do not remove an existing volume without explicit user approval; use a separate Compose project name for the clean smoke environment.

- [ ] **Step 6: Visually inspect representative pages**

Capture desktop and narrow screenshots for login, request list, request detail, catalog, profile, and one admin form. Fix overflow, inconsistent header/navigation, inaccessible contrast/focus, or accidental inline styling before completion.

- [ ] **Step 7: Commit**

```bash
git add README.md Docs/09-rest-api.md src/main src/test
git commit -m "docs: finalize Service Desk MVP"
```

