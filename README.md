# Car Rental System API

A reservation API rebuilt from classroom CRUD coursework into a focused, testable booking service. It demonstrates server-calculated prices, date-range validation, conflict handling, database migrations, and health checks.

> Portfolio project using seeded demo vehicles. It is not a live rental service and should not receive real customer or payment data.

## Architecture

```mermaid
flowchart LR
    Client[API client] --> API[Spring Boot REST API]
    API --> Validation[Request validation]
    Validation --> Service[Booking service]
    Service --> Lock[Vehicle row lock]
    Service --> DB[(H2 demo / PostgreSQL)]
    DB --> Migration[Flyway migrations]
    API --> Health[Actuator health]
```

## Stack

- Java 21
- Spring Boot 3.5
- Spring MVC, Spring Data JPA, Bean Validation
- Flyway, H2 for the local demo, PostgreSQL for database-backed runs
- Maven and Docker

## Run locally

Prerequisite: Java 21. From the repository root:

```powershell
cd CarRentalSystem-API
.\mvnw.cmd spring-boot:run
```

The default profile uses an in-memory H2 database and seeded vehicles. Data resets when the application restarts.

- Health: http://localhost:8080/actuator/health
- Vehicles: http://localhost:8080/api/v1/vehicles

## API

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/v1/vehicles` | Browse the seeded demo fleet and daily rates |
| `POST` | `/api/v1/bookings` | Reserve a vehicle for a date range |
| `GET` | `/api/v1/bookings/{reference}` | Retrieve a reservation receipt by UUID |

Example booking body:

```json
{
  "vehicleId": "10c88058-0c59-4d38-9d63-12de2e44a002",
  "startDate": "2030-06-10",
  "endDate": "2030-06-13"
}
```

The server calculates the price from the vehicle's stored daily rate. It rejects invalid date ranges and uses a vehicle row lock while checking overlaps, returning `409 Conflict` when the vehicle is already reserved.

## PostgreSQL and container

The service reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for PostgreSQL. Flyway creates the schema and Hibernate validates it. Keep credentials in environment or deployment secret settings.

Build and test from `CarRentalSystem-API/`:

```powershell
.\mvnw.cmd clean verify
docker build -t car-rental-api .
```

## Scope and next steps

The API does not yet provide authentication, cancellation, payment, rate limiting, or customer ownership checks. Keep it on demo data until those controls and operational policies exist.

See [the application README](CarRentalSystem-API/README.md) for implementation details.
