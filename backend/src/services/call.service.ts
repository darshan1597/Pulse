import { randomUUID } from "node:crypto";
import type { PulseDatabase } from "../database/index.js";
import { AppError } from "../errors/app-error.js";

const RATE_PER_MINUTE_PAISE = 100;

interface CallRow {
  id: string;
  caller_id: string;
  listener_id: string;
  listener_name: string;
  status: "ACTIVE" | "ENDED";
  rate_per_minute_paise: number;
  started_at: string;
  ended_at: string | null;
  end_reason: "USER_ENDED" | "INSUFFICIENT_BALANCE" | null;
  start_idempotency_key: string;
}

interface WalletRow {
  id: string;
  balance_paise: number;
}

interface ListenerRow {
  id: string;
  name: string;
}

export class CallService {
  constructor(
    private readonly database: PulseDatabase,
    private readonly now: () => Date = () => new Date(),
  ) {}

  listListeners() {
    const listeners = this.database
      .prepare("SELECT id, name FROM users WHERE role = 'LISTENER' ORDER BY name")
      .all() as ListenerRow[];

    return { listeners };
  }

  startCall(callerId: string, listenerId: string, idempotencyKey: string) {
    const start = this.database.transaction(() => {
      const replay = this.findCallByStartKey(idempotencyKey);
      if (replay) {
        if (replay.caller_id !== callerId || replay.listener_id !== listenerId) {
          throw new AppError(
            409,
            "IDEMPOTENCY_KEY_CONFLICT",
            "This idempotency key was already used for a different call",
          );
        }
        return this.toResponse(replay, this.getWallet(callerId).balance_paise, true);
      }

      const listener = this.database
        .prepare("SELECT id, name FROM users WHERE id = ? AND role = 'LISTENER'")
        .get(listenerId) as ListenerRow | undefined;
      if (!listener) {
        throw new AppError(404, "LISTENER_NOT_FOUND", "The listener does not exist");
      }

      const activeCall = this.database
        .prepare("SELECT id FROM calls WHERE caller_id = ? AND status = 'ACTIVE'")
        .get(callerId);
      if (activeCall) {
        throw new AppError(409, "CALL_ALREADY_ACTIVE", "The caller already has an active call");
      }

      const wallet = this.getWallet(callerId);
      if (wallet.balance_paise < RATE_PER_MINUTE_PAISE) {
        throw new AppError(
          409,
          "INSUFFICIENT_BALANCE",
          "At least ₹1 is required to start a call",
        );
      }

      const callId = randomUUID();
      const startedAt = this.now().toISOString();
      const balanceAfter = wallet.balance_paise - RATE_PER_MINUTE_PAISE;
      const endsImmediately = balanceAfter === 0;

      this.database
        .prepare(
          `INSERT INTO calls (
             id, caller_id, listener_id, status, rate_per_minute_paise,
             started_at, ended_at, end_reason, start_idempotency_key
           ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`,
        )
        .run(
          callId,
          callerId,
          listenerId,
          endsImmediately ? "ENDED" : "ACTIVE",
          RATE_PER_MINUTE_PAISE,
          startedAt,
          endsImmediately ? startedAt : null,
          endsImmediately ? "INSUFFICIENT_BALANCE" : null,
          idempotencyKey,
        );

      this.database
        .prepare("UPDATE wallets SET balance_paise = ?, updated_at = ? WHERE id = ?")
        .run(balanceAfter, startedAt, wallet.id);

      this.database
        .prepare(
          `INSERT INTO wallet_transactions (
             id, wallet_id, type, amount_paise, balance_after_paise,
             call_id, minute_index, idempotency_key, created_at
           ) VALUES (?, ?, 'CALL_CHARGE', ?, ?, ?, 0, ?, ?)`,
        )
        .run(
          randomUUID(),
          wallet.id,
          RATE_PER_MINUTE_PAISE,
          balanceAfter,
          callId,
          `call:${callId}:minute:0`,
          startedAt,
        );

      const call = this.findCall(callId);
      if (!call) {
        throw new Error("Created call could not be loaded");
      }

      return this.toResponse(call, balanceAfter, false);
    });

    return start();
  }

  getCall(callerId: string, callId: string) {
    const call = this.requireOwnedCall(callerId, callId);
    return this.toResponse(call, this.getWallet(callerId).balance_paise, false);
  }

  endCall(callerId: string, callId: string) {
    const end = this.database.transaction(() => {
      const call = this.requireOwnedCall(callerId, callId);
      const wallet = this.getWallet(callerId);

      if (call.status === "ENDED") {
        return this.toResponse(call, wallet.balance_paise, true);
      }

      const endedAt = this.now().toISOString();
      this.database
        .prepare(
          `UPDATE calls
           SET status = 'ENDED', ended_at = ?, end_reason = 'USER_ENDED'
           WHERE id = ? AND status = 'ACTIVE'`,
        )
        .run(endedAt, callId);

      const endedCall = this.findCall(callId);
      if (!endedCall) {
        throw new Error("Ended call could not be loaded");
      }

      return this.toResponse(endedCall, wallet.balance_paise, false);
    });

    return end();
  }

  private requireOwnedCall(callerId: string, callId: string) {
    const call = this.findCall(callId);
    if (!call || call.caller_id !== callerId) {
      throw new AppError(404, "CALL_NOT_FOUND", "The call does not exist");
    }
    return call;
  }

  private findCall(callId: string) {
    return this.database
      .prepare(
        `SELECT calls.*, users.name AS listener_name
         FROM calls
         JOIN users ON users.id = calls.listener_id
         WHERE calls.id = ?`,
      )
      .get(callId) as CallRow | undefined;
  }

  private findCallByStartKey(idempotencyKey: string) {
    return this.database
      .prepare(
        `SELECT calls.*, users.name AS listener_name
         FROM calls
         JOIN users ON users.id = calls.listener_id
         WHERE calls.start_idempotency_key = ?`,
      )
      .get(idempotencyKey) as CallRow | undefined;
  }

  private getWallet(callerId: string) {
    const wallet = this.database
      .prepare("SELECT id, balance_paise FROM wallets WHERE user_id = ?")
      .get(callerId) as WalletRow | undefined;
    if (!wallet) {
      throw new AppError(404, "WALLET_NOT_FOUND", "No wallet exists for this caller");
    }
    return wallet;
  }

  private toResponse(call: CallRow, balancePaise: number, idempotentReplay: boolean) {
    const referenceTime = call.ended_at ? new Date(call.ended_at) : this.now();
    const elapsedSeconds = Math.max(
      0,
      Math.floor((referenceTime.getTime() - new Date(call.started_at).getTime()) / 1000),
    );

    return {
      id: call.id,
      callerId: call.caller_id,
      listener: {
        id: call.listener_id,
        name: call.listener_name,
      },
      status: call.status,
      ratePerMinutePaise: call.rate_per_minute_paise,
      startedAt: call.started_at,
      endedAt: call.ended_at,
      endReason: call.end_reason,
      elapsedSeconds,
      balancePaise,
      currency: "INR" as const,
      idempotentReplay,
    };
  }
}

