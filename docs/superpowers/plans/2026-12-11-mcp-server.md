# MCP Server Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** An MCP endpoint `/mcp` inside Finanzminister that lets Claude Desktop/Code read all finance data and link refunds / categorize transactions as the logged-in user.

**Architecture:** quarkiverse `quarkus-mcp-server-http` in the app; package `de.schwabe.finanzminister.mcp` holds CDI tool classes that delegate to existing services; a Vert.x route guard on `/mcp` adds the kill switch and the cross-origin check; HTTP Basic auth already covers `/*`.

**Tech Stack:** Quarkus 4.0.1, Java 21, `io.quarkiverse.mcp:quarkus-mcp-server-http:3.0.0.Alpha1`, `quarkus-mcp-server-test` (McpAssured), PostgreSQL/MySQL.

**Spec:** `docs/superpowers/specs/2026-12-11-mcp-server-design.md`

## Global Constraints

- Extension version exactly `3.0.0.Alpha1` (only release for Quarkus 4.0.1); property `quarkiverse-mcp.version` in `pom.xml`.
- Endpoint root path `/mcp` (`quarkus.mcp.server.http.root-path=/mcp`, the default).
- Kill switch `finanzminister.mcp.enabled`, default `true`; when `false`, `/mcp` answers 404.
- Java style per CLAUDE.md: no `var`, `this.`, Optional/monadic, constructor injection, `final` everywhere, English comments.
- Read tools carry `@Tool.Annotations(readOnlyHint = true)`; write tools `readOnlyHint = false`, `destructiveHint` true only for `removeRefundLink`.
- Tools return existing DTO records (no new response shapes unless named here); dates `YYYY-MM-DD`, months `YYYY-MM`.
- `ApplicationException` subclasses become tool errors via `@WrapBusinessError(ApplicationException.class)` on every tool class; message = `ErrorCode` default message.
- Page size of `searchTransactions` and id lists of write tools capped at 200.
- No schema migration; `openapi.json` must stay unchanged (MCP is not JAX-RS).
- Tests log in as a fresh `TestUser` with real Basic auth; inline `SparkasseCsv` data.

## Review Focus

1. Request to `/mcp` with a browser `Origin` from another site (DNS rebinding / CSRF from a web page) → 403, also when credentials are valid. Test in Task 1.
2. Tool called with ids of another user's transactions or links → tool error "Transaction not found" / "Refund link not found", nothing changed. Tests in Tasks 2 and 3.
3. `categorizeTransactions` with one bad id among good ones → nothing changes (all-or-nothing). Test in Task 2.
4. Malformed month/date argument (`"2026-13"`, `"nov"`) → readable tool error "Invalid date", not a protocol error. Test in Task 4.
5. Setting a TRANSFER category on a refund-linked transaction via `categorizeTransactions` → rejected with `REFUND_LINK_TRANSFER`, link unchanged (it would net one side away). Test in Task 2.

---

### Task 1: Extension, guard and first read tools (spike gate)

**Files:**
- Modify: `pom.xml` (dependency + test dependency `quarkus-mcp-server-test`, version property)
- Modify: `src/main/resources/application.properties` (`quarkus.mcp.server.server-info.name=Finanzminister`, `finanzminister.mcp.enabled=true`)
- Create: `src/main/java/de/schwabe/finanzminister/mcp/McpGuard.java`
- Create: `src/main/java/de/schwabe/finanzminister/mcp/AccountTools.java`
- Modify: `src/test/java/de/schwabe/finanzminister/testsupport/TestUser.java`
- Test: `src/test/java/de/schwabe/finanzminister/mcp/McpSecurityTest.java`, `.../mcp/AccountToolsTest.java`

