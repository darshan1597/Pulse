import cors from "cors";
import express from "express";
import { errorHandler, notFoundHandler } from "./middleware/error-handler.js";
import { healthRouter } from "./routes/health.routes.js";
import { createAuthRouter } from "./routes/auth.routes.js";
import { AuthService } from "./services/auth.service.js";
import type { PulseDatabase } from "./database/index.js";
import { env } from "./config/env.js";

interface AppOptions {
  database: PulseDatabase;
}

export const createApp = ({ database }: AppOptions) => {
  const app = express();
  const authService = new AuthService(database, {
    jwtSecret: env.JWT_SECRET,
    otpSecret: env.OTP_SECRET,
    exposeDevCode: env.NODE_ENV !== "production",
  });

  app.disable("x-powered-by");
  app.use(cors());
  app.use(express.json({ limit: "32kb" }));

  app.use("/health", healthRouter);
  app.use("/auth", createAuthRouter(authService));

  app.use(notFoundHandler);
  app.use(errorHandler);

  return app;
};

