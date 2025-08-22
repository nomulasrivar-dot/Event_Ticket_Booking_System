# Event Ticket Booking System

A concurrency-safe backend REST API for event management and seat booking built with **Java**, **Spring Boot**, **MySQL**, **Spring Security**, and **JWT**.

Designed as a clean layered backend (`controller` -> `service` -> `repository` -> `database`) that enforces role-based access control and prevents double booking under parallel requests using database transactions and pessimistic row locking.

---

## Features

- **JWT Authentication & BCrypt Passwords:** Stateless authentication with signed tokens and expiry; passwords are hashed with BCrypt before storage.
- **Role-Based Access Control (2 Roles):** `USER` (browse events/seats, book, view and cancel own bookings) and `ADMIN` (add events and seats, plus all user actions). Registration always assigns `USER` server-side.
- **4 Linked MySQL Tables:** `users`, `events`, `seats`, and `bookings` with foreign keys and unique constraints.
- **9 RESTful APIs:** Covering sign-up, login, events, seats, bookings, and cancellations.
- **Double-Booking Prevention:** `@Transactional` booking and cancellation workflows backed by `@Lock(LockModeType.PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`).
- **Validation & Centralized Error Handling:** Jakarta Bean Validation and a `@RestControllerAdvice` handler returning consistent JSON errors.
- **Automated Tests:** JUnit 5 tests covering booking rules, RBAC permissions, and a **10-thread parallel contention test** verifying exactly 1 confirmed booking per seat.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Java 21 |
| **Framework** | Spring Boot 3.4 (Spring Web, Spring Data JPA, Validation) |
| **Security** | Spring Security 6, JWT (`jjwt` 0.12.6), BCrypt |
| **Database** | MySQL 8+ (H2 in MySQL mode for automated tests) |
| **Build Tool** | Apache Maven |
| **Testing** | JUnit 5, Spring Boot Test, MockMvc |

---

## Database Schema (4 Linked Tables)

| Table | Columns | Rules / Constraints |
| :--- | :--- | :--- |
| `users` | `id`, `name`, `email`, `password`, `role` | `email` unique; `password` BCrypt-hashed; `role` is `USER` or `ADMIN` |
| `events` | `id`, `name`, `venue`, `event_date` | `event_date` must be in the future |
| `seats` | `id`, `event_id`, `seat_number`, `price`, `status` | FK to `events`; `(event_id, seat_number)` unique; `status` is `AVAILABLE` or `BOOKED` |
| `bookings` | `id`, `user_id`, `seat_id`, `status`, `booked_at` | FKs to `users` and `seats`; `status` is `CONFIRMED` or `CANCELLED` |

**Relationships:**
- One **event** has many **seats** (`1:N`).
- One **user** has many **bookings** (`1:N`).
- One **seat** can have many historical cancelled bookings, but at most one active `CONFIRMED` booking.

Reference SQL DDL is included at [`src/main/resources/schema.sql`](src/main/resources/schema.sql).

---

## REST API Endpoints (9 Total)

| # | Method & Endpoint | Description | Access |
| :-: | :--- | :--- | :--- |
| 1 | `POST /api/auth/register` | Register a new account (always sets role to `USER`) | Public |
| 2 | `POST /api/auth/login` | Authenticate and receive a Bearer JWT | Public |
| 3 | `GET /api/events` | List upcoming events ordered by date | Public |
| 4 | `GET /api/events/{id}/seats` | List all seats and availability status for an event | Public |
| 5 | `POST /api/events` | Create a new event | `ADMIN` |
| 6 | `POST /api/events/{id}/seats` | Add one or more seats to an event | `ADMIN` |
| 7 | `POST /api/bookings` | Book a single available seat | Authenticated |
| 8 | `GET /api/bookings/me` | View the logged-in user's bookings | Authenticated |
| 9 | `DELETE /api/bookings/{id}` | Cancel a booking and release the seat | Booking Owner |

---

## How Double Booking Is Prevented

