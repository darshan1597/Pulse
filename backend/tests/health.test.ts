import request from "supertest";
import { describe, expect, it } from "vitest";
import { createApp } from "../src/app.js";
import { openDatabase, type PulseDatabase } from "../src/database/index.js";

describe("GET /health", () => {
  it("reports that the API is available", async () => {
    const database: PulseDatabase = openDatabase(":memory:");
    const response = await request(createApp({ database })).get("/health");
    database.close();

    expect(response.status).toBe(200);
    expect(response.body).toEqual({ status: "ok" });
  });
});

