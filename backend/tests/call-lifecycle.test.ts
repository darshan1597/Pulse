import { randomUUID } from "node:crypto";
import request from "supertest";
import { afterEach, beforeEach, describe, expect, it } from "vitest";
import { createApp } from "../src/app.js";
import {
  openDatabase,
  seedDatabase,
  SEEDED_CALLER_PHONE,
  type PulseDatabase,
} from "../src/database/index.js";

describe("call lifecycle API", () => {
  let database: PulseDatabase;
  let app: ReturnType<typeof createApp>;
  let token: string;
  let listenerId: string;

  beforeEach(async () => {
    database = openDatabase(":memory:");
    seedDatabase(database);
    app = createApp({ database });

    const otp = await request(app).post("/auth/otp/request").send({
      phone: SEEDED_CALLER_PHONE,
    });
    const login = await request(app).post("/auth/otp/verify").send({
      phone: SEEDED_CALLER_PHONE,
      code: otp.body.devCode,
    });
    token = login.body.accessToken;

    const listeners = await request(app)
      .get("/calls/listeners")
      .set("Authorization", `Bearer ${token}`);
    listenerId = listeners.body.listeners[0].id;
  });

  afterEach(() => database.close());

  const topUp = async (amountPaise = 500) =>
    request(app)
      .post("/wallet/topups")
      .set("Authorization", `Bearer ${token}`)
      .set("Idempotency-Key", randomUUID())
      .send({ amountPaise });

  const startCall = (key: string) =>
    request(app)
      .post("/calls")
      .set("Authorization", `Bearer ${token}`)
      .set("Idempotency-Key", key)
      .send({ listenerId });

  it("rejects a call when the wallet has no balance", async () => {
    const response = await startCall(randomUUID());
    expect(response.status).toBe(409);
    expect(response.body.error.code).toBe("INSUFFICIENT_BALANCE");
  });

  it("starts a call and charges the first minute", async () => {
    await topUp();
    const response = await startCall(randomUUID());

    expect(response.status).toBe(201);
    expect(response.body.status).toBe("ACTIVE");
    expect(response.body.listener.name).toBe("Asha");
    expect(response.body.balancePaise).toBe(400);

    const charges = database
      .prepare("SELECT COUNT(*) AS count FROM wallet_transactions WHERE type = 'CALL_CHARGE'")
      .get() as { count: number };
    expect(charges.count).toBe(1);
  });

  it("replays a repeated start request without another call or charge", async () => {
    await topUp();
    const key = randomUUID();
    const first = await startCall(key);
    const replay = await startCall(key);

    expect(replay.status).toBe(201);
    expect(replay.body.id).toBe(first.body.id);
    expect(replay.body.balancePaise).toBe(400);
    expect(replay.body.idempotentReplay).toBe(true);

    const result = database
      .prepare(
        `SELECT
           (SELECT COUNT(*) FROM calls) AS calls,
           (SELECT COUNT(*) FROM wallet_transactions WHERE type = 'CALL_CHARGE') AS charges`,
      )
      .get() as { calls: number; charges: number };
    expect(result).toEqual({ calls: 1, charges: 1 });
  });

  it("ends an active call safely when the request is repeated", async () => {
    await topUp();
    const started = await startCall(randomUUID());
    const end = () =>
      request(app)
        .post(`/calls/${started.body.id}/end`)
        .set("Authorization", `Bearer ${token}`);

    const first = await end();
    const replay = await end();

    expect(first.body).toMatchObject({ status: "ENDED", endReason: "USER_ENDED" });
    expect(replay.body).toMatchObject({
      status: "ENDED",
      endReason: "USER_ENDED",
      idempotentReplay: true,
    });
  });
});

