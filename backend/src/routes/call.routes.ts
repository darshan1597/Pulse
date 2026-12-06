import { Router } from "express";
import { createCallController } from "../controllers/call.controller.js";
import { createAuthenticate } from "../middleware/authenticate.js";
import type { AuthService } from "../services/auth.service.js";
import type { CallService } from "../services/call.service.js";

export const createCallRouter = (authService: AuthService, callService: CallService) => {
  const router = Router();
  const authenticate = createAuthenticate(authService);
  const controller = createCallController(callService);

  router.use(authenticate);
  router.get("/listeners", controller.listListeners);
  router.post("/", controller.startCall);
  router.get("/:id", controller.getCall);
  router.post("/:id/heartbeat", controller.heartbeat);
  router.post("/:id/end", controller.endCall);

  return router;
};

