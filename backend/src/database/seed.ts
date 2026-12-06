import { randomUUID } from "node:crypto";
import type { PulseDatabase } from "./connection.js";

export const SEEDED_CALLER_PHONE = "+910000000001";
export const SEEDED_LISTENER_NAME = "Asha";

interface SeededUserRow {
  id: string;
}

const upsertUser = (
  database: PulseDatabase,
  phone: string,
  name: string,
  role: "CALLER" | "LISTENER",
  now: string,
) => {
  database
    .prepare(
      `INSERT INTO users (id, phone, name, role, created_at)
       VALUES (?, ?, ?, ?, ?)
       ON CONFLICT(phone) DO UPDATE SET name = excluded.name, role = excluded.role`,
    )
    .run(randomUUID(), phone, name, role, now);

  const user = database
    .prepare("SELECT id FROM users WHERE phone = ?")
    .get(phone) as SeededUserRow | undefined;

  if (!user) {
    throw new Error(`Failed to seed user ${phone}`);
  }

  return user.id;
};

export const seedDatabase = (database: PulseDatabase) => {
  const seed = database.transaction(() => {
    const now = new Date().toISOString();
    const callerId = upsertUser(database, SEEDED_CALLER_PHONE, "Demo Caller", "CALLER", now);
    const listenerId = upsertUser(database, "+910000000002", SEEDED_LISTENER_NAME, "LISTENER", now);

    database
      .prepare(
        `INSERT INTO wallets (id, user_id, balance_paise, updated_at)
         VALUES (?, ?, 0, ?)
         ON CONFLICT(user_id) DO NOTHING`,
      )
      .run(randomUUID(), callerId, now);

    return { callerId, listenerId };
  });

  return seed();
};

