# Authentication

## Account lifecycle
1. `register` creates a disabled account and emails a six digit code (15 minutes, 5 attempts).
2. `activate-account` enables it. `resend-activation` sends a new code, at most once a minute.

## Sessions
- `login` returns an access token (JWT, 1 hour) and a refresh token (7 days).
- `refresh-token` exchanges the refresh token once for a new pair; only its hash is stored.
- `logout` blacklists the access token and revokes the refresh tokens.
- Changing the password increments `users.token_version`, which revokes every access token.

## Forgotten password
- By link: `forgot-password`, then `reset-password` with the token (1 hour, single use).
- By code: `password-reset/mobile`, `verify-otp`, `confirm-otp` (5 minutes, 5 attempts).

Public endpoints never say whether an address is registered on a reset or resend, and are
rate limited. See `http-requests.http` for ready to run calls.
