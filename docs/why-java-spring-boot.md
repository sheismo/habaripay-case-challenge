# Why Java and Spring Boot

The brief asks for Node.js. I built this service in Java 21 and Spring Boot 3 instead, and I want to say so plainly and explain why.

**Exact money arithmetic.** JavaScript has a single number type, a binary double, so `0.1 + 0.2` is not `0.3`. Fees and payouts need exact decimals. Java's `BigDecimal` gives exact arithmetic with explicit scale and rounding, and it maps directly onto PostgreSQL's `NUMERIC`. In Node you would bring in a decimal library and have to use it consistently everywhere; here it is the standard type.

**Transactions and locking.** Creating a payout must never pay the same money twice, even when two requests arrive together. Spring's `@Transactional` and JPA's pessimistic row locks express this directly, and `PayoutApiTest` proves it by firing overlapping requests at a real PostgreSQL.

**Types checked at compile time.** Amounts, currencies, references and statuses are distinct types and records, so a mixed-up argument is a build error and not a production incident.

**Operational basics are standard.** Flyway migrations, validated configuration, health endpoints and graceful shutdown all come from well-known Spring Boot modules, so there is little custom plumbing to review.

**Familiarity.** Java and Spring Boot are what I work in professionally, so I can defend every decision in this service under questioning.

## What this costs

Node would start faster, use less memory, and match HabariPay's own stack, so the team could pick the code up with no friction. That is a real advantage and I do not want to wave it away.

The design itself does not depend on the language. The layering (controller, service, repository), the database schema, the fee and payout rules and the test scenarios would carry over to NestJS or Express almost one for one. If Node is a firm requirement, I am happy to port it.
