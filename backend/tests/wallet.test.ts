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

describe("wallet API", () => {
  let database: PulseDatabase;
  let app: ReturnType<typeof createApp>;
  let accessToken: string;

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
    accessToken = login.body.accessToken;
  });

  afterEach(() => {
    database.close();
  });

  const authenticated = () => ({ Authorization: `Bearer ${accessToken}` });

  it("returns the caller's initial zero balance", async () => {
    const response = await request(app).get("/wallet").set(authenticated());

    expect(response.status).toBe(200);
    expect(response.body.balancePaise).toBe(0);
    expect(response.body.currency).toBe("INR");
  });

  it("credits a mock top-up and records the transaction", async () => {
    const response = await request(app)
      .post("/wallet/topups")
      .set(authenticated())
      .set("Idempotency-Key", randomUUID())
      .send({ amountPaise: 500 });

    expect(response.status).toBe(200);
    expect(response.body).toMatchObject({
      balancePaise: 500,
      creditedAmountPaise: 500,
      idempotentReplay: false,
    });

    const transactionCount = database
      .prepare("SELECT COUNT(*) AS count FROM wallet_transactions WHERE type = 'TOP_UP'")
      .get() as { count: number };
    expect(transactionCount.count).toBe(1);
  });

  it("does not credit a retried top-up twice", async () => {
    const idempotencyKey = randomUUID();
    const sendTopUp = () =>
      request(app)
        .post("/wallet/topups")
        .set(authenticated())
        .set("Idempotency-Key", idempotencyKey)
        .send({ amountPaise: 500 });

    expect((await sendTopUp()).body.balancePaise).toBe(500);
    const replay = await sendTopUp();

    expect(replay.status).toBe(200);
    expect(replay.body.balancePaise).toBe(500);
    expect(replay.body.idempotentReplay).toBe(true);
  });

  it("rejects invalid top-up amounts and missing idempotency keys", async () => {
    const invalidAmount = await request(app)
      .post("/wallet/topups")
      .set(authenticated())
      .set("Idempotency-Key", randomUUID())
      .send({ amountPaise: 0 });
    expect(invalidAmount.status).toBe(400);

    const missingKey = await request(app)
      .post("/wallet/topups")
      .set(authenticated())
      .send({ amountPaise: 500 });
    expect(missingKey.status).toBe(400);
    expect(missingKey.body.error.code).toBe("INVALID_IDEMPOTENCY_KEY");
  });

  it("requires authentication", async () => {
    expect((await request(app).get("/wallet")).status).toBe(401);
    expect(
      (
        await request(app)
          .post("/wallet/topups")
          .set("Idempotency-Key", randomUUID())
          .send({ amountPaise: 500 })
      ).status,
    ).toBe(401);
  });
});

