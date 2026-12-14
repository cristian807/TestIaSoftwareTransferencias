CREATE TABLE IF NOT EXISTS accounts (
    account_number           VARCHAR(20) PRIMARY KEY,
    type                     VARCHAR(12) NOT NULL,
    holder_document          VARCHAR(30) NOT NULL,
    status                   VARCHAR(12) NOT NULL,
    available_balance        BIGINT      NOT NULL CHECK (available_balance >= 0),
    gmf_exempt               BOOLEAN     NOT NULL,
    exempt_accumulated_month BIGINT      NOT NULL DEFAULT 0,
    exempt_month             VARCHAR(7)  NOT NULL,
    daily_accumulated        BIGINT      NOT NULL DEFAULT 0,
    daily_date               DATE        NOT NULL
);

CREATE TABLE IF NOT EXISTS transfers (
    id                   UUID PRIMARY KEY,
    idempotency_key      VARCHAR(64)  NOT NULL,
    request_fingerprint  VARCHAR(64)  NOT NULL,
    origin_account       VARCHAR(20)  NOT NULL REFERENCES accounts (account_number),
    destination_bank     VARCHAR(4)   NOT NULL,
    destination_account  VARCHAR(30)  NOT NULL,
    beneficiary_document VARCHAR(30)  NOT NULL,
    amount               BIGINT       NOT NULL CHECK (amount > 0),
    gmf                  BIGINT       NOT NULL,
    exempt_amount        BIGINT       NOT NULL,
    business_date        DATE         NOT NULL,
    status               VARCHAR(12)  NOT NULL,
    rejection_reason     VARCHAR(255),
    network_reference    VARCHAR(64)  NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_transfers_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT uq_transfers_network_reference UNIQUE (network_reference)
);

CREATE INDEX IF NOT EXISTS idx_transfers_in_process ON transfers (updated_at) WHERE status = 'EN_PROCESO';

CREATE TABLE IF NOT EXISTS movements (
    id             UUID PRIMARY KEY,
    account_number VARCHAR(20) NOT NULL REFERENCES accounts (account_number),
    transfer_id    UUID        NOT NULL REFERENCES transfers (id),
    type           VARCHAR(12) NOT NULL,
    amount         BIGINT      NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_movements_account_created ON movements (account_number, created_at DESC);
