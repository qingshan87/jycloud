# JYCloud Development Rules

These rules apply to the whole repository. Prefer the existing project style over generic
framework patterns or speculative future extensions.

## Core Principle

- Implement the current business requirement with the smallest clear solution.
- Prefer direct, readable code over layers, factories, generic abstractions, reflection,
  event chains, caches, thread pools, or configuration switches that have no current use.
- Do not add an interface, base class, extension point, or new module merely to make code
  look more "architectural". Add one only when there are multiple implementations today,
  an actual external boundary, or an existing project convention requires it.
- If one concrete implementation satisfies the current requirement, use that class directly.
- Delete dead code and obsolete branches when changing a contract. Do not retain unused
  compatibility layers unless a real external caller requires them.

## Module Boundaries

- `api/*`: cross-service contracts, DTO/VO/entities/constants, HTTP clients and client
  auto-configuration. API modules must not contain database access or business services.
- `service/*`: business rules, persistence, transactions, caches and domain orchestration.
- `web/*`: HTTP controllers, request adaptation and internal service endpoints.
- `gateway`: routing, authentication, request headers and gateway-specific failure responses.
- `tool/*`: genuinely reusable technical capabilities. Do not move domain logic into tools.
- Clients that call the same downstream service share one auto-configuration and one
  `RestClient`; keep the client interfaces separated by business responsibility.

## Implementation Style

- Follow the surrounding Java 21/Spring Boot/MyBatis-Plus style, constructor injection and
  existing response/exception/utility conventions.
- Prefer explicit field mapping when property names differ. Do not assume a generic
  converter will silently map renamed fields.
- Validate each security or business constraint once at the correct boundary. Do not repeat
  equivalent authorization checks in every layer, and do not remove checks that enforce a
  real trust or tenant boundary.
- Authorization and permission failures must fail closed. Auxiliary display data may fall
  back to an empty result, but the fallback behavior and logging must be explicit.
- Business-critical writes remain synchronous and inside the correct transaction.
  Audit-only updates such as `last_used_at` may be asynchronous.
- Use a separate Spring bean for `@Async`; invoking an `@Async` method from the same object
  bypasses the proxy and still executes synchronously.
- Never log passwords, API Keys, encrypted secrets or complete sensitive payloads.
- Keep shared date/time DTO fields explicitly formatted so server serialization and client
  deserialization use the same contract.

## API And Data

- Use `@HttpExchange` clients for cross-service calls and keep paths in shared constants.
- When changing an internal request/response shape or path, update all callers in the same
  change and state which deployable applications must be released together.
- Every controller method protected by `@RequirePermission` must include the required
  permission expression in `@Operation(description = ...)`. Reuse the same constant or
  expression instead of hardcoding the permission string, for example:

  ```java
  @Operation(summary = "条件分页查询MCP API Key", description = PERM_PREFIX + "view")
  @GetMapping("/page")
  @RequirePermission(PERM_PREFIX + "view")
  ```

- Prefer lightweight response VOs over returning full persistence entities across services.
- Preserve tenant isolation unless a requirement explicitly identifies a global lookup.
  Global user lookup must still validate permissions and must not be treated as open access.
- Keep entity annotations, SQL schema defaults and automatic fill behavior consistent.
  In particular, logical-delete sentinel fields must be initialized before insert.

## Testing And Completion

- Add focused tests for the changed behavior, including the main path and important invalid
  or fallback cases.
- Do not build large test infrastructure for a small change. Prefer unit tests, MockMvc,
  `MockRestServiceServer`, or the existing test utilities.
- Compile every affected module before reporting completion. List any required coordinated
  deployment in the final response.
- Public or non-obvious methods should have short Chinese Javadoc explaining responsibility,
  failure semantics, or deployment constraints. Avoid comments that merely repeat the code.