**Interfaces:**
- Produces: `TestUser.mcp(): McpAssured.McpStreamableTestClient` (connected client with this user's Basic auth); `TestUser.username()`.
- Produces: tools `listAccounts(): List<AccountDto>`, `listCategories(): List<CategoryDto>`.

- [ ] **Step 1: Write failing tests**
  - `McpSecurityTest.unauthenticatedClientIsRejected`: `McpAssured.newStreamableClient().build()` connecting without auth fails with HTTP 401.
  - `McpSecurityTest.crossSiteOriginIsRejected`: POST `/mcp` via RestAssured with valid Basic auth and header `Origin: https://evil.example` → 403.
  - `McpSecurityTest.sameOriginAndNoOriginPass`: same POST (an `initialize` JSON-RPC body) without `Origin` → not 403; with `Origin: http://localhost:8081` (test port) → not 403.
  - `McpSecurityTest.toolsAreListed`: `tools/list` contains `listAccounts`, `listCategories`.
  - `AccountToolsTest.listsOnlyOwnAccounts`: user A creates "Giro", user B creates "Depot"; A's `listAccounts` returns exactly `["Giro"]`.
  - `AccountToolsTest.listCategoriesContainsKinds`: result contains an entry with `code == "TRANSFERS"` and `kind == "TRANSFER"`.
- [ ] **Step 2: Run** `./mvnw test -Dtest='McpSecurityTest,AccountToolsTest' -Dquarkus.quinoa=false` → FAIL (no extension/tools).
- [ ] **Step 3: Add dependencies and config; implement `McpGuard`** as an `@ApplicationScoped` bean with `void init(@Observes final Router router)` registering `router.route("/mcp*").order(-1000)` handler: 404 if `finanzminister.mcp.enabled` is false; 403 if `Origin` header present and its scheme+host+port differ from the request's own, or `Sec-Fetch-Site == cross-site`; else `next()`.
- [ ] **Step 4: Implement `AccountTools`** (`@WrapBusinessError(ApplicationException.class)`), tools delegate to `AccountService.listAll()` and `CategoryRepository`/`CategoryResource` logic, read-only annotation, descriptions explaining category kinds.
- [ ] **Step 5: Run tests** → PASS. **Gate:** if the extension fails to start on Quarkus 4.0.1 or `CurrentUser` does not resolve in tool calls, stop and report to Pascal (fallback: separate MCP program, approach B).
- [ ] **Step 6: Commit** `feat(mcp): add MCP endpoint with guard and account tools`

### Task 2: Transaction tools

**Files:**
- Create: `src/main/java/de/schwabe/finanzminister/mcp/TransactionTools.java`
- Create: `src/main/java/de/schwabe/finanzminister/booking/AssignCategoriesResult.java` (`record AssignCategoriesResult(int changed, List<BookingDto> bookings)`)
- Modify: `src/main/java/de/schwabe/finanzminister/booking/BookingService.java`
- Test: `src/test/java/de/schwabe/finanzminister/mcp/TransactionToolsTest.java`

**Interfaces:**
- Produces: `BookingService.assignCategories(List<Long> bookingIds, Optional<Long> categoryId): AssignCategoriesResult` — `@Transactional`, loads all via `findByIdAndUser` first (any miss → `ResourceNotFoundException(BOOKING_NOT_FOUND)` before changing anything), rejects TRANSFER category on bookings with a refund link (`BadRequestMessageException(REFUND_LINK_TRANSFER)`), then `assignCategoryManually` each; no rule.
- Produces tools: `searchTransactions(from?, to?, accountId?, categoryId?, uncategorizedOnly=false, search?, page=0, size=50): BookingPage`; `categorizeTransactions(transactionIds: List<Long>, categoryId?: Long): AssignCategoriesResult` (null categoryId = remove category).

- [ ] **Step 1: Write failing tests** (`TransactionToolsTest`)
  - `searchFiltersAndTotalsMatchRestApi`: import 3 bookings; tool result `totalCount`, `income`, `expenses` equal `GET /api/bookings` with same filters.
  - `searchCapsPageSizeAt200`: `size = 1000` → result `size == 200`.
  - `categorizeSetsManualCategoryWithoutRule`: two uncategorized bookings → `categoryManual == true`, `GET /api/rules` unchanged in count.
  - `categorizeIsAllOrNothing`: ids `[own, 999999999]` → tool error "Transaction not found"; own booking still uncategorized.
  - `categorizeRejectsForeignIds`: user B's id → error, B's booking unchanged.
  - `categorizeRejectsTransferOnLinkedBooking`: link expense+refund, then categorize refund as TRANSFERS → error text "Transfers between your own accounts cannot be linked as refunds"; link netted amounts unchanged.
- [ ] **Step 2: Run** `./mvnw test -Dtest=TransactionToolsTest -Dquarkus.quinoa=false` → FAIL.
- [ ] **Step 3: Implement `BookingService.assignCategories`** with the signature above.
- [ ] **Step 4: Implement `TransactionTools`**; parse dates with `LocalDate.parse`, mapping `DateTimeParseException` to `BadRequestMessageException(ErrorCode.INVALID_DATE)`; size `Math.clamp(size, 1, 200)`; >200 ids → `BadRequestMessageException` (new `ErrorCode.TOO_MANY_IDS("At most {max} transactions per call")` + EN/DE frontend texts under `error.TOO_MANY_IDS`).
- [ ] **Step 5: Run tests** → PASS.
- [ ] **Step 6: Commit** `feat(mcp): add transaction search and categorize tools`

### Task 3: Refund tools

**Files:**
- Create: `src/main/java/de/schwabe/finanzminister/mcp/RefundTools.java`
- Test: `src/test/java/de/schwabe/finanzminister/mcp/RefundToolsTest.java`

**Interfaces:**
- Consumes: `RefundService.candidates(long)`, `get(long)`, `create/update(SaveRefundLinkRequest)`, `delete(long)` (PR #43).
- Produces tools: `findRefundCandidates(transactionId): RefundCandidates`, `getRefundLink(linkId): RefundLinkDto`, `linkRefund(transactionIds): RefundLinkDto`, `updateRefundLink(linkId, transactionIds): RefundLinkDto`, `removeRefundLink(linkId): String` ("Refund link {id} removed").

- [ ] **Step 1: Write failing tests** (`RefundToolsTest`), data: refund 1200.00 + flights 700.00/500.00 as in `RefundLinkResourceTest.flightsAndRefund`
  - `candidatesSuggestExactMatch`: `suggestedBookingIds` = both flight ids.
  - `linkNetsOutTotals`: `linkRefund` → `GET /api/bookings` expenses `-30.00`.
  - `updateAndRemove`: update to one flight → remainder `700.00`; remove → link 404 via REST.
  - `linkErrorsAreToolErrors`: only debits → tool error containing "needs at least one expense and one refund"; foreign link id → "Refund link not found".
- [ ] **Step 2: Run** → FAIL. **Step 3: Implement.** **Step 4: Run** → PASS.
- [ ] **Step 5: Commit** `feat(mcp): add refund link tools`

### Task 4: Report tools

**Files:**
- Create: `src/main/java/de/schwabe/finanzminister/mcp/ReportTools.java`
- Test: `src/test/java/de/schwabe/finanzminister/mcp/ReportToolsTest.java`

**Interfaces:**
- Produces tools (all read-only): `getCashflow(fromMonth, toMonth): Dashboard`, `getBudgets(month): BudgetOverview`, `getContracts(): ContractOverview`, `getSavingsGoals(): List<SavingsGoalDto>`, `getForecast(months=6): Forecast`, `getPortfolio(): Portfolio`, `getNetWorth(fromMonth, toMonth): List<NetWorthPoint>`. Months parsed with `YearMonth.parse`, failure → `INVALID_DATE`; `fromMonth` after `toMonth` → `INVALID_DATE`.

- [ ] **Step 1: Write failing tests** (`ReportToolsTest`): each tool equals its REST endpoint for the same user/arguments (`/api/dashboard`, `/api/budgets`, `/api/contracts`, `/api/savings-goals`, `/api/forecast`, `/api/portfolio`, `/api/portfolio/net-worth`); plus `invalidMonthIsToolError` for `"2026-13"` and `"nov"` → error "Invalid date".
- [ ] **Step 2: Run** → FAIL. **Step 3: Implement.** **Step 4: Run** → PASS.
- [ ] **Step 5: Commit** `feat(mcp): add report tools for cashflow, budgets, contracts, goals, forecast and portfolio`

### Task 5: Rule tools

**Files:**
- Create: `src/main/java/de/schwabe/finanzminister/mcp/RuleTools.java`
- Create: `src/main/java/de/schwabe/finanzminister/rule/RuleProposal.java` (`record RuleProposal(RuleField field, MatchType matchType, String pattern, long matchingTransactions)`)
- Create: `src/main/java/de/schwabe/finanzminister/rule/CreatedRule.java` (`record CreatedRule(RuleDto rule, @Nullable String previousCategoryName, int recategorized)`)
- Modify: `src/main/java/de/schwabe/finanzminister/rule/RuleService.java`
- Test: `src/test/java/de/schwabe/finanzminister/mcp/RuleToolsTest.java`

**Interfaces:**
- Produces: `RuleService.propose(long bookingId): Optional<RuleProposal>` (via `RuleSuggestion.forBooking`, count = user's bookings `RuleMatcher.matches`); `RuleService.createFromBooking(long bookingId, long categoryId): CreatedRule` (`@Transactional`; `upsert`, then `recategorizeAll`; `previousCategoryName` set when an identical rule existed with another category).
- Produces tools: `listRules(): List<RuleDto>`, `suggestRule(transactionId): RuleProposal` (no proposal → tool error "No rule can be derived from this transaction"), `createRule(transactionId, categoryId): CreatedRule`.

- [ ] **Step 1: Write failing tests** (`RuleToolsTest`): `suggestRuleChangesNothing` (rule count unchanged, `matchingTransactions` = 2 for two "Finnair" bookings); `createRuleRecategorizesNonManual` (third Finnair booking gets the category, a manually categorized one keeps its category); `createRuleReportsPreviousCategory`.
- [ ] **Step 2: Run** → FAIL. **Step 3: Implement.** **Step 4: Run** → PASS.
- [ ] **Step 5: Commit** `feat(mcp): add rule suggestion and creation tools`

### Task 6: Review prompt, docs, full verification, PR

**Files:**
- Create: `src/main/java/de/schwabe/finanzminister/mcp/ReviewPrompts.java` (`@Prompt reviewMonth(month)` returning the workflow text: search uncategorized/large transactions → refund candidates → categorize → summary; English)
- Modify: `README.md` (section "Using Finanzminister from Claude": Claude Code `claude mcp add --transport http finanzminister http://localhost:8080/mcp --header "Authorization: Basic <base64 user:password>"`; Claude Desktop config with `npx mcp-remote http://localhost:8080/mcp --header "Authorization: Basic …"`; kill switch)
- Modify: `CLAUDE.md` (add `mcp` package to the architecture list, one paragraph)
- Test: `McpSecurityTest.promptListed`

- [ ] **Step 1:** test `promptListed` (`prompts/list` contains `reviewMonth`) → FAIL → implement → PASS.
- [ ] **Step 2:** `./mvnw test -Dtest=OpenApiSpecTest -Dquarkus.quinoa=false` → PASS without changing `openapi.json`.
- [ ] **Step 3:** full suite on fresh PostgreSQL and MySQL databases → all PASS; `cd src/main/webui && npm test` → PASS.
- [ ] **Step 4:** manual check: run the jar, `claude mcp add` against it (or a JSON-RPC `tools/list` via curl with Basic auth) → tools listed.
- [ ] **Step 5: Commit** `docs(mcp): document client setup` and open PR `feat(mcp): MCP server for Claude Desktop and Claude Code`.
