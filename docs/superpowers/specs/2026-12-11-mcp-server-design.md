# MCP server for Finanzminister – design

Date: 2026-12-11 · Status: reviewed, awaiting Pascal's approval

## Intent

Pascal wants to work with his finances through an AI client instead of clicking through the UI: have Claude
go through his transactions, link refunds to the expenses they paid back (built in PR #43), categorize the
transactions of a period, and answer questions about his money, including portfolio and net worth.
The MCP server supplies tools and data; the reasoning ("which transfer paid for which flights?") happens in
the client.

## Goals

- An MCP endpoint inside the existing Quarkus app that Claude Desktop and Claude Code on Pascal's Mac can use.
- Read tools covering everything the UI shows: transactions, totals, dashboard figures, budgets, contracts,
  savings goals, forecast, portfolio and net worth.
- Write tools for refund links and for categorizing transactions of a period.
- Every tool runs as the logged-in user and only sees that user's data.

## Non-goals

- Claude.ai web/mobile connector (would need a public HTTPS address and OAuth). Not now.
- An LLM inside the app; no model calls from the server.
- Imports, account management, user management, budgets/savings goal editing through MCP.
- A generic OpenAPI-to-MCP bridge.

## Anti-goals (failure even if it works)

- Any tool returning or changing another user's data.
- Claude silently creating categorization rules that recategorize other transactions.
- Changing the behaviour of the existing REST API or UI.

## Constraints

- Quarkus 4.0.1. The only quarkiverse release for it is `io.quarkiverse.mcp:quarkus-mcp-server-http`
  **3.0.0.Alpha1** (2.1.x targets Quarkus 3). Accepted risk; the extension only serves `/mcp`.
- Java style from CLAUDE.md (no `var`, `this.`, Optional/monadic, constructor injection, final).
- Both database builds (PostgreSQL, MySQL); no schema change is expected.
- Security: existing HTTP Basic auth (`quarkus.http.auth.permission.login.paths=/*` already covers `/mcp`).
  `CurrentUser` is request scoped and must resolve inside tool calls.
- Amounts in EUR with two decimals; dates ISO `YYYY-MM-DD`, months `YYYY-MM`.

## Approaches

- **A) MCP server inside the app (chosen by Pascal).** Add the extension to the app; a new package `mcp`
  with tool classes calling the existing services directly. One deployment, security via the existing Basic
  auth, direct reuse of `BookingService`, `RefundService`, `DashboardService`, `PortfolioService` etc.
  Trade-off: alpha dependency in the main app.
- B) Separate MCP program started by Claude Desktop (stdio) that calls the REST API. Main app untouched, but a
  second artifact, duplicated DTOs, and aggregate tools (e.g. "categorize all uncategorized in November")
  would need new REST endpoints.
- Rejected: generic OpenAPI bridge – ~40 low-level tools without good descriptions, no aggregate tools.

## Decisions taken with Pascal

- Client: Claude Desktop / Claude Code on his Mac, Streamable HTTP at `http://<host>:8080/mcp`, Basic auth
  header (Claude Code: `claude mcp add --transport http … --header "Authorization: Basic …"`; Claude Desktop
  via `mcp-remote` with the same header). Documented in the README.
- Portfolio and net worth must be available.
- Categorizing sets the category **per transaction** (like a manual change in the UI, `categoryManual = true`,
  no rule). A separate tool proposes a rule, and only a further explicit call creates it.
- Confirmation of write actions comes from the client (Claude asks before every tool call); write tools are
  marked as non-read-only so clients can treat them accordingly.

## Tools

Read (annotated read-only):

| Tool | Purpose | Backed by |
| --- | --- | --- |
| `listAccounts` | accounts with IBAN, bank format, balance | `AccountService` |
| `listCategories` | categories with id, code, kind (income/expense/transfer) | `CategoryRepository` |
| `searchTransactions` | filter by from/to, account, category or uncategorized, search text, page/size (max 200); returns items incl. category, refund link, counted amount, plus income/expense totals | `BookingService.search` |
| `getCashflow` | dashboard figures for a month range: income, expenses, savings rate, per month, spending per category, uncategorized count | `DashboardService.build` |
| `getBudgets` | budgets of a month with spent/remaining | `BudgetService.overview` |
| `getContracts` | contracts and monthly fixed costs | `ContractService.overview` |
| `getSavingsGoals` | savings goals with progress | `SavingsGoalService.list` |
| `getForecast` | balance forecast for N months | `ForecastService.forecast` |
| `getPortfolio` | holdings, value, invested, gain | `PortfolioService.portfolio` |
| `getNetWorth` | net worth per month for a range | `PortfolioService.netWorth` |
| `findRefundCandidates` | candidates and exact-match suggestion for a transaction | `RefundService.candidates` |
| `getRefundLink` | a link with its transactions, expenses, refunds, remainder | `RefundService.get` |
| `listRules` | categorization rules | `RuleService.listAll` |

