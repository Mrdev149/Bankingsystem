CREATE TABLE users (
  id BIGSERIAL PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  email VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  full_name VARCHAR(120) NOT NULL,
  role VARCHAR(20) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE accounts (
  id BIGSERIAL PRIMARY KEY,
  account_number VARCHAR(20) NOT NULL UNIQUE,
  owner_id BIGINT NOT NULL REFERENCES users(id),
  type VARCHAR(20) NOT NULL,
  balance NUMERIC(19,4) NOT NULL DEFAULT 0 CHECK (balance >= 0),
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  version BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_accounts_owner ON accounts(owner_id);

CREATE TABLE transactions (
  id BIGSERIAL PRIMARY KEY,
  reference VARCHAR(36) NOT NULL UNIQUE,
  type VARCHAR(30) NOT NULL,
  status VARCHAR(20) NOT NULL,
  amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
  currency VARCHAR(3) NOT NULL DEFAULT 'INR',
  from_account_id BIGINT REFERENCES accounts(id),
  to_account_id BIGINT REFERENCES accounts(id),
  initiated_by BIGINT NOT NULL REFERENCES users(id),
  idempotency_key VARCHAR(64) NOT NULL,
  description VARCHAR(200),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (initiated_by, idempotency_key)
);
CREATE INDEX idx_tx_initiator_time ON transactions(initiated_by, created_at DESC);

CREATE TABLE ledger_entries (
  id BIGSERIAL PRIMARY KEY,
  transaction_id BIGINT NOT NULL REFERENCES transactions(id),
  account_id BIGINT NOT NULL REFERENCES accounts(id),
  direction VARCHAR(6) NOT NULL,
  amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
  balance_after NUMERIC(19,4) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_ledger_account ON ledger_entries(account_id, id DESC);

CREATE TABLE loans (
  id BIGSERIAL PRIMARY KEY,
  applicant_id BIGINT NOT NULL REFERENCES users(id),
  loan_type VARCHAR(20) NOT NULL,
  principal NUMERIC(19,4) NOT NULL CHECK (principal > 0),
  term_months INT NOT NULL CHECK (term_months BETWEEN 6 AND 360),
  interest_rate NUMERIC(5,2) NOT NULL,
  monthly_payment NUMERIC(19,4) NOT NULL,
  purpose VARCHAR(200),
  disbursement_account_id BIGINT NOT NULL REFERENCES accounts(id),
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  decided_by BIGINT REFERENCES users(id),
  decided_at TIMESTAMPTZ,
  decision_note VARCHAR(200),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE employees (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE REFERENCES users(id),
  branch VARCHAR(60) NOT NULL,
  job_title VARCHAR(60) NOT NULL,
  salary NUMERIC(19,4) NOT NULL,
  hired_on DATE NOT NULL
);

CREATE TABLE promotions (
  id BIGSERIAL PRIMARY KEY,
  employee_id BIGINT NOT NULL REFERENCES employees(id),
  old_title VARCHAR(60) NOT NULL,
  new_title VARCHAR(60) NOT NULL,
  old_salary NUMERIC(19,4) NOT NULL,
  new_salary NUMERIC(19,4) NOT NULL,
  bonus NUMERIC(19,4) NOT NULL DEFAULT 0,
  promoted_by BIGINT NOT NULL REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE notifications (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES users(id),
  message VARCHAR(300) NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_notif_user ON notifications(user_id, id DESC);

CREATE TABLE audit_logs (
  id BIGSERIAL PRIMARY KEY,
  actor VARCHAR(50) NOT NULL,
  action VARCHAR(50) NOT NULL,
  entity VARCHAR(50),
  entity_id VARCHAR(50),
  details VARCHAR(500),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);