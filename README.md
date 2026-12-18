# Kakum Lodge: Cabins API

Kakum Lodge's cabins API, extended so guests can book a cabin safely over an unreliable
connection. A retried request never makes a second booking, overlapping dates are refused
with `409`, and every booking keeps its history.

## What this is

A layered Spring Boot API (Spring Boot 4.1, JDK 21): controller, service and repository
layers, request and response DTOs with validation, and a global error handler. It stores
data in memory. The front desk's endpoints behave exactly as they did before the extension.

## Running it

Needs JDK 21 and Maven.

```bash
mvn spring-boot:run      # starts the API on http://localhost:8080
mvn verify               # runs all tests, then checks 100% line and branch coverage
                         # (JaCoCo "check" goal in pom.xml) and Google Java Style (Spotless)
mvn spotless:apply       # formats the code to Google Java Style
mvn test -Pupdate-openapi  # rewrites docs/openapi.json after an intended API change
```

The API description is at `http://localhost:8080/swagger-ui.html`.

## The endpoints today

| Method | Path | What it does |
| --- | --- | --- |
| GET | `/api/cabins` | List the cabins |
| GET | `/api/cabins/{id}` | Fetch one cabin |
| POST | `/api/cabins` | Add a cabin |
| PUT | `/api/cabins/{id}` | Change a cabin |
| DELETE | `/api/cabins/{id}` | Remove a cabin |
| GET | `/api/bookings` | List bookings (optional `?cabinId=`) |
| GET | `/api/bookings/{id}` | Fetch one booking |
| POST | `/api/bookings` | Make a booking |
| PUT | `/api/bookings/{id}` | Change a booking |
| DELETE | `/api/bookings/{id}` | Cancel a booking |

The front desk depends on these endpoints, and the existing tests describe how they
behave. They have not changed.

**Security:** there are no logins. Bookings and their history include guests' names and phone numbers, so run the
API only inside the lodge's own network until authentication is added. The
[design rationale](docs/design-rationale.md) says what that would change.

## Added: book a cabin

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/cabins/{cabinId}/bookings` | Book a cabin, safe to retry with the same `Idempotency-Key` |
| GET | `/api/bookings/{id}/history` | Everything that happened to a booking, even after it is cancelled |
| GET | `/api/availability?checkIn=&checkOut=&guests=` | Cabins free for those dates, with the price |

For availability, `checkIn` and `checkOut` are required ISO dates (`2027-01-08`). `guests` is optional and
defaults to `1`, which lists every free cabin. A missing or invalid parameter is a `400` that names it in `fields`.

Send this twice. The second answer is the same booking, marked `Idempotent-Replayed: true`:

```bash
curl -i -X POST http://localhost:8080/api/cabins/3/bookings \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: example-booking-attempt" \
  -d '{"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":2,"guestName":"Nana Asante","phone":"0277001122"}'
```

The first answer:

```http
HTTP/1.1 201
Location: http://localhost:8080/api/bookings/3
Content-Type: application/json

{"id":3,"cabinId":3,"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":2,
 "guestName":"Nana Asante","phone":"0277001122",
 "price":{"total":3600.00,"lines":[{"from":"2027-01-08","to":"2027-01-11","nights":3,
          "nightlyRate":1200.00,"subtotal":3600.00}]}}
```

The second answer has the same status, `Location` and body, plus one header:

```http
HTTP/1.1 201
Location: http://localhost:8080/api/bookings/3
Idempotent-Replayed: true
```

## Documents

- [Design (DESIGN.md)](DESIGN.md): the URIs, verbs, status codes, and what happens when a request is sent twice
- [Design rationale](docs/design-rationale.md): why it works this way, seasonal pricing, and the improvement
- [Test note](docs/test-note.md): what is and is not covered
- [OpenAPI spec](docs/openapi.json): checked against the running API by a test
