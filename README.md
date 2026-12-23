# Courier System

A full-stack courier management system with three roles: customers place delivery orders, couriers work through assigned tasks, and admins manage everything. Built to practice hexagonal architecture and DDD, with real-time updates over WebSocket.

**Live demo:** not yet· **Demo logins:** see [Demo mode](#demo-mode)

![Admin task page with live stat cards and activity log](docs/task_start.png)

## Highlights

- Hexagonal architecture with DDD: domain decoupled, dependencies point inward
- Domain events, ones that must not be lost go through an outbox
- Real-time dashboard cards, activity log and notifications over WebSocket (STOMP) with role based rules
- JWT in HttpOnly cookies, single-use refresh tokens with reuse detection, CSRF protection

## Tech stack

|         | Technologies                                                      |
|----------------|-------------------------------------------------------------------|
| Backend        | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA / Hibernate |
| Frontend       | Angular 18        |
| Database       | MySQL 8.4                                                         |
| Real-time      | WebSocket (STOMP)                                                 |
| Architecture   | Hexagonal (ports and adapters), DDD, domain events, outbox        |
| Infrastructure | Docker               |

## Architecture

### System overview
![System overview](docs/system2.png)

### Backend architecture
![Backend architecture](docs/architecture_diagram.png)

The code is split into three packages:

- `adapter` (with `in` and `out`): 
  - `.in`: WebSocket(STOMP), event handlers, REST controllers - depend on use-case interfaces (`application.port.in`)
  - `.out`: JPA, JWT, notifications, WebSocket publisher, payment gateway(simulated) implement out-port interfaces (`application.port.out`)
- `application` (with `port` and `service`):
  - `.port.in`:  use case interfaces implemented by services
  - `.port.out`: output port interfaces implemented by out-adapters (`adapter.out`)
  - `.service`: implements `port.in`, depends on `port.out` and `domain`
- `domain`: domain objects, value objects and domain events

Domain objects record events, and services publish them through a `DomainEventPublisher` port. Events marked as outbox events are stored in the database and delivered by a scheduled processor, and the other events are delivered immediately.

Architecture decisions: [ARCHITECTURE.md](ARCHITECTURE.md)

## Features

### Customer
* Create delivery orders (parcel, address, delivery preferences)
* Pay with saved card or one-time payment
* View order history
* Create support tickets and comments
* Receive real-time notifications

### Courier
* View assigned tasks
* Update task item statuses and add notes to items
* Check-in after completing assigned task
* Receive real-time notifications

### Administrator
* Manage users, couriers, delivery options, orders and support tickets
* Create and assign tasks
* Send notifications (individual or role-based)
* Live task page: task counts and statistics by day, week or month, and activity log


## Application preview

### Order creation
<img src="docs/create_order_layers.png" width="35%" />

*Multi-step order creation with a final view.*

### Task (courier)
<img src="docs/task_details_courier.png" width="40%" />

*Courier task details with item updates.*

### Support Ticket (admin view)
<img src="docs/admin_ticket_menu.png" width="70%" />
<img src="docs/admin_ticket.png" width="70%" />

*Tickets with comments and admin controls.*

## Running with Docker

Requirements: Docker and Docker Compose.

1. Copy the example file: `cp .env.example .env`
2. Fill in `MYSQL_ROOT_PASSWORD` and `JWT_SECRET`. Generate the secret with `openssl rand -base64 64` (minimum 32 chars, 64 recommended).
3. Start everything:

```bash
docker compose up --build #starts everything
docker compose down #stop
docker compose down -v #stop and reset the database(reseed demo data)
```

4. Open http://localhost:8080

Only the frontend (nginx) is published. nginx proxies `/api` and the WebSocket endpoint to the backend, and the database and backend are reachable only inside the Docker network.

On a server with HTTPS set `COOKIES_SECURE=true`.

## Running for development

Requirements: Java 21, Node 20/22, MySQL 8.4 running locally. The Maven wrapper (`./mvnw`) is included.

1. Create an empty MySQL database.
2. Set these environment variables in your IDE run configuration for `CourierProjectApplication`:
   - `DB_URL`, for example `jdbc:mysql://localhost:3306/your-db`
   - `DB_USERNAME` and `DB_PASSWORD`
   - `JWT_SECRET` (at least 32 characters)
   - `COOKIES_SECURE=false`
   - `DEMO_MODE=false` for full access
3. Run the backend. It listens on http://localhost:8080 and creates the tables on startup.
4. Run the frontend:

```bash
cd frontend
npm ci
npm start
```

5. Open http://localhost:4200

## Demo mode

On the first start, when the database is empty, the app seeds demo data.
With `DEMO_MODE=true`, banning, deleting, and password and email changes are disabled, and the app shows a message when one of them is attempted.

| Role    | Email               | Password |
|---------|---------------------|----------|
| Admin   | admin@example.com   | pass123  |
| Courier | courier@example.com | pass123  |
| User    | user@example.com    | pass123  |

## Security

- JWT access tokens (15 minutes) and refresh tokens (2 days) are stored in HttpOnly cookies with `SameSite=Strict`. The `Secure` flag is controlled by `COOKIES_SECURE`.
- Refresh tokens are stored server-side and are single-use. Reusing a used token revokes all tokens of that user.
- A CSRF token cookie must be sent back in the `X-XSRF-TOKEN` header on state-changing requests.
- Stateless Spring Security with a JWT filter, and role-based authorization with `@PreAuthorize`.
- WebSocket subscriptions are checked against per-destination role rules, and destinations without a matching rule are rejected.
- Paging endpoints accept only an allowlist of sort fields.

## Business rules

* Task items are made from parcel snapshots, so task keeps the parcel data as it was when it got assigned.
* When every item in a task is done(success or failure) the task switches to returning and the courier heads back to base.
* Back at base, the courier checks in.
* After check-in, the admin completes the task, and the parcel statuses are updated from the item statuses.
* Saved cards store only the provider token, the last four digits and the expiry date.
* After 3 failed attempts on parcel, admin gets a notification that it needs manual attention.

## Testing

```bash
./mvnw test
```

Unit tests cover the domain, services and WebSocket subscription rules. Integration tests cover login and payments.

## Known limitations

- If refresh cookie is missing on the logout request, server cant revoke JTI. Revocation needs refresh token to look up for JTI.