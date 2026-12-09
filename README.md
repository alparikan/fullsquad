# FullSquad – Football Pitch Booking & Open Match Platform

Advanced Java Programming course project · **Alp Arıkan (NSK6KQ)**

FullSquad lets players book small-sided football pitches and find players for a game. A player books a pitch
for a time slot (double bookings are prevented). The booking can be published as an **open match**
("Thursday 20:00, 7-a-side, 3 players missing") and other players can join it until it is full.
The price of the pitch is shared: the price per person is fixed from the start
(price of the pitch ÷ planned number of players). Administrators manage facilities, pitches and features.

| Folder | Content |
|---|---|
| `backend/` | Spring Boot 3.5 REST API – Java 17+, Maven, Spring Data JPA, PostgreSQL, Flyway, Spring Security, OpenAPI/Swagger |
| `frontend/` | Angular 20 single-page client |
| `docs/` | Project specification, UML class diagram, database (ER) diagram, sequence diagram |
| `compose.yml` | PostgreSQL + pgAdmin with Docker (same setup as in the course lab) |

---

## How to run

### Requirements
- Java 17 or newer, Maven (or IntelliJ IDEA, which contains Maven)
- PostgreSQL – easiest with Docker (see below)
- Node.js 20.19+ / 22.12+ / 24 for the frontend

### 1. Database (PostgreSQL)

The application uses the same database settings as the course lab:

| Setting | Value |
|---|---|
| URL | `jdbc:postgresql://localhost:55000/postgres` |
| User / password | `postgres` / `postgres` |

Start PostgreSQL (and pgAdmin) with Docker from the project root – the same setup as in the course lab:

```
docker compose up -d
```

pgAdmin: http://localhost:15432 (`admin@pgadmin.com` / `password`; register a server with host `postgres`,
port `5432`, user/password `postgres`). If the lab's PostgreSQL is already running on port 55000, that one
can be used as well. The settings are in `backend/src/main/resources/application.yml`.

**No tables need to be created by hand:** on startup **Flyway** creates the tables
(`db/migration/V1__create_tables.sql`) and inserts the initial data (`V2__seed_data.sql`).

### 2. Backend

IntelliJ IDEA: **File → Open →** `backend` folder, wait until Maven has downloaded the dependencies,
then run `com.fullsquad.FullSquadApplication`. Or from the terminal:

```
cd backend
mvn spring-boot:run
```

The API runs on **http://localhost:8080**, Swagger UI: **http://localhost:8080/swagger-ui.html**
(click **Authorize** and log in with one of the demo users below).

**Without PostgreSQL** (quick try with an in-memory H2 database, data is lost on restart):
set the active profile to `h2` (IntelliJ: Run configuration → Active profiles: `h2`) or run
`mvn spring-boot:run -Dspring-boot.run.profiles=h2`.

**Tests:** `mvn test` (or right click on `src/test/java` → Run 'All Tests'). Tests use the `h2` profile,
so they do not need a running PostgreSQL.

### 3. Frontend

```
cd frontend
npm install
npm start
```

Open **http://localhost:4200** (the backend must be running).

### Demo users (password for all: `password`)

| E-mail | Role |
|---|---|
| admin@fullsquad.hu | ADMIN |
| alp@fullsquad.hu | PLAYER |
| bence@fullsquad.hu | PLAYER |
| dora@fullsquad.hu | PLAYER |

Users, facilities, pitches and features are inserted by Flyway. On the first start, `config/DemoDataLoader`
also creates a few bookings relative to the current date (e.g. tomorrow), so that there are upcoming open
matches to show. It runs only when the bookings table is empty.

---

## Architecture

```
Angular client ──HTTP (JSON / multipart / csv / ics / image)──► Controllers ──► Services ──► Repositories ──► PostgreSQL
                 Authorization: Basic ...                        (REST)        (business     (Spring Data JPA)  (Flyway)
                                                                                rules)
```

| Package (`com.fullsquad`) | Content |
|---|---|
| `entity` | JPA entities: User, Facility, Pitch, Feature, Booking, Participant + enums |
| `repository` | Spring Data repositories, JPQL queries (overlap checks, filters) |
| `service` | Business logic: booking rules, join/leave rules, prices, photo storage, CSV / iCalendar export |
| `controller` | REST endpoints |
| `dto` | Request / response records with Bean Validation |
| `exception` | Custom exceptions + `GlobalExceptionHandler` (uniform JSON error responses) |
| `config` | Security (HTTP Basic, roles, CORS), OpenAPI, Clock, demo data |

### Database

7 tables, 5 of them with foreign keys: `users`, `facilities`, `pitches` (→ facilities), `features`,
`pitch_features` (join table pitch ↔ feature), `bookings` (→ pitches, users), `participants` (→ bookings, users).
See [`docs/database-er-diagram.png`](docs/database-er-diagram.png) and the UML class diagram
[`docs/uml-class-diagram.png`](docs/uml-class-diagram.png).

### Business rules

**Booking a pitch** (`BookingService.create`)
- the pitch must be active; the booking must start in the future, on the full hour, last 1 or 2 full hours and be within the facility's opening hours
- **no double booking**: `existing.start < new.end AND existing.end > new.start` (JPQL query in `BookingRepository`)
- the organizer may not have another match at the same time
- open match: max. players between 2 and the limit of the pitch format (5-a-side → 10, 6-a-side → 12, 7-a-side → 14)

