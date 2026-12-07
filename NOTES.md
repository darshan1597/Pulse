# Engineering Notes

This file records decisions made while building Pulse. It will be updated alongside the implementation so the final submission reflects decisions and corrections that actually occurred.

## Initial decisions

- Android uses Kotlin and Jetpack Compose because it is an accepted native track in the assessment.
- The backend uses Node.js and straightforward TypeScript. Types will be kept readable and focused on API contracts and domain state.
- Real audio and video are outside the assignment scope; calls are represented as server-managed records.
- The backend, rather than the Android client, will own wallet balances and billing decisions.
- Backend routes, controllers, and services have separate responsibilities. Routes define endpoints, controllers translate HTTP input and output, and services will hold reusable business rules such as billing.
- SQLite is used for local persistence. Foreign keys, unique constraints, and transactions provide database-level protection for wallet and billing invariants.
- Money is stored as integer paise rather than floating-point rupees.
- Database seeding is idempotent and does not reset an existing caller balance when the server restarts.
- OTP codes expire after five minutes, become unusable when a newer code is requested, and are stored only as keyed hashes.
- Development responses expose the mock OTP for testing; production mode never includes it.
- Successful OTP verification returns a one-hour JWT access token.
- Wallet API amounts use integer paise. Mock top-ups require an idempotency key so a retried request cannot credit the wallet twice.
- The first ₹1 started minute is debited atomically when a call is created. A unique start idempotency key prevents double taps or retries from creating a second call or charge.
- Heartbeats never supply elapsed time or charge amounts. The server calculates the current minute from its own clock and uses a unique `(call_id, minute_index)` constraint to prevent duplicate debits.
- A delayed heartbeat bills each missing started minute in order and stops immediately when the wallet reaches zero.
- Billing tests use a controllable server clock. This keeps the tests fast while exercising exact 15-second, 61-second, delayed-heartbeat, and zero-balance behavior.
- Android uses the approved charcoal-and-peach spatial glass design. Compose uses gradients, borders, and elevation instead of expensive real-time background blur.
- The Android home and wallet screens read server-authoritative data; every mock top-up sends a newly generated idempotency key.
- The mock call UI sends a heartbeat every ten seconds. The server response remains authoritative for call status, billed minutes, and wallet balance.
- The Android emulator reaches the local backend through `10.0.2.2`; authentication tokens are persisted with Preferences DataStore.

## AI-assisted development note

AI tools are being used during development. A genuine AI-generated mistake and the manual correction will be documented here after one is encountered and verified; it will not be invented in advance.

