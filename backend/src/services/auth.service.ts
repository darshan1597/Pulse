import { createHmac, randomInt, randomUUID, timingSafeEqual } from "node:crypto";
import jwt from "jsonwebtoken";
import { AppError } from "../errors/app-error.js";
import type { PulseDatabase } from "../database/index.js";

const OTP_EXPIRY_MS = 5 * 60 * 1000;
const ACCESS_TOKEN_EXPIRY = "1h";

interface UserRow {
  id: string;
  phone: string;
  name: string;
  role: "CALLER" | "LISTENER";
}

interface OtpRow {
  id: string;
  code_hash: string;
  expires_at: string;
  used_at: string | null;
}

export interface AuthTokenPayload {
  userId: string;
  phone: string;
  name: string;
  role: "CALLER" | "LISTENER";
}

interface AuthServiceOptions {
  jwtSecret: string;
  otpSecret: string;
  exposeDevCode: boolean;
  now?: () => Date;
  generateCode?: () => string;
}

export class AuthService {
  private readonly now: () => Date;
  private readonly generateCode: () => string;

  constructor(
    private readonly database: PulseDatabase,
    private readonly options: AuthServiceOptions,
  ) {
    this.now = options.now ?? (() => new Date());
    this.generateCode = options.generateCode ?? (() => randomInt(100_000, 1_000_000).toString());
  }

  requestOtp(phone: string) {
    const user = this.findUserByPhone(phone);
    if (!user) {
      throw new AppError(404, "USER_NOT_FOUND", "No seeded user exists for this phone number");
    }

    const now = this.now();
    const code = this.generateCode();
    const expiresAt = new Date(now.getTime() + OTP_EXPIRY_MS);

    const saveOtp = this.database.transaction(() => {
      this.database
        .prepare("UPDATE otp_codes SET used_at = ? WHERE phone = ? AND used_at IS NULL")
        .run(now.toISOString(), phone);

      this.database
        .prepare(
          `INSERT INTO otp_codes (id, phone, code_hash, expires_at, used_at, created_at)
           VALUES (?, ?, ?, ?, NULL, ?)`,
        )
        .run(
          randomUUID(),
          phone,
          this.hashCode(phone, code),
          expiresAt.toISOString(),
          now.toISOString(),
        );
    });

    saveOtp();

    return {
      message: "OTP generated for mock SMS delivery",
      expiresInSeconds: OTP_EXPIRY_MS / 1000,
      ...(this.options.exposeDevCode ? { devCode: code } : {}),
    };
  }

  verifyOtp(phone: string, code: string) {
    const verify = this.database.transaction(() => {
      const user = this.findUserByPhone(phone);
      if (!user) {
        throw new AppError(401, "INVALID_OTP", "The phone number or OTP is invalid");
      }

      const otp = this.database
        .prepare(
          `SELECT id, code_hash, expires_at, used_at
           FROM otp_codes
           WHERE phone = ?
           ORDER BY created_at DESC
           LIMIT 1`,
        )
        .get(phone) as OtpRow | undefined;

      if (!otp || otp.used_at !== null) {
        throw new AppError(401, "INVALID_OTP", "The phone number or OTP is invalid");
      }

      const now = this.now();
      if (new Date(otp.expires_at).getTime() <= now.getTime()) {
        throw new AppError(401, "OTP_EXPIRED", "The OTP has expired");
      }

      if (!this.matchesHash(this.hashCode(phone, code), otp.code_hash)) {
        throw new AppError(401, "INVALID_OTP", "The phone number or OTP is invalid");
      }

      const update = this.database
        .prepare("UPDATE otp_codes SET used_at = ? WHERE id = ? AND used_at IS NULL")
        .run(now.toISOString(), otp.id);

      if (update.changes !== 1) {
        throw new AppError(401, "INVALID_OTP", "The OTP has already been used");
      }

      const payload: AuthTokenPayload = {
        userId: user.id,
        phone: user.phone,
        name: user.name,
        role: user.role,
      };

      const accessToken = jwt.sign(payload, this.options.jwtSecret, {
        subject: user.id,
        expiresIn: ACCESS_TOKEN_EXPIRY,
      });

      return {
        accessToken,
        tokenType: "Bearer",
        expiresInSeconds: 60 * 60,
        user: payload,
      };
    });

    return verify();
  }

  verifyAccessToken(token: string): AuthTokenPayload {
    try {
      const decoded = jwt.verify(token, this.options.jwtSecret);
      if (
        typeof decoded === "string" ||
        typeof decoded.userId !== "string" ||
        typeof decoded.phone !== "string" ||
        typeof decoded.name !== "string" ||
        (decoded.role !== "CALLER" && decoded.role !== "LISTENER")
      ) {
        throw new Error("Invalid token payload");
      }

      return {
        userId: decoded.userId,
        phone: decoded.phone,
        name: decoded.name,
        role: decoded.role,
      };
    } catch {
      throw new AppError(401, "INVALID_TOKEN", "The access token is invalid or expired");
    }
  }

  private findUserByPhone(phone: string) {
    return this.database
      .prepare("SELECT id, phone, name, role FROM users WHERE phone = ?")
      .get(phone) as UserRow | undefined;
  }

  private hashCode(phone: string, code: string) {
    return createHmac("sha256", this.options.otpSecret).update(`${phone}:${code}`).digest("hex");
  }

  private matchesHash(actual: string, expected: string) {
    const actualBuffer = Buffer.from(actual, "hex");
    const expectedBuffer = Buffer.from(expected, "hex");
    return actualBuffer.length === expectedBuffer.length && timingSafeEqual(actualBuffer, expectedBuffer);
  }
}

