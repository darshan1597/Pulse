export const schema = `
  CREATE TABLE IF NOT EXISTS users (
    id TEXT PRIMARY KEY,
    phone TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('CALLER', 'LISTENER')),
    created_at TEXT NOT NULL
  );

  CREATE TABLE IF NOT EXISTS wallets (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL UNIQUE,
    balance_paise INTEGER NOT NULL DEFAULT 0 CHECK (balance_paise >= 0),
    updated_at TEXT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
  );

  CREATE TABLE IF NOT EXISTS otp_codes (
    id TEXT PRIMARY KEY,
    phone TEXT NOT NULL,
    code_hash TEXT NOT NULL,
    expires_at TEXT NOT NULL,
    used_at TEXT,
    created_at TEXT NOT NULL
  );

  CREATE INDEX IF NOT EXISTS idx_otp_codes_phone_created
    ON otp_codes(phone, created_at DESC);

  CREATE TABLE IF NOT EXISTS calls (
    id TEXT PRIMARY KEY,
    caller_id TEXT NOT NULL,
    listener_id TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('ACTIVE', 'ENDED')),
    rate_per_minute_paise INTEGER NOT NULL CHECK (rate_per_minute_paise > 0),
    started_at TEXT NOT NULL,
    ended_at TEXT,
    end_reason TEXT CHECK (end_reason IN ('USER_ENDED', 'INSUFFICIENT_BALANCE')),
    start_idempotency_key TEXT NOT NULL UNIQUE,
    FOREIGN KEY (caller_id) REFERENCES users(id),
    FOREIGN KEY (listener_id) REFERENCES users(id),
    CHECK (
      (status = 'ACTIVE' AND ended_at IS NULL AND end_reason IS NULL)
      OR
      (status = 'ENDED' AND ended_at IS NOT NULL AND end_reason IS NOT NULL)
    )
  );

  CREATE UNIQUE INDEX IF NOT EXISTS idx_calls_one_active_per_caller
    ON calls(caller_id)
    WHERE status = 'ACTIVE';

  CREATE INDEX IF NOT EXISTS idx_calls_listener
    ON calls(listener_id, started_at DESC);

  CREATE TABLE IF NOT EXISTS wallet_transactions (
    id TEXT PRIMARY KEY,
    wallet_id TEXT NOT NULL,
    type TEXT NOT NULL CHECK (type IN ('TOP_UP', 'CALL_CHARGE')),
    amount_paise INTEGER NOT NULL CHECK (amount_paise > 0),
    balance_after_paise INTEGER NOT NULL CHECK (balance_after_paise >= 0),
    call_id TEXT,
    minute_index INTEGER CHECK (minute_index >= 0),
    idempotency_key TEXT NOT NULL UNIQUE,
    created_at TEXT NOT NULL,
    FOREIGN KEY (wallet_id) REFERENCES wallets(id),
    FOREIGN KEY (call_id) REFERENCES calls(id),
    CHECK (
      (type = 'TOP_UP' AND call_id IS NULL AND minute_index IS NULL)
      OR
      (type = 'CALL_CHARGE' AND call_id IS NOT NULL AND minute_index IS NOT NULL)
    )
  );

  CREATE UNIQUE INDEX IF NOT EXISTS idx_wallet_transactions_call_minute
    ON wallet_transactions(call_id, minute_index)
    WHERE call_id IS NOT NULL AND minute_index IS NOT NULL;
`;

