CREATE TABLE payouts (
    id                UUID           PRIMARY KEY,
    reference         VARCHAR(50)    NOT NULL UNIQUE,
    currency          VARCHAR(3)     NOT NULL,
    gross_amount      NUMERIC(19, 2) NOT NULL CHECK (gross_amount > 0),
    fee_amount        NUMERIC(19, 2) NOT NULL CHECK (fee_amount >= 0),
    net_amount        NUMERIC(19, 2) NOT NULL CHECK (net_amount >= 0),
    transaction_count INTEGER        NOT NULL CHECK (transaction_count > 0),
    created_at        TIMESTAMPTZ    NOT NULL
);

CREATE TABLE transactions (
    id              UUID           PRIMARY KEY,
    reference       VARCHAR(50)    NOT NULL UNIQUE,
    channel         VARCHAR(20)    NOT NULL CHECK (channel IN ('CARD', 'VIRTUAL_ACCOUNT')),
    status          VARCHAR(20)    NOT NULL CHECK (status IN ('PENDING', 'SUCCESS')),
    amount          NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    fee_amount      NUMERIC(19, 2) NOT NULL CHECK (fee_amount >= 0),
    currency        VARCHAR(3)     NOT NULL,
    description     VARCHAR(255)   NOT NULL,
    card_last4      VARCHAR(4)     CHECK (card_last4 ~ '^[0-9]{4}$'),
    cardholder_name VARCHAR(100),
    account_name    VARCHAR(100),
    account_number  VARCHAR(10),
    bank_code       VARCHAR(6),
    payout_id       UUID           REFERENCES payouts (id),
    created_at      TIMESTAMPTZ    NOT NULL,
    settled_at      TIMESTAMPTZ,

    CONSTRAINT card_details_present CHECK (
        channel <> 'CARD' OR (card_last4 IS NOT NULL AND cardholder_name IS NOT NULL)),
    CONSTRAINT account_details_present CHECK (
        channel <> 'VIRTUAL_ACCOUNT'
        OR (account_name IS NOT NULL AND account_number IS NOT NULL AND bank_code IS NOT NULL)),
    CONSTRAINT paid_out_only_when_settled CHECK (payout_id IS NULL OR status = 'SUCCESS')
);

CREATE INDEX idx_transactions_created_at ON transactions (created_at DESC);
CREATE INDEX idx_transactions_status_currency ON transactions (status, currency);
CREATE INDEX idx_transactions_payable ON transactions (currency, created_at)
    WHERE status = 'SUCCESS' AND payout_id IS NULL;
