# Pulse

Pulse is a compact paid audio-call assessment project. It contains an Android client built with Kotlin and Jetpack Compose and a Node.js/TypeScript REST API. Media is intentionally mocked; the backend will be authoritative for wallet balances, call state, and per-minute billing.

The Android client includes mock OTP sign-in plus server-backed home and wallet screens. Wallet top-ups are mock transactions and do not process real payments.
Its mock call flow uses server-authoritative start, heartbeat, billing, automatic balance termination, and end-call APIs; no audio media is transmitted.

## Features

- Mock OTP login with a development-only OTP response
- SQLite persistence with seeded caller and listener accounts
- Authenticated wallet balance and idempotent mock top-ups
- Double-tap-safe calls to the seeded listener, Asha
- ₹1 server-authoritative billing per started minute
- Android login, home, wallet, active-call, and call-summary screens

No real SMS, payment, audio, WebRTC, or calling provider is used.

## Call policy

The server debits the first ₹1 minute when a call starts. That debit pays for the
complete first started minute: if the remaining balance becomes ₹0, the call stays
active through `00:59` and ends when the second minute cannot be funded. Call-start requests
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
|- README.md
```

## Test accounts

| Role | Phone | Notes |
|---|---|---|
| Caller | `+910000000001` | Enter `0000000001` in the Android app |
| Listener | `+910000000002` | Seeded as Asha and auto-accepts mock calls |

The caller starts at ₹0 on a new database. In development, the OTP request returns
a `devCode`, which is displayed on the Android OTP screen. Production mode never
returns this field.

## Backend quick start

Requirements: Node.js 22 or newer.

```bash
cd backend
npm install
copy .env.example .env
npm run dev
```

The health endpoint is available at `http://localhost:3000/health`.

The SQLite database is stored at `backend/data/pulse.db`. Replace the example JWT
and OTP secrets in the ignored `.env` file with two different long local values.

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

### Android backend connection

The debug app defaults to `http://10.0.2.2:3000/`, which maps an Android emulator
to the backend running on the development computer. For a USB-connected phone,
set `pulse.apiBaseUrl=http://127.0.0.1:3000/` in ignored `android/local.properties`
and run `adb reverse tcp:3000 tcp:3000`. Start the backend before requesting an OTP.

Build and install from PowerShell with:

```powershell
cd android
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

## Demo flow

1. Sign in with `0000000001` and the development OTP shown on screen.
2. Open Wallet and add ₹5 using the mock top-up.
3. Return Home and call Asha.
4. Observe elapsed time and the server-returned remaining balance.
5. Continue beyond `01:00` to demonstrate the second started-minute charge, or
   spend down to ₹1 to demonstrate automatic termination at the next boundary.
6. End the call and review the duration, charge, balance, and end reason.

Top-ups are mock credits only; no real payment is processed.

## API summary

Wallet and call endpoints require `Authorization: Bearer <access-token>`.

```text
POST /auth/otp/request
POST /auth/otp/verify
GET  /auth/me
GET  /wallet
POST /wallet/topups
GET  /calls/listeners
POST /calls
GET  /calls/:id
POST /calls/:id/heartbeat
POST /calls/:id/end
```

## Verification

```powershell
cd backend
npm run typecheck
npm test
npm run build
```

The automated suite covers duplicate heartbeats, a 61-second call, delayed
heartbeat catch-up, zero-balance termination, and the ₹1 `00:59`/`01:00` boundary.

## Scope

Refresh tokens, signed payment webhooks, listener search, real media, and platform
calling integrations are intentionally excluded. See `NOTES.md` for engineering
decisions and the documented AI-assisted correction.

