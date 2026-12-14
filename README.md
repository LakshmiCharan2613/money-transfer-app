git add README.md# Money Transfer Service

Backend for a small money transfer app: users, accounts in different currencies, transfers
between accounts with currency conversion, transfer rules, and a transfer history per account.

Built with Java 21, Spring Boot 3.5, Spring Data JPA, Flyway and H2. Exchange rates come from
[Frankfurter](https://frankfurter.dev), a free public API (European Central Bank rates, no API key).

I checked that both tests really catch problems by temporarily adding:

- a controller that used another module's internal class
- a domain class annotated with `@Component`

The build failed on exactly those.

### Unchanged behaviour (still covered by tests)

- All three rules are evaluated; every broken rule is reported (`"Rules violated: Single transfer limit, Cross-currency limit"`, HTTP 422).
- Successful and failed transfers are stored in the history; the exchange rate used is stored with each converted transfer.
- Errors use `{ "trace-id", "status", "message" }`.
- Concurrent transfers from one account cannot overspend it (pessimistic row locks in a fixed order); see `ConcurrentTransferIntegrationTest`.

### Not included in this version

- **Idempotency key on `POST /api/transfers`:** present in the previous version, left out to keep the
  core small. It would be an `Idempotency-Key` header stored with a unique constraint, and a retry
  would return the original result.
- **Paging on the history endpoint.**

## Running it

You only need **Java 21 or newer**. Maven comes with the repo (`./mvnw`), and the database is an
embedded H2 file, so there is nothing else to install.

```bash
./mvnw spring-boot:run          # starts on http://localhost:8080
./mvnw test                     # unit + integration tests
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health
- DB console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/moneytransfer`, user `sa`, no password)

Data is kept in `./data`. Delete that folder to start from scratch.

## Trying it out

```bash
API=http://localhost:8080/api

# users
curl -s -X POST $API/users -H 'Content-Type: application/json' -d '{"name":"Anna","email":"anna@example.com"}'
curl -s -X POST $API/users -H 'Content-Type: application/json' -d '{"name":"Ben","email":"ben@example.com"}'

# accounts (opening balance is optional)
curl -s -X POST $API/users/1/accounts -H 'Content-Type: application/json' -d '{"currency":"EUR","openingBalance":1000}'
curl -s -X POST $API/users/2/accounts -H 'Content-Type: application/json' -d '{"currency":"EUR"}'
curl -s -X POST $API/users/2/accounts -H 'Content-Type: application/json' -d '{"currency":"USD"}'

# Anna sends 200 EUR to Ben's EUR account
curl -s -X POST $API/transfers -H 'Content-Type: application/json' \
  -d '{"sourceAccountId":1,"targetAccountId":2,"amount":200}'

# Anna sends 100 EUR to Ben's USD account (converted)
curl -s -X POST $API/transfers -H 'Content-Type: application/json' \
  -d '{"sourceAccountId":1,"targetAccountId":3,"amount":100}'

# breaks two rules -> 422
curl -s -X POST $API/transfers -H 'Content-Type: application/json' \
  -d '{"sourceAccountId":1,"targetAccountId":3,"amount":1200}'

curl -s $API/accounts/1             # balance
curl -s $API/accounts/1/transfers   # history
```

## API

| Method | Path | What it does |
|---|---|---|
| POST | `/api/users` | Create a user (`name`, `email`) |
| GET | `/api/users/{userId}` | Get a user |
| POST | `/api/users/{userId}/accounts` | Open an account (`currency`, optional `openingBalance`) |
| GET | `/api/users/{userId}/accounts` | Accounts of a user |
| GET | `/api/accounts/{accountId}` | Account with current balance |
| POST | `/api/transfers` | Transfer (`sourceAccountId`, `targetAccountId`, `amount` in source currency) |
| GET | `/api/transfers/{transferId}` | One transfer |
| GET | `/api/accounts/{accountId}/transfers` | History of an account, newest first |

Successful transfer response:

```json
{
  "transferId": 2,
  "status": "SUCCESS",
  "sourceAccountId": 1,
  "targetAccountId": 3,
  "amountSent": 100.00,
  "sentCurrency": "EUR",
  "amountReceived": 110.00,
  "receivedCurrency": "USD",
  "exchangeRate": 1.100000,
  "createdAt": "2026-12-12T10:15:30Z"
}
```

