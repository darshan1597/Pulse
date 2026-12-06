import { Router } from "express";
import { createAuthController } from "../controllers/auth.controller.js";
import { createAuthenticate } from "../middleware/authenticate.js";
import type { AuthService } from "../services/auth.service.js";

export const createAuthRouter = (authService: AuthService) => {
  const router = Router();
  const controller = createAuthController(authService);
  const authenticate = createAuthenticate(authService);

  router.post("/otp/request", controller.requestOtp);
  router.post("/otp/verify", controller.verifyOtp);
  router.get("/me", authenticate, controller.getCurrentUser);

  return router;
};

