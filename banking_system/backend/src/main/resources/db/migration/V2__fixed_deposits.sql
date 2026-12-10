CREATE TABLE fixed_deposits (
  id BIGSERIAL PRIMARY KEY,
  source_account_id BIGINT NOT NULL REFERENCES accounts(id),
  created_by BIGINT NOT NULL REFERENCES users(id),
  principal NUMERIC(19,4) NOT NULL CHECK (principal >= 1000),
  annual_interest_rate NUMERIC(5,2) NOT NULL CHECK (annual_interest_rate > 0),
  term_months INT NOT NULL CHECK (term_months BETWEEN 6 AND 60),
  opened_on DATE NOT NULL,
  maturity_date DATE NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'REDEEMED')),
  idempotency_key VARCHAR(64) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  redeemed_at TIMESTAMPTZ,
  CONSTRAINT uq_fixed_deposit_owner_idempotency UNIQUE (created_by, idempotency_key)
);
CREATE INDEX idx_fixed_deposits_owner ON fixed_deposits(created_by, id DESC);