# Security

This repository is an educational demonstration. The included Docker Compose file exposes the database and API on local host ports and starts the backend with the `dev` profile. It is **not** a production deployment recipe.

## Secrets and accounts

- Never commit `.env`, API keys, passwords, tokens, database dumps or personal inspection records.
- `.env.example` intentionally contains no usable passwords or JWT signing key. Set unique values in your ignored `.env` before running the stack.
- Optional bootstrap accounts and fictional demo records must remain disabled outside local development.
- Use a secret manager and an isolated database account for any real deployment.

## Application boundaries

- Passwords are hashed with BCrypt. JWT access tokens are short-lived; refresh token hashes are stored server-side and rotated.
- The public API exposes only public inspection notes and results, not private officer notes or staff identities.
- The optional external AI provider receives shareable inspection details only. The official numeric score is calculated locally and is not delegated to AI.

An internet-facing deployment would need a separate review of TLS, network access, CORS, rate limiting, content security policy, secret rotation, logging, monitoring, backups and privacy obligations.

## Reporting a vulnerability

Please use GitHub's private vulnerability reporting feature for this repository if it is enabled. Otherwise contact the repository owner privately; do not post sensitive exploit details in a public issue.
