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

describe("server-authoritative heartbeat billing", () => {
  let database: PulseDatabase;
  let app: ReturnType<typeof createApp>;
  let now: Date;
  let token: string;
  let listenerId: string;

  beforeEach(async () => {
    now = new Date("2026-12-06T10:00:00.000Z");
    database = openDatabase(":memory:");
    seedDatabase(database);
    app = createApp({ database, now: () => now });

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

  const auth = () => ({ Authorization: `Bearer ${token}` });

  const topUp = async (amountPaise: number) => {
    const response = await request(app)
      .post("/wallet/topups")
      .set(auth())
      .set("Idempotency-Key", randomUUID())
      .send({ amountPaise });
    expect(response.status).toBe(200);
  };

  const startCall = async () => {
    const response = await request(app)
      .post("/calls")
      .set(auth())
      .set("Idempotency-Key", randomUUID())
      .send({ listenerId });
    expect(response.status).toBe(201);
    return response.body as { id: string; balancePaise: number; billedMinutes: number };
  };

  const heartbeat = (callId: string) =>
    request(app).post(`/calls/${callId}/heartbeat`).set(auth());

  const advanceSeconds = (seconds: number) => {
    now = new Date(now.getTime() + seconds * 1000);
  };

  const chargeCount = (callId: string) => {
    const result = database
      .prepare(
        `SELECT COUNT(*) AS count
         FROM wallet_transactions
         WHERE call_id = ? AND type = 'CALL_CHARGE'`,
      )
      .get(callId) as { count: number };
    return result.count;
  };

  it("does not charge twice for heartbeats in the same minute", async () => {
    await topUp(500);
    const call = await startCall();
    expect(call.balancePaise).toBe(400);

    advanceSeconds(15);
    const first = await heartbeat(call.id);
    const duplicate = await heartbeat(call.id);

    expect(first.status).toBe(200);
    expect(duplicate.status).toBe(200);
    expect(first.body.balancePaise).toBe(400);
    expect(duplicate.body.balancePaise).toBe(400);
    expect(duplicate.body.billedMinutes).toBe(1);
    expect(chargeCount(call.id)).toBe(1);
  });

  it("charges two started minutes for a 61-second call", async () => {
    await topUp(500);
    const call = await startCall();

    advanceSeconds(61);
    const response = await heartbeat(call.id);

    expect(response.status).toBe(200);
    expect(response.body.balancePaise).toBe(300);
    expect(response.body.billedMinutes).toBe(2);
    expect(chargeCount(call.id)).toBe(2);
  });

  it("catches up every missing started minute after a delayed heartbeat", async () => {
    await topUp(500);
    const call = await startCall();

    advanceSeconds(181);
    const response = await heartbeat(call.id);

    expect(response.status).toBe(200);
    expect(response.body.status).toBe("ACTIVE");
    expect(response.body.balancePaise).toBe(100);
    expect(response.body.billedMinutes).toBe(4);
    expect(chargeCount(call.id)).toBe(4);
  });

  it("auto-ends at zero balance and never applies an extra debit", async () => {
    await topUp(200);
    const call = await startCall();
    expect(call.balancePaise).toBe(100);

    advanceSeconds(61);
    const ended = await heartbeat(call.id);

    expect(ended.status).toBe(200);
    expect(ended.body).toMatchObject({
      status: "ENDED",
      endReason: "INSUFFICIENT_BALANCE",
      balancePaise: 0,
      billedMinutes: 2,
    });
    expect(chargeCount(call.id)).toBe(2);

    advanceSeconds(120);
    const afterTermination = await heartbeat(call.id);

    expect(afterTermination.status).toBe(200);
    expect(afterTermination.body.balancePaise).toBe(0);
    expect(afterTermination.body.billedMinutes).toBe(2);
    expect(afterTermination.body.idempotentReplay).toBe(true);
    expect(chargeCount(call.id)).toBe(2);
  });

  it("keeps the paid first minute active when the initial charge reaches zero", async () => {
    await topUp(100);
    const call = await startCall();

    expect(call.balancePaise).toBe(0);
    expect(call.billedMinutes).toBe(1);

    advanceSeconds(59);
    const duringPaidMinute = await heartbeat(call.id);
    expect(duringPaidMinute.body).toMatchObject({
      status: "ACTIVE",
      balancePaise: 0,
      billedMinutes: 1,
    });

    advanceSeconds(1);
    const ended = await heartbeat(call.id);
    expect(ended.body).toMatchObject({
      status: "ENDED",
      endReason: "INSUFFICIENT_BALANCE",
      balancePaise: 0,
      billedMinutes: 1,
    });
    expect(chargeCount(call.id)).toBe(1);
  });
});

