import type { RequestHandler } from "express";
import { z } from "zod";
import { AppError } from "../errors/app-error.js";
import type { AuthenticatedRequest } from "../middleware/authenticate.js";
import type { WalletService } from "../services/wallet.service.js";

const topUpSchema = z.object({
  amountPaise: z
    .number()
    .int()
    .min(100)
    .max(100_000)
    .refine((amount) => amount % 100 === 0, "Top-ups must be in whole rupees"),
});

const readIdempotencyKey = (value: string | undefined) => {
  const result = z.string().trim().min(8).max(100).safeParse(value);
  if (!result.success) {
    throw new AppError(
      400,
      "INVALID_IDEMPOTENCY_KEY",
      "A unique Idempotency-Key header between 8 and 100 characters is required",
    );
  }
  return result.data;
};

export const createWalletController = (walletService: WalletService) => {
  const getWallet: RequestHandler = (request, response) => {
    const { userId } = (request as AuthenticatedRequest).auth;
    response.status(200).json(walletService.getWallet(userId));
  };

  const topUp: RequestHandler = (request, response) => {
    const { userId } = (request as AuthenticatedRequest).auth;
    const { amountPaise } = topUpSchema.parse(request.body);
    const idempotencyKey = readIdempotencyKey(request.header("idempotency-key"));

    response.status(200).json(walletService.topUp(userId, amountPaise, idempotencyKey));
  };

  return { getWallet, topUp };
};

