import type { RequestHandler } from "express";
import { z } from "zod";
import type { AuthenticatedRequest } from "../middleware/authenticate.js";
import type { AuthService } from "../services/auth.service.js";

const phoneSchema = z.string().trim().regex(/^\+[1-9]\d{7,14}$/, "Use an E.164 phone number");

const requestOtpSchema = z.object({
  phone: phoneSchema,
});

const verifyOtpSchema = z.object({
  phone: phoneSchema,
  code: z.string().regex(/^\d{6}$/, "OTP must contain six digits"),
});

export const createAuthController = (authService: AuthService) => {
  const requestOtp: RequestHandler = (request, response) => {
    const input = requestOtpSchema.parse(request.body);
    response.status(200).json(authService.requestOtp(input.phone));
  };

  const verifyOtp: RequestHandler = (request, response) => {
    const input = verifyOtpSchema.parse(request.body);
    response.status(200).json(authService.verifyOtp(input.phone, input.code));
  };

  const getCurrentUser: RequestHandler = (request, response) => {
    response.status(200).json({ user: (request as AuthenticatedRequest).auth });
  };

  return { requestOtp, verifyOtp, getCurrentUser };
};

