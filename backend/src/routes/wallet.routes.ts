import { Router } from "express";
import { createWalletController } from "../controllers/wallet.controller.js";
import { createAuthenticate } from "../middleware/authenticate.js";
import type { AuthService } from "../services/auth.service.js";
import type { WalletService } from "../services/wallet.service.js";

export const createWalletRouter = (
  authService: AuthService,
  walletService: WalletService,
) => {
  const router = Router();
  const authenticate = createAuthenticate(authService);
  const controller = createWalletController(walletService);

  router.use(authenticate);
  router.get("/", controller.getWallet);
  router.post("/topups", controller.topUp);

  return router;
};

