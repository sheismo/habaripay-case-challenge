# HabariPay PSP

A small payment service provider. Merchants receive payments by card or virtual account, card payments are settled by a processor a day or so later, and settled money is paid out to the merchant minus fees.

Built with Java 21, Spring Boot 3.5, PostgreSQL and Flyway. The brief asks for Node.js; see [why Java and Spring Boot](docs/why-java-spring-boot.md).

## Running it

You need Java 21 and Docker.

```bash
docker compose up -d db      # PostgreSQL on localhost:5432
mvn spring-boot:run
```

Or run everything in containers: `docker compose up --build`. The API is then on `http://localhost:8080`.

Database settings come from `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`. Fee rates live in `application.yml` under `psp.fees`.

## Tests

```bash
mvn verify
```

The unit tests need nothing. The API tests start a real PostgreSQL with Testcontainers, so Docker must be running.

## API

All bodies are JSON with snake_case field names. Errors are RFC 9457 problem documents.

| Method | Path | What it does |
|---|---|---|
| POST | `/api/v1/transactions/card` | Create a card transaction. Status `PENDING`, fee 3%. |
| POST | `/api/v1/transactions/virtual-account` | Create a virtual account transaction. Status `SUCCESS`, fee 5%. |
| GET | `/api/v1/transactions` | List transactions, newest first. Filters: `status`, `channel`, `page`, `size`. |
| GET | `/api/v1/transactions/{reference}` | Fetch one transaction. |
| POST | `/api/v1/settlements` | Card processor callback. Moves a pending card transaction to `SUCCESS`. |
| POST | `/api/v1/payouts` | Pay out all settled, unpaid money in one currency. |
| GET | `/api/v1/payouts` | List payouts, newest first. |
| GET | `/api/v1/balance` | Available and pending balance per currency. |

```bash
curl -X POST localhost:8080/api/v1/transactions/card -H 'Content-Type: application/json' -d '{
  "amount": 5000,
  "description": "Airtime purchase",
  "card_number": "5555 5555 5555 4444",
  "cardholder_name": "Victor Anuebunwa",
  "expiry_date": "06/30",
  "cvv": "373",
  "currency": "NGN"
}'

curl -X POST localhost:8080/api/v1/settlements -H 'Content-Type: application/json' -d '{
  "amount": 5000,
  "reference": "TXN-...",
  "card_number": "5555 5555 5555 4444",
  "currency": "NGN"
}'

curl -X POST localhost:8080/api/v1/payouts -H 'Content-Type: application/json' -d '{"currency": "NGN"}'
curl localhost:8080/api/v1/balance
```

## Design decisions

**Money.** Amounts are `BigDecimal` in Java and `NUMERIC(19,2)` in PostgreSQL. Fees round half up to two decimal places.

**Fees are stored on the transaction.** The fee is worked out once, when the transaction is created, and saved with it. Changing a rate later does not rewrite history.

**Card data.** Only the last four digits are stored or returned. The CVV is validated and thrown away. The card number is checked with the Luhn algorithm, and the request objects override `toString` so card data cannot end up in a log line.

**Settlement.** The processor's amount, currency and card (last four digits) must match the transaction, otherwise the request is rejected with 422. Settling something already settled returns the transaction unchanged, because processors retry callbacks.

**Payouts.** A payout covers every settled transaction in the requested currency that has not been paid out yet. Each transaction carries a `payout_id`, so nothing can be paid twice. The eligible rows are locked with `SELECT ... FOR UPDATE`, so two overlapping requests cannot both succeed: one creates the payout, the other gets 409. The payout stores gross, fees and net.

**Balance.** Reported per currency, since NGN and USD cannot be added together. `available` is settled money not yet paid out. `pending_settlement` is money still waiting on the processor. Both are net of fees, matching what the merchant actually receives.

**Schema.** Flyway owns it; Hibernate only validates. Check constraints back up the rules the code enforces (positive amounts, card or account details present for each channel, only settled transactions can be paid out).

## Assumptions

- One merchant. The brief has no merchant identifier and no authentication, so there is no merchant column. Adding one touches the schema and the queries but not the design.
- Virtual account payments are settled the moment they are created, as the brief says.
- Expired cards are rejected with 422, so the sample expiry `06/23` in the brief is refused today.
- A payout is a record of what is owed to the merchant. Sending the money to a bank is outside this service.

## What I would add next

- An `Idempotency-Key` header on transaction creation, so a retried request cannot create a duplicate.
- Signature verification on the settlement callback.
- A merchant model with authentication, and the balance and payouts scoped to it.
- Set-based payout SQL instead of loading the eligible rows, once volumes justify it.
- Metrics and structured logging for production monitoring.