**Joining an open match** (`MatchService.join`, sequence diagram: [`docs/sequence-join-match.png`](docs/sequence-join-match.png))
- the match is open, confirmed and in the future; the user is not the organizer
- the user has not joined yet, the match is not full, the user has no other match at the same time
- price per person = price per hour × hours ÷ max. players (fixed from the start, it does not change when players join)

### Security

HTTP Basic authentication, passwords stored as BCrypt hashes. Roles: `PLAYER` and `ADMIN`.

| Access | Endpoints |
|---|---|
| public | register, facilities, features, pitch search, pitch photos, Swagger |
| logged-in users | bookings, matches, `/api/auth/me` |
| `ADMIN` only | `/api/admin/**` |

---

## REST API

Full, interactive documentation: **Swagger UI** – http://localhost:8080/swagger-ui.html
(OpenAPI JSON: http://localhost:8080/v3/api-docs).

| Method | Path | Access | Content type |
|---|---|---|---|
| POST | `/api/auth/register` | public | JSON |
| GET | `/api/auth/me` | user | JSON |
| GET | `/api/facilities`, `/api/features` | public | JSON |
| GET | `/api/pitches?facilityId&format&feature&from&to` | public | JSON |
| GET | `/api/pitches/{id}/booked-slots?date=2026-12-10` | public | JSON (daily schedule of a pitch) |
| GET | `/api/pitches/{id}/photo` | public | **image/jpeg, image/png** |
| POST | `/api/bookings` | user | JSON |
| GET | `/api/bookings/me` | user | JSON |
| DELETE | `/api/bookings/{id}` | organizer | JSON |
| GET | `/api/matches/open`, `/api/matches/joined` | user | JSON |
| POST | `/api/matches/{id}/join` | user | JSON |
| DELETE | `/api/matches/{id}/leave` | user | JSON |
| GET | `/api/matches/{id}/calendar.ics` | user | **text/calendar** |
| POST / PUT / DELETE | `/api/admin/facilities`, `/api/admin/facilities/{id}` | admin | JSON |
| GET / POST / PUT / DELETE | `/api/admin/pitches`, `/api/admin/pitches/{id}` | admin | JSON |
| POST | `/api/admin/pitches/{id}/photo` | admin | **multipart/form-data** |
| POST / DELETE | `/api/admin/features`, `/api/admin/features/{id}` | admin | JSON |
| GET | `/api/admin/bookings?pitchId&from&to` | admin | JSON |
| GET | `/api/admin/bookings/page?page=0&size=10&sort=startTime,desc` | admin | JSON (**paginated**) |
| DELETE | `/api/admin/bookings/{id}` | admin | JSON |
| GET | `/api/admin/bookings/export?from&to` | admin | **text/csv** |

- **Full CRUD:** facilities (`GET /api/facilities`, `POST`, `PUT`, `DELETE /api/admin/facilities`) and pitches.
- **Pagination & sorting:** `/api/admin/bookings/page` – `page` (from 0), `size` (limit, max. 100),
  `sort=field,asc|desc` (e.g. `startTime`, `id`, `status`). The response contains `content`, `page`, `size`,
  `totalElements`, `totalPages`.
- **Non-JSON resources:** pitch photos (image upload as multipart and download as image), CSV report, iCalendar file.

Errors are returned as JSON: `400` validation / rule broken, `401` not logged in, `403` no permission,
`404` not found, `409` conflict (slot taken, match full, already joined, time clash), `413` file too large.

---

## Tests

`backend/src/test/java` – run with `mvn test`:

- `BookingServiceTest` (JUnit 5 + Mockito): successful booking and price, double booking rejected, outside opening hours, too long booking, not on the full hour, too many players for the pitch format
- `MatchServiceTest` (JUnit 5 + Mockito): join and fixed price per person, full match, joining twice, time clash, private booking
- `ApiIntegrationTest` (`@SpringBootTest` + MockMvc, H2): public and protected endpoints, role check (403), registration, CSV export, open matches, pagination and sorting, pitch schedule

---

## Documentation (`docs/`)

- [`FullSquad_Project_Specification.pdf`](docs/FullSquad_Project_Specification.pdf) – project specification
- [`uml-class-diagram.png`](docs/uml-class-diagram.png) – UML class diagram of the domain entities
- [`database-er-diagram.png`](docs/database-er-diagram.png) – database tables and foreign keys
- [`sequence-join-match.png`](docs/sequence-join-match.png) – sequence diagram of joining an open match

---

## AI usage

**AI was used to build this project.**

- **Tool / agent:** Claude (Anthropic), model Claude Opus 5.5, used through the Claude app in agent mode
  (the agent could write files, run shell commands and build the code in a sandbox workspace, and apply changes
  to the project folder on my computer after I gave permission).
- **What it was used for:**
  - choosing the project topic and writing the project specification (PDF) and the diagrams in `docs/`
  - generating the backend (entities, repositories, services, controllers, security, Flyway migrations, tests)
    and the Angular frontend
  - explaining how to set up and run the project, and changes I requested later
    (e.g. a fixed price per person instead of a price that changes when players join)
  - checking the project against the course requirements (pagination endpoint, PostgreSQL, README, documentation)
- **My workflow:** I described what I wanted, reviewed the generated code and the running application,
  tested the main use cases (booking, joining matches, time clash rules, admin functions, Swagger) and asked for
  changes where the behaviour was not what I wanted. I am responsible for the submitted code and can explain how it works.