Write:

| Tool | Purpose | Backed by |
| --- | --- | --- |
| `linkRefund` | create a link from transaction ids | `RefundService.create` |
| `updateRefundLink` / `removeRefundLink` | replace the transactions / remove a link | `RefundService.update/delete` |
| `categorizeTransactions` | set one category for a list of transaction ids (max 200), no rules; returns the changed transactions | new `BookingService.assignCategories` reusing `assignCategory` with `createRule = false` |
| `suggestRule` | show the rule the app would create for a transaction (field, pattern) and how many transactions it would match; changes nothing | `RuleSuggestion.forBooking` + matcher count |
| `createRule` | create that rule for a category and recategorize, only when explicitly called. Accepts only a transaction id and a category id; the server derives field and pattern via `RuleSuggestion.forBooking`, so the client cannot invent broad patterns. If an identical rule already exists with another category, it is changed (as in the UI) and the response names the previous category. | `RuleService.upsert` + `CategorizationService.recategorizeAll` |

"Go through transactions in a period" is a client workflow: `searchTransactions` (uncategorized or a date
range) → `findRefundCandidates` / `listCategories` → write tools. Tool descriptions explain the domain:
transfers between own accounts never count, linked refunds only count with their remainder, manual
categories are never changed by rules.

Optionally one MCP prompt `reviewMonth(month)` that tells the client this workflow step by step.

## Security details (builder's calls, see review)

- Pascal runs the app in Docker on his MacBook, so Quarkus binds `0.0.0.0` and the extension's built-in DNS
  rebinding check is off. `SameOriginFilter` is a JAX-RS filter and does not see the Vert.x `/mcp` route.
  Therefore: a route filter on `/mcp` rejects every request that carries an `Origin` header not equal to the
  app's own origin, or `Sec-Fetch-Site: cross-site`. Claude Code and `mcp-remote` send no browser `Origin`, so
  they pass; a web page Pascal visits cannot use his saved Basic credentials against `/mcp`.
- Plain HTTP with Basic credentials is the same exposure the UI already has; unchanged.
- Kill switch: the endpoint can be disabled by configuration (`finanzminister.mcp.enabled`, default `true`),
  so an alpha bug never blocks the rest of the app.

## Output and errors

- Tools return the existing DTO records as structured JSON (the extension serializes records), so names
  match the REST API and `openapi.json`.
- `ApplicationException`s (not found, conflict, bad request) are turned into `ToolCallException` with the
  English `ErrorCode` message, so the client sees a readable error instead of a protocol failure.
- `categorizeTransactions` is all-or-nothing in one transaction: if any id is unknown or belongs to another
  user, nothing changes and the error names the id.
- Input validation: ids must belong to the user (services already check), page size capped, month/date
  parsing errors reported as tool errors.

## Testing

- `@QuarkusTest` with `McpAssured` (quarkus-mcp-server-test) over Streamable HTTP with real Basic auth via
  `TestUser`: tool list, each read tool against inline `SparkasseCsv` data, write tools change data exactly as
  the REST equivalents, unauthenticated calls rejected, another user's ids give "not found".
- Calculation results are not re-tested in depth; tools delegate to services already covered.
- Both databases in CI as today.

## Order of work

Start with a spike: extension + one read tool + one write tool + an `McpAssured` test with Basic auth, to
prove that 3.0.0.Alpha1 runs on Quarkus 4.0.1 and that `CurrentUser` resolves inside tool calls. If that
fails, stop and go back to Pascal (fallback would be approach B) before building the rest.

## Left to the builder

- Exact tool names/descriptions and parameter wording, as long as they follow the table.
- Whether to split tools into several classes (e.g. `TransactionTools`, `RefundTools`, `ReportTools`).
- Whether `OpenApiSpecTest` needs adjusting (MCP endpoints are not JAX-RS, so `openapi.json` should not change).
- README section with client setup.
