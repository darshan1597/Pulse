import { randomUUID } from "node:crypto";
import type { PulseDatabase } from "../database/index.js";
import { AppError } from "../errors/app-error.js";

interface WalletRow {
  id: string;
  user_id: string;
  balance_paise: number;
  updated_at: string;
}

interface TopUpTransactionRow {
  wallet_id: string;
  amount_paise: number;
  balance_after_paise: number;
}

export class WalletService {
  constructor(private readonly database: PulseDatabase) {}

  getWallet(userId: string) {
    const wallet = this.findWallet(userId);
    if (!wallet) {
      throw new AppError(404, "WALLET_NOT_FOUND", "No wallet exists for this user");
    }

    return this.toResponse(wallet);
  }

  topUp(userId: string, amountPaise: number, idempotencyKey: string) {
    const applyTopUp = this.database.transaction(() => {
      const wallet = this.findWallet(userId);
      if (!wallet) {
        throw new AppError(404, "WALLET_NOT_FOUND", "No wallet exists for this user");
      }

      const existing = this.database
        .prepare(
          `SELECT wallet_id, amount_paise, balance_after_paise
           FROM wallet_transactions
           WHERE idempotency_key = ? AND type = 'TOP_UP'`,
        )
        .get(idempotencyKey) as TopUpTransactionRow | undefined;

      if (existing) {
        if (existing.wallet_id !== wallet.id || existing.amount_paise !== amountPaise) {
          throw new AppError(
            409,
            "IDEMPOTENCY_KEY_CONFLICT",
            "This idempotency key was already used for a different top-up",
          );
        }

        return {
          balancePaise: existing.balance_after_paise,
          currency: "INR" as const,
          creditedAmountPaise: existing.amount_paise,
          idempotentReplay: true,
        };
      }

      const updatedAt = new Date().toISOString();
      this.database
        .prepare(
          `UPDATE wallets
           SET balance_paise = balance_paise + ?, updated_at = ?
           WHERE id = ?`,
        )
        .run(amountPaise, updatedAt, wallet.id);

      const updatedWallet = this.database
        .prepare("SELECT id, user_id, balance_paise, updated_at FROM wallets WHERE id = ?")
        .get(wallet.id) as WalletRow;

      this.database
        .prepare(
          `INSERT INTO wallet_transactions (
             id, wallet_id, type, amount_paise, balance_after_paise,
             call_id, minute_index, idempotency_key, created_at
           ) VALUES (?, ?, 'TOP_UP', ?, ?, NULL, NULL, ?, ?)`,
        )
        .run(
          randomUUID(),
          wallet.id,
          amountPaise,
          updatedWallet.balance_paise,
          idempotencyKey,
          updatedAt,
        );

      return {
        balancePaise: updatedWallet.balance_paise,
        currency: "INR" as const,
        creditedAmountPaise: amountPaise,
        idempotentReplay: false,
      };
    });

    return applyTopUp();
  }

  private findWallet(userId: string) {
    return this.database
      .prepare(
        "SELECT id, user_id, balance_paise, updated_at FROM wallets WHERE user_id = ?",
      )
      .get(userId) as WalletRow | undefined;
  }

  private toResponse(wallet: WalletRow) {
    return {
      balancePaise: wallet.balance_paise,
      currency: "INR" as const,
      updatedAt: wallet.updated_at,
    };
  }
}

