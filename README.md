# Pulse

Pulse is a compact paid audio-call assessment project. It contains an Android client built with Kotlin and Jetpack Compose and a Node.js/TypeScript REST API. Media is intentionally mocked; the backend will be authoritative for wallet balances, call state, and per-minute billing.

The Android client includes mock OTP sign-in plus server-backed home and wallet screens. Wallet top-ups are mock transactions and do not process real payments.
Its mock call flow uses server-authoritative start, heartbeat, billing, automatic balance termination, and end-call APIs; no audio media is transmitted.

## Project status

Phase 1 establishes the two application foundations:

- `backend/`: TypeScript, Express, validation, error handling, and a health endpoint.
- `android/`: Kotlin, Jetpack Compose, Material 3, and Navigation Compose.

SQLite persistence, seeded assessment accounts, mock OTP authentication, wallet
operations, and server-authoritative call billing are in place.

## Call policy

The server debits the first ₹1 minute when a call starts. Call-start requests
require an idempotency key, and repeated requests with the same key return the
original call without creating another charge. Media remains mocked.

While a call is active, the client sends `POST /calls/:id/heartbeat` approximately
every 15 seconds. The server calculates elapsed time from its own clock, charges
each newly started minute once, catches up missed minutes after connectivity loss,
and ends the call when the balance reaches zero.

Billing tests use an injected clock, so minute boundaries and delayed heartbeats
are verified deterministically without waiting in real time.

## Wallet API conventions

Money is represented as integer paise. For example, a mock top-up of ₹5 uses:

```http
POST /wallet/topups
Authorization: Bearer <access-token>
Idempotency-Key: <unique-value>
Content-Type: application/json

{"amountPaise":500}
```

Reusing the same idempotency key with the same request returns the original top-up
result without crediting the wallet twice.

## Repository layout

```text
Pulse/
|- android/       Android application
|- backend/       Node.js and TypeScript API
|- NOTES.md       Engineering decisions and implementation notes
`- README.md
```

## Backend quick start

Requirements: Node.js 22 or newer.

```bash
cd backend
npm install
copy .env.example .env
npm run dev
```

The health endpoint is available at `http://localhost:3000/health`.

### Backend source layout

```text
backend/src/
|- config/        Environment and application configuration
|- controllers/   HTTP request and response handling
|- database/      SQLite connection, schema, and seed data
|- middleware/    Shared Express middleware
|- routes/        Endpoint definitions and controller wiring
|- app.ts         Express application composition
`- server.ts      Process entry point and network listener
```

As features are added, `services/` will contain billing and other business rules,
while controllers will remain thin and will not contain billing logic.

```bash
npm run typecheck
npm test
npm run build
```

## Android quick start

Open the `android` directory in Android Studio, allow Gradle synchronization to finish, and run the `app` configuration on an emulator or Android device running Android 8.0 or newer.

Detailed setup, seeded accounts, API documentation, and demo instructions will be added as their related features are implemented.

### Android backend connection

The debug app defaults to `http://10.0.2.2:3000/`, which maps an Android emulator
to the backend running on the development computer. For a USB-connected phone,
set `pulse.apiBaseUrl=http://127.0.0.1:3000/` in ignored `android/local.properties`
and run `adb reverse tcp:3000 tcp:3000`. Start the backend before requesting an OTP.

