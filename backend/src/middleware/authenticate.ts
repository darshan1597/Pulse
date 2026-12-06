import type { Request, RequestHandler } from "express";
import { AppError } from "../errors/app-error.js";
import type { AuthService, AuthTokenPayload } from "../services/auth.service.js";

export interface AuthenticatedRequest extends Request {
  auth: AuthTokenPayload;
}

export const createAuthenticate = (authService: AuthService): RequestHandler => {
  return (request, _response, next) => {
    try {
      const authorization = request.header("authorization");
      const [scheme, token] = authorization?.split(" ") ?? [];

      if (scheme !== "Bearer" || !token) {
        throw new AppError(401, "AUTHENTICATION_REQUIRED", "A Bearer access token is required");
      }

      (request as AuthenticatedRequest).auth = authService.verifyAccessToken(token);
      next();
    } catch (error) {
      next(error);
    }
  };
};

