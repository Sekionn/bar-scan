# bar-scan

Monorepo for the Bar Scan backend and integration documentation.

## Structure

- `src/` - Spring Boot modular monolith backend.
- `docs/mobile-integration-context.md` - mobile/frontend integration contract.
- `docs/frontend-flow-context.md` - real frontend flow contract.
- `docs/backend-contact-signup-context.md` - contact-based signup requirements.
- `docker-compose.yml` - local MySQL and RabbitMQ stack, plus backend.

## Hosted Signup Flow

The hosted public signup flow is contact/manual-payment based:

1. Frontend calls `POST /signup/contact`.
2. Backend stores a pending `CONTACT_REQUESTED` / `PENDING_APPROVAL` request and emails the super admin.
3. A super admin calls `POST /super/signup-requests/{signupId}/approve`.
4. Backend creates the company and first `ROLE_ADMIN` user, then queues a password-setup email.
5. The email link is one-time, expires after one hour, and opens the frontend password page.
6. Company admins can request a replacement link from the web login page.

The older `/signup/start` and `/payments/dev/**` flow is still available for local/dev payment experimentation and future payment-provider work.

## Access Model

- Companies own shops.
- Managerial users are company-scoped web users that can create shops and view/export company scan data.
- Shop admin users are shop-scoped users that can use phone and web flows and create scanner users.
- Scanner users are shop-scoped phone users.
- Product scan events are stored under the scanning user's shop and consolidated by shop/barcode.

## Local Run

Start infrastructure:

```powershell
.\scripts\setup-local-infra.cmd
```

Start backend:

```powershell
.\scripts\run-local.cmd
```