If two users request the same seat simultaneously without locking, both transactions can read `status = AVAILABLE` and create duplicate bookings.

This project solves the race condition with **pessimistic row locking** inside a **single database transaction**:

```java
// SeatRepository.java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select s from Seat s where s.id = :id")
Optional<Seat> findForUpdate(@Param("id") Long id);

// BookingService.java
@Transactional
public Booking book(Long seatId, User user) {
    Seat seat = seatRepository.findForUpdate(seatId)
        .orElseThrow(() -> new SeatNotFoundException(seatId));
    if (seat.getStatus() == SeatStatus.BOOKED) {
        throw new SeatAlreadyBookedException(seatId);
    }
    seat.setStatus(SeatStatus.BOOKED);
    seatRepository.save(seat);
    return bookingRepository.save(new Booking(user, seat));
}
```

When 10 requests hit the same seat at the same instant:
1. MySQL acquires an exclusive row lock (`SELECT ... FOR UPDATE`) for the first transaction.
2. The other 9 transactions block until the first transaction commits.
3. Once committed, each waiting transaction reads `status = BOOKED` and returns `409 Conflict` (`SeatAlreadyBookedException`).

Cancellation (`DELETE /api/bookings/{id}`) also acquires the same seat row lock inside `@Transactional` so releasing a seat cannot race with a new booking.

---

## Project Structure

```text
src/main/java/com/srivar/ticketbooking/
├── EventTicketBookingApplication.java
├── controller/   # REST controllers (Auth, Event, Booking) - 9 endpoints
├── service/      # Business logic & transactional workflows
├── repository/   # Spring Data JPA repositories (incl. findForUpdate lock)
├── entity/       # 4 JPA entities + enums (Role, SeatStatus, BookingStatus)
├── dto/          # Request/response Java records with validation annotations
├── security/     # JWT generation/filter, BCrypt, Spring Security config
└── exception/    # Custom exceptions & GlobalExceptionHandler
```

---

## Getting Started

### 1. Prerequisites
- Java 21+
- Apache Maven 3.9+
- MySQL 8+

### 2. Configure Environment Variables
Copy `.env.example` and export the variables in your shell (never commit real passwords or secrets):

```bash
export DB_URL="jdbc:mysql://localhost:3306/event_ticket_booking?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
export JWT_SECRET="replace-with-a-random-secret-key-at-least-32-chars"
export JWT_EXPIRATION_MS=86400000
```

### 3. Run the Application
```bash
mvn spring-boot:run
```
The server starts at `http://localhost:8080`.

### 4. Promote Your First Admin
Sign up through `POST /api/auth/register` (which always assigns `USER`), then promote the account in MySQL:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@example.com';
```

Log in again to receive a JWT carrying the `ADMIN` role.

---

## Running Tests

```bash
mvn test
```

The test suite runs against H2 in MySQL compatibility mode (configured in `src/test/resources/application-test.yml`) and verifies:
- `BookingServiceTest`: booking a free seat, rejecting a booked seat, blocking cancellation of another user's booking, and releasing a cancelled seat for rebooking.
- `SecurityAccessTest`: `USER` blocked from creating events (`403`), `ADMIN` allowed (`201`), and self-registration ignoring client-supplied `role: "ADMIN"`.
- `BookingConcurrencyTest`: 10 parallel threads attempting to book the same seat produce **exactly 1 confirmed booking** and **9 `SeatAlreadyBookedException` failures**.

---

## Example Requests (curl)

```bash
# 1. Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Srivar","email":"srivar@example.com","password":"password123"}'

# 2. Login (copy returned token)
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"srivar@example.com","password":"password123"}'

# 3. Create event (ADMIN JWT required)
curl -X POST http://localhost:8080/api/events \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Tech Summit 2025","venue":"Bengaluru Hall","eventDate":"2027-06-15T18:00:00"}'

# 4. Book a seat
curl -X POST http://localhost:8080/api/bookings \
  -H "Authorization: Bearer <USER_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"seatId":1}'
```
