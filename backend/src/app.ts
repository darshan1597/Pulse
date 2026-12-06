import cors from "cors";
import express from "express";
import { errorHandler, notFoundHandler } from "./middleware/error-handler.js";
import { healthRouter } from "./routes/health.routes.js";
import { createAuthRouter } from "./routes/auth.routes.js";
import { AuthService } from "./services/auth.service.js";
import { WalletService } from "./services/wallet.service.js";
import type { PulseDatabase } from "./database/index.js";
import { env } from "./config/env.js";
import { createWalletRouter } from "./routes/wallet.routes.js";
import { CallService } from "./services/call.service.js";
import { createCallRouter } from "./routes/call.routes.js";

interface AppOptions {
  database: PulseDatabase;
  now?: () => Date;
}

export const createApp = ({ database, now }: AppOptions) => {
  const app = express();
  const authService = new AuthService(database, {
    jwtSecret: env.JWT_SECRET,
    otpSecret: env.OTP_SECRET,
    exposeDevCode: env.NODE_ENV !== "production",
  });
  const walletService = new WalletService(database);
  const callService = new CallService(database, now);

  app.disable("x-powered-by");
  app.use(cors());
  app.use(express.json({ limit: "32kb" }));

  app.use("/health", healthRouter);
  app.use("/auth", createAuthRouter(authService));
  app.use("/wallet", createWalletRouter(authService, walletService));
  app.use("/calls", createCallRouter(authService, callService));

  app.use(notFoundHandler);
  app.use(errorHandler);

  return app;
};

