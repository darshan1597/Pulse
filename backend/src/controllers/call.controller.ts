import type { RequestHandler } from "express";
import { z } from "zod";
import { AppError } from "../errors/app-error.js";
import type { AuthenticatedRequest } from "../middleware/authenticate.js";
import type { CallService } from "../services/call.service.js";

const startCallSchema = z.object({
  listenerId: z.string().uuid(),
});

const callParamsSchema = z.object({
  id: z.string().uuid(),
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

export const createCallController = (callService: CallService) => {
  const listListeners: RequestHandler = (_request, response) => {
    response.status(200).json(callService.listListeners());
  };

  const startCall: RequestHandler = (request, response) => {
    const { userId } = (request as AuthenticatedRequest).auth;
    const { listenerId } = startCallSchema.parse(request.body);
    const idempotencyKey = readIdempotencyKey(request.header("idempotency-key"));
    response.status(201).json(callService.startCall(userId, listenerId, idempotencyKey));
  };

  const getCall: RequestHandler = (request, response) => {
    const { userId } = (request as AuthenticatedRequest).auth;
    const { id } = callParamsSchema.parse(request.params);
    response.status(200).json(callService.getCall(userId, id));
  };

  const endCall: RequestHandler = (request, response) => {
    const { userId } = (request as AuthenticatedRequest).auth;
    const { id } = callParamsSchema.parse(request.params);
    response.status(200).json(callService.endCall(userId, id));
  };

  const heartbeat: RequestHandler = (request, response) => {
    const { userId } = (request as AuthenticatedRequest).auth;
    const { id } = callParamsSchema.parse(request.params);
    response.status(200).json(callService.heartbeat(userId, id));
  };

  return { listListeners, startCall, getCall, endCall, heartbeat };
};

