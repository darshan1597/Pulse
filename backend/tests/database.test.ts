import { afterEach, beforeEach, describe, expect, it } from "vitest";
import {
  openDatabase,
  seedDatabase,
  SEEDED_CALLER_PHONE,
  SEEDED_LISTENER_NAME,
  type PulseDatabase,
} from "../src/database/index.js";

interface CountRow {
  count: number;
}

interface WalletRow {
  balance_paise: number;
}

describe("database initialization", () => {
  let database: PulseDatabase;

  beforeEach(() => {
    database = openDatabase(":memory:");
  });

  afterEach(() => {
    database.close();
  });

  it("creates the required tables", () => {
    const rows = database
      .prepare("SELECT name FROM sqlite_master WHERE type = 'table'")
      .all() as Array<{ name: string }>;
    const tableNames = rows.map((row) => row.name);

    expect(tableNames).toEqual(
      expect.arrayContaining([
        "users",
        "wallets",
        "otp_codes",
        "calls",
        "wallet_transactions",
      ]),
    );
  });

  it("seeds the caller, listener, and zero-balance wallet exactly once", () => {
    seedDatabase(database);
    seedDatabase(database);

    const callerCount = database
      .prepare("SELECT COUNT(*) AS count FROM users WHERE phone = ?")
      .get(SEEDED_CALLER_PHONE) as CountRow;
    const listenerCount = database
      .prepare("SELECT COUNT(*) AS count FROM users WHERE name = ? AND role = 'LISTENER'")
      .get(SEEDED_LISTENER_NAME) as CountRow;
    const wallet = database
      .prepare(
        `SELECT wallets.balance_paise
         FROM wallets
         JOIN users ON users.id = wallets.user_id
         WHERE users.phone = ?`,
      )
      .get(SEEDED_CALLER_PHONE) as WalletRow | undefined;

    expect(callerCount.count).toBe(1);
    expect(listenerCount.count).toBe(1);
    expect(wallet?.balance_paise).toBe(0);
  });

  it("enforces one wallet per user", () => {
    const { callerId } = seedDatabase(database);

    expect(() => {
      database
        .prepare(
          `INSERT INTO wallets (id, user_id, balance_paise, updated_at)
           VALUES ('duplicate-wallet', ?, 0, ?)`,
        )
        .run(callerId, new Date().toISOString());
    }).toThrow();
  });
});

