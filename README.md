# Ticket Booking

A Spring Boot REST API for booking event tickets with a two-phase **hold → confirm** flow. A user first reserves seats (a "hold" that expires after 5 minutes), then confirms the hold to create a booking. Concurrent holds on the same event are serialised via pessimistic row-level locks so seat counts can never go negative.

## Stack

- Java 17, Spring Boot 4.0.6
- Spring Web MVC, Spring Data JPA, Bean Validation
- H2 in-memory database
- Lombok
- Maven

## Running the app

```bash
./mvnw spring-boot:run
```

The app listens on **http://localhost:8082**.

The H2 web console runs as a standalone server on **http://localhost:8090**. Connect with:

- JDBC URL: `jdbc:h2:mem:ticketdb`
- User: `sa`
- Password: *(empty)*

> Note: H2 is in-memory with `create-drop`, so all data is wiped on every restart.

## Domain model

| Entity            | Purpose                                                     |
| ----------------- | ----------------------------------------------------------- |
| `Event`           | A scheduled event with a fixed total seat capacity.         |
| `SeatHold`        | A temporary reservation (5-min TTL). Statuses: `ACTIVE`, `EXPIRED`, `CONFIRMED`. |
| `Booking`         | A confirmed booking created from an `ACTIVE` hold. Statuses: `CONFIRMED`, `CANCELED`. |
| `BookingAuditLog` | Append-only log of every status transition on a booking.    |

Availability is computed as `totalSeats − confirmedSeats − activeHeldSeats`.

A scheduled job (`HoldExpiryScheduler`) runs every 60 seconds and flips any `ACTIVE` hold whose `expiresAt` has passed to `EXPIRED`, freeing the seats.

## API reference

Base URL: `http://localhost:8082`

### Events — `/api/events`

| Method | Path                          | Description                              |
| ------ | ----------------------------- | ---------------------------------------- |
| POST   | `/api/events`                 | Create an event                          |
| GET    | `/api/events`                 | List all events                          |
| GET    | `/api/events/{id}`            | Get a single event                       |
| PUT    | `/api/events/{id}`            | Update an event                          |
| GET    | `/api/events/{id}/availability` | Get availability snapshot              |

### Holds — `/api/events/{eventId}/holds`

| Method | Path                              | Description                  |
| ------ | --------------------------------- | ---------------------------- |
| POST   | `/api/events/{eventId}/holds`     | Hold N seats for a user      |

### Bookings — `/api/bookings`

| Method | Path                          | Description                              |
| ------ | ----------------------------- | ---------------------------------------- |
| POST   | `/api/bookings/confirm`       | Confirm a hold into a booking            |
| GET    | `/api/bookings/{id}`          | Get a booking by id                      |
| PATCH  | `/api/bookings/{id}`          | Cancel a booking                         |
| GET    | `/api/bookings/{id}/audit`    | Get status-change audit trail            |

> URLs must not have a trailing slash — `/api/events` works, `/api/events/` does not.

## End-to-end example

### 1. Create an event

```bash
curl -X POST 'http://localhost:8082/api/events' \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Karan Aujla'\''s Concert",
    "date": "2026-05-28",
    "location": "Bangalore",
    "totalSeats": 100
  }'
```

Response (`201 Created`):

```json
{
  "id": 1,
  "name": "Karan Aujla's Concert",
  "date": "2026-05-28",
  "location": "Bangalore",
  "totalSeats": 100,
  "createdAt": "2026-05-25T09:30:00",
  "updatedAt": "2026-05-25T09:30:00"
}
```

### 2. Check availability

```bash
curl 'http://localhost:8082/api/events/1/availability'
```

```json
{
  "eventId": 1,
  "name": "Karan Aujla's Concert",
  "date": "2026-05-28",
  "location": "Bangalore",
  "totalSeats": 100,
  "confirmedSeats": 0,
  "heldSeats": 0,
  "availableSeats": 100
}
```

### 3. Hold seats (expires in 5 minutes)

```bash
curl -X POST 'http://localhost:8082/api/events/1/holds' \
  -H 'Content-Type: application/json' \
  -d '{
    "userId": "user-42",
    "seatCount": 2
  }'
```

```json
{
  "holdId": "c3a1b2…-uuid",
  "eventId": 1,
  "userId": "user-42",
  "seatCount": 2,
  "expiresAt": "2026-05-25T09:35:00",
  "status": "ACTIVE"
}
```

A user can only have **one active hold** and **one confirmed booking** per event.

### 4. Confirm the hold

```bash
curl -X POST 'http://localhost:8082/api/bookings/confirm' \
  -H 'Content-Type: application/json' \
  -d '{ "holdId": "c3a1b2…-uuid" }'
```

```json
{
  "id": 1,
  "holdId": "c3a1b2…-uuid",
  "eventId": 1,
  "eventName": "Karan Aujla's Concert",
  "userId": "user-42",
  "seatCount": 2,
  "status": "CONFIRMED",
  "createdAt": "2026-05-25T09:31:00",
  "canceledAt": null
}
```

### 5. Cancel the booking

```bash
curl -X PATCH 'http://localhost:8082/api/bookings/1'
```

### 6. View the audit trail

```bash
curl 'http://localhost:8082/api/bookings/1/audit'
```

```json
[
  { "id": 1, "bookingId": 1, "fromStatus": null,        "toStatus": "CONFIRMED", "changedAt": "..." },
  { "id": 2, "bookingId": 1, "fromStatus": "CONFIRMED", "toStatus": "CANCELED",  "changedAt": "..." }
]
```

## Error responses

All errors share the same envelope:

```json
{
  "errors": null,
  "message": "Event not found with id: 99",
  "status": 404,
  "timestamp": "2026-05-25T09:30:00"
}
```

| Status | When                                                                   |
| ------ | ---------------------------------------------------------------------- |
| 400    | Validation failure — `errors` map contains per-field messages.         |
| 404    | Event/hold/booking not found.                                          |
| 409    | Business rule violated (no availability, hold expired, duplicate hold, already canceled, etc.). |
| 500    | Anything else.                                                         |

## Concurrency

`HoldService.holdSeats` acquires a `PESSIMISTIC_WRITE` lock on the `events` row (`SELECT ... FOR UPDATE`) for the duration of the transaction. This serialises concurrent hold requests on the same event so the *read counts → check availability → insert hold* sequence is atomic. Holds on different events do not block each other.

## Build & test

```bash
./mvnw clean compile   # compile
./mvnw test            # run tests
./mvnw package         # build jar -> target/ticketBooking-0.0.1-SNAPSHOT.jar
```

## Project layout

```
src/main/java/com/spry/ticketBooking/
├── controller/   # REST endpoints
├── service/      # business logic (EventService, HoldService, BookingService)
├── repository/   # Spring Data JPA repositories
├── model/        # JPA entities + enums
├── dto/          # request/response DTOs
├── exception/    # GlobalExceptionHandler + custom exceptions
├── scheduler/    # HoldExpiryScheduler (releases expired holds every 60s)
└── config/       # H2 web console bootstrap
```
