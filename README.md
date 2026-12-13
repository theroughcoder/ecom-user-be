# ecom-user-be

User service for the ecom platform. It handles sign-up, sign-in and user profiles, and it **issues the
login tokens (JWT)** that every other service checks.

- Spring Boot 3.4, Java 21, Spring Security, PostgreSQL (`ecom_user` database)
- Port **8081**

## Login tokens

On sign-in, the service returns a token signed with HS256 using `JWT_KEY`:

| Claim | Value |
|---|---|
| `sub` | the user's email (other services use it as the user id) |
| `roles` | the user's authorities (currently always empty, see below) |
| `exp` | 24 hours after sign-in |

product-be and order-be verify the token with the same `JWT_KEY`, so the key must be identical across
services. It must be base64 of exactly 32 random bytes (`openssl rand -base64 32`). A longer key makes
the signer switch to HS384 or HS512, and the other services then reject every token.

## API

Public: `POST /api/users/signup`, `POST /api/users/signin` and `POST /api/auth/token`. Everything else needs
`Authorization: Bearer <token>`.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/users/signup` | Create an account. Returns the user and a token. |
| POST | `/api/users/signin` | Sign in. Returns the user and a token. |
| POST | `/api/auth/token` | Get a token |
| PUT | `/api/users/profileupdate` | Update a profile (the user `id` is taken from the request body) |
| GET | `/api/users` | List users (admin screen) |
| GET | `/api/users/{userId}` | One user |
| PUT | `/api/users/{userId}` | Update a user |
| DELETE | `/api/users/{userId}` | Delete a user |
| GET | `/api/users/count` | Number of users (admin dashboard) |
| POST | `/api/users/names` | Body: list of emails. Returns `[{email, name}]` and nothing else. Used by order-be for the admin order list. |

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | none | Postgres connection |
| `JWT_KEY` | none (**required**) | Base64, 32-byte HS256 signing key. Shared with product-be and order-be. |
| `CORS_ALLOWED_ORIGIN` | `http://localhost:3000` | Frontend origin allowed to call the API |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `update` | Hibernate creates or updates tables on startup |

## Running it

```bash
docker compose up -d --build ecom-user-be    # from the local stack folder
docker compose logs -f ecom-user-be
```

From an IDE: stop the container, set the variables above with `localhost` addresses, and run
`EcomUserBeApplication`.

## Known limitations

- **Roles aren't in the token.** `User` has a `role` (`USER` / `ADMIN`), but
  `AuthUser.getAuthorities()` returns an empty list, so no service can tell an admin from a customer.
  Admin endpoints across the platform only check that the caller is logged in.
- **The admin menu won't appear.** The frontend checks `userInfo.isAdmin`, but the sign-in response
  sends `role` instead. Adding the role to both the token and the sign-in response would fix this
  and the point above.
- User management endpoints (`GET/PUT/DELETE /api/users/{id}`, `GET /api/users`) are open to any
  logged-in user, for the same reason.
- **`/profileupdate` trusts the `id` in the request body.** Any logged-in user can change another
  user's profile, password included. It should take the user from the token's `sub` instead.
