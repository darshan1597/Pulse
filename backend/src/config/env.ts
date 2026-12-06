import "dotenv/config";
import { z } from "zod";

const envSchema = z.object({
  NODE_ENV: z.enum(["development", "test", "production"]).default("development"),
  PORT: z.coerce.number().int().min(1).max(65_535).default(3000),
  DATABASE_PATH: z.string().min(1).default("data/pulse.db"),
  JWT_SECRET: z.string().min(24).default("pulse-local-jwt-secret-change-me"),
  OTP_SECRET: z.string().min(24).default("pulse-local-otp-secret-change-me"),
});

export const env = envSchema.parse(process.env);

