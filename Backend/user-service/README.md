# LuxeRetail User Service

Spring Boot service for customer accounts, authentication, profiles, and account roles. It owns the `luxeretail_users` PostgreSQL database and listens on port `8081` by default.

## Configuration

Set these environment variables before starting the service:

| Variable | Purpose |
| --- | --- |
| `DB_PASSWORD` | Password for the `user_service` PostgreSQL account. Also required by `Backend/docker-compose.yml`. |
| `JWT_SECRET` | Secret used to sign access tokens; provide at least 32 UTF-8 bytes. |

`DB_URL`, `DB_USERNAME`, and `PORT` can override the local connection defaults. Access tokens expire after 15 minutes.

To create or promote the initial administrator, set both `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` for startup. A new account is created with a hashed password; an existing account is promoted and keeps its current password. Remove these variables from the runtime configuration after bootstrap; registration always creates a `CUSTOMER` account.

## API

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| `POST` | `/api/users/register` | Public | Register a customer account. |
| `POST` | `/api/users/login` | Public | Sign in and receive a bearer JWT. |
| `GET` | `/api/users/me` | Authenticated | Read the signed-in user's profile. |
| `PUT` | `/api/users/me` | Authenticated | Update first name, last name, and phone. |
| `PUT` | `/api/users/me/password` | Authenticated | Change password; returns `204 No Content`. |
| `GET` | `/api/admin/users` | `ADMIN` | List accounts with Spring pagination parameters. |
| `GET` | `/api/admin/users/{id}` | `ADMIN` | Read an account profile. |
| `PATCH` | `/api/admin/users/{id}/role` | `ADMIN` | Set `CUSTOMER` or `ADMIN` role. |

Send protected requests with `Authorization: Bearer <token>`. Passwords are BCrypt-hashed, profile responses omit password hashes, and user roles are loaded from the user database for each authenticated request.