`exchangeRate` is only there when a conversion took place.

### Errors

Every error uses the same body:

```json
{ "trace-id": "7c1d9e2a-4b6f-4f0e-9c3a-2e5b8a1d6f40", "status": 422, "message": "Rules violated: Single transfer limit, Cross-currency limit" }
```

The trace id is also returned in the `X-Trace-Id` response header and printed in every log line of the
request. If the client sends `X-Trace-Id`, that value is reused.

| Status | When |
|---|---|
| 400 | Invalid input: missing fields, amount <= 0, too many decimals, same source and target, unknown currency |
| 404 | User / account / transfer does not exist |
| 409 | Email already registered |
| 422 | Transfer rejected by a rule or because of insufficient balance |
| 503 | No exchange rate could be obtained |

## Transfer rules

| Rule | Rejected when |
|---|---|
| Single transfer limit | amount > 1,000 |
| Daily limit | today's successful transfers of the source account + this one > 2,500 |
| Cross-currency limit | currencies differ and amount > 500 |

All rules are checked and every broken rule is reported, not just the first. Limits are in
`application.yml` (`transfer.limits.*`).

## Assumptions

- Limits are in units of the source account currency (the assignment gives plain numbers).
- "Today" is the current UTC calendar day.
- Only successful transfers count for the daily limit.
- A failed transfer is shown in the sender's history only; incoming transfers are shown once they succeed.
- Requests that are invalid on their own (same account twice, amount 0, unknown account) are rejected
  with 400/404 and are not recorded as transfers. Anything rejected for a business reason
  (rules, balance, no exchange rate) is recorded as `FAILED` with the reason.
- Converted amounts are rounded to the target currency's decimals with banker's rounding (HALF_EVEN).

## Architecture

A modular monolith: three business modules plus a small shared kernel. Each module is
hexagonal (ports and adapters) in the same way.

```
com.moneytransfer
├── shared                 money value object, error types, error handler, trace id   (open to all)
├── user                   UserApi ──────────────────────────────┐ module contract (inbound port)
│   ├── domain             User                                  │ plain Java, no framework
│   ├── application        UserService, port/UserRepository      │ use cases + outbound ports
│   └── adapter            web/UserController, persistence/...   │ HTTP in, JPA out
├── account                AccountApi  (used by transfer)
│   ├── domain             Account (withdraw/deposit, never negative)
│   ├── application        AccountService, port/AccountRepository
│   └── adapter            web, persistence (row locking)
└── transfer               TransferApi
    ├── domain             Transfer, ExchangeRate, rules/ (one class per rule + TransferRules engine)
    ├── application        TransferService, port/TransferRepository, port/ExchangeRatePort
    └── adapter            web, persistence, exchangerate (Frankfurter, declarative HTTP client), config
```

Allowed dependencies: `transfer → account → user`, everything → `shared`; inside a module
`adapter → application → domain`. Modules only use each other's root-package contract
(`AccountApi`, `UserApi`), never internals. Both are checked on every build:

- `ModularityTest`: Spring Modulith verifies module boundaries and the absence of cycles, and writes
  PlantUML diagrams of the modules to `target/spring-modulith-docs`.
- `HexagonalArchitectureTest`: ArchUnit rules. The domain has no Spring/JPA/Jackson, application never
  sees adapters, controllers only call inbound ports, and JPA stays in persistence adapters.

## Tests

`./mvnw test` runs 74 tests in about 10 seconds.

| Level | What | How |
|---|---|---|
| Domain | Money, Account, Transfer, ExchangeRate, every rule + the engine | plain JUnit, no Spring |
| Application | TransferService orchestration | ports mocked |
| Adapter | Frankfurter client: success, 404, 5xx, timeout, bad body, unreachable | WireMock over real HTTP |
| Integration | every endpoint, all rules, history, failures, concurrency | full app + H2; only Frankfurter replaced, by WireMock |
| Architecture | module boundaries, layer direction | Spring Modulith + ArchUnit |
