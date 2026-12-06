import request from "supertest";
import { afterEach, beforeEach, describe, expect, it } from "vitest";
import { createApp } from "../src/app.js";
import {
  openDatabase,
  seedDatabase,
  SEEDED_CALLER_PHONE,
  type PulseDatabase,
} from "../src/database/index.js";

describe("OTP authentication", () => {
  let database: PulseDatabase;
  let app: ReturnType<typeof createApp>;

  beforeEach(() => {
    database = openDatabase(":memory:");
    seedDatabase(database);
    app = createApp({ database });
  });

  afterEach(() => {
    database.close();
  });

  const requestCode = async () => {
    const response = await request(app).post("/auth/otp/request").send({
      phone: SEEDED_CALLER_PHONE,
    });

    expect(response.status).toBe(200);
    expect(response.body.devCode).toMatch(/^\d{6}$/);
    return response.body.devCode as string;
  };

  it("returns a development OTP and verifies it", async () => {
    const code = await requestCode();
    const response = await request(app).post("/auth/otp/verify").send({
      phone: SEEDED_CALLER_PHONE,
      code,
    });

    expect(response.status).toBe(200);
    expect(response.body.accessToken).toEqual(expect.any(String));
    expect(response.body.user.phone).toBe(SEEDED_CALLER_PHONE);
  });

  it("rejects an incorrect OTP", async () => {
    await requestCode();
    const response = await request(app).post("/auth/otp/verify").send({
      phone: SEEDED_CALLER_PHONE,
      code: "000000",
    });

    expect(response.status).toBe(401);
    expect(response.body.error.code).toBe("INVALID_OTP");
  });

  it("rejects an expired OTP", async () => {
    const code = await requestCode();
    database.prepare("UPDATE otp_codes SET expires_at = ?").run("2000-01-01T00:00:00.000Z");

    const response = await request(app).post("/auth/otp/verify").send({
      phone: SEEDED_CALLER_PHONE,
      code,
    });

    expect(response.status).toBe(401);
    expect(response.body.error.code).toBe("OTP_EXPIRED");
  });

  it("does not allow an OTP to be reused", async () => {
    const code = await requestCode();
    const payload = { phone: SEEDED_CALLER_PHONE, code };

    expect((await request(app).post("/auth/otp/verify").send(payload)).status).toBe(200);
    const reuse = await request(app).post("/auth/otp/verify").send(payload);

    expect(reuse.status).toBe(401);
    expect(reuse.body.error.code).toBe("INVALID_OTP");
  });

  it("protects authenticated endpoints", async () => {
    const withoutToken = await request(app).get("/auth/me");
    expect(withoutToken.status).toBe(401);
    expect(withoutToken.body.error.code).toBe("AUTHENTICATION_REQUIRED");

    const code = await requestCode();
    const login = await request(app).post("/auth/otp/verify").send({
      phone: SEEDED_CALLER_PHONE,
      code,
    });
    const withToken = await request(app)
      .get("/auth/me")
      .set("Authorization", `Bearer ${login.body.accessToken}`);

    expect(withToken.status).toBe(200);
    expect(withToken.body.user.phone).toBe(SEEDED_CALLER_PHONE);
  });
});

