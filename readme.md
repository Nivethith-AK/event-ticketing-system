# Event Ticketing Management System

## 1. Project Overview

The Event Ticketing Management System is a Java-based REST API developed as an individual coursework project for the Object Oriented Programming module (5COSC019W).

The application manages events, venues, attendees, ticket purchases, and event waitlists. It demonstrates object-oriented programming principles, layered architecture, REST API development, exception handling, and automated testing.

## 2. Technologies Used

- **Programming Language:** Java 17+
- **Framework:** Spring Boot 4.x
- **Build Tool:** Maven
- **API Documentation:** Swagger UI / OpenAPI
- **Testing:** JUnit 5 and Mockito
- **Data Storage:** In-memory Java Collections (HashMap)
- **Dependency Management:** Maven

## 3. Main Features

### Event Management
- Create, retrieve, update, and delete events.
- Search events by name.
- Retrieve event summary statistics.
- Associate events with venues.

### Venue Management
- Create, retrieve, update, and delete venues.
- Maintain venue information and seating capacity.

### Attendee Management
- Register and manage attendee information.
- Retrieve, update, and delete attendee records.

### Ticket Management
- Support Standard, VIP, and Concession ticket types.
- Purchase tickets for events.
- Retrieve tickets associated with an event.
- Calculate ticket prices.
- Cancel ticket purchases.
- Prevent ticket sales from exceeding venue capacity.
- Prevent purchases for past events.

### Event Waitlist
- Allow attendees to join the waitlist for sold-out events.
- Prevent attendees from joining the same event waitlist more than once.
- Validate event and attendee records before accepting a request.

## 4. Object-Oriented Design

The application uses an abstract `Ticket` class with three subclasses:

- `StandardTicket`
- `VipTicket`
- `ConcessionTicket`

Each ticket type provides its own pricing behaviour through the ticket pricing design.

The application also uses constructor injection, interfaces, encapsulation, inheritance, and polymorphism.

## 5. Early-Bird Pricing

The application implements Variant A: Early-Bird Pricing.

A configurable pricing strategy applies discounted ticket prices during the early-bird period.

The pricing implementation uses:

- `TicketPricingRule`
- `EarlyBirdPricingRule`
- `StandardPricingRule`
- `PricingConfiguration`

The active pricing strategy is configured through the application configuration.

## 6. Application Architecture

The application follows a layered architecture.

```text
com.nivethith.eventticketingsystem
│
├── api
│   ├── EventController
│   ├── VenueController
│   ├── AttendeeController
│   ├── TicketController
│   └── WaitlistController
│
├── application
│   ├── EventManagement
│   ├── VenueManagement
│   ├── AttendeeManagement
│   ├── TicketPurchaseManagement
│   ├── WaitlistManagement
│   └── EventSummary
│
├── domain
│   ├── Event
│   ├── Venue
│   ├── Attendee
│   ├── Ticket
│   ├── StandardTicket
│   ├── VipTicket
│   ├── ConcessionTicket
│   └── WaitlistEntry
│
├── storage
│   ├── EventStore
│   ├── VenueStore
│   ├── AttendeeStore
│   ├── TicketStore
│   ├── WaitlistStore
│   └── In-memory implementations
│
├── pricing
│   ├── TicketPricingRule
│   ├── EarlyBirdPricingRule
│   ├── StandardPricingRule
│   └── PricingConfiguration
│
├── errors
│   ├── BusinessRuleViolationException
│   ├── InvalidRequestException
│   ├── ResourceNotFoundException
│   └── GlobalExceptionHandler
│
├── bootstrap
│   └── DataInitializer
│
└── EventTicketingSystemApplication
```

### Package Responsibilities

- **api:** Handles HTTP requests and REST API endpoints.
- **application:** Contains application services and business logic.
- **domain:** Contains the core domain entities and ticket subclasses.
- **storage:** Defines storage interfaces and in-memory repository implementations.
- **pricing:** Contains configurable ticket pricing strategies.
- **errors:** Handles application exceptions and API error responses.
- **bootstrap:** Initialises sample application data.

## 7. Sample Data

The application initialises sample records when it starts.

The initial dataset includes:

- 5 venues
- 5 attendees
- 5 events
- 5 tickets

The sample events are associated with venues, and the sample tickets are associated with events and attendees.

## 8. Running the Application

### Prerequisites

- Java Development Kit (JDK) 17 or later.
- Maven Wrapper (included in the project).

### Windows

```powershell
.\mvnw.cmd spring-boot:run
```

### Linux / macOS

```bash
./mvnw spring-boot:run
```

The application runs locally at:

```text
http://localhost:8080
```

## 9. API Documentation

Swagger UI is available at:

```text
http://localhost:8080/swagger-ui/index.html
```

The API uses RESTful endpoints for managing events, venues, attendees, tickets, and waitlist entries.

### Additional Event Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/events/search?query=music` | Search events by name |
| GET | `/api/events/summary` | Retrieve event summary statistics |

### Event Waitlist Endpoint

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/waitlist/events/{eventId}/attendees/{attendeeId}` | Join a sold-out event's waitlist |

## 10. Running Tests

The project uses JUnit 5 and Mockito for automated testing.

### Windows

```powershell
.\mvnw.cmd test
```

### Linux / macOS

```bash
./mvnw test
```

To clean the previous build and execute all tests:

```powershell
.\mvnw.cmd clean test
```

The project has successfully passed 44 automated tests at the current development stage.

## 11. Data Storage

The application uses in-memory repositories implemented using Java Maps.

No external database is required. Sample data is initialised when the application starts. Since the data is stored in memory, changes are not persistent after the application is restarted.

## 12. Project Information

- **Module:** 5COSC019W – Object Oriented Programming
- **Project:** Event Ticketing Management System
- **Architecture:** Layered REST API
- **Storage:** In-memory repositories
- **Pricing Variant:** Variant A – Early-Bird Pricing
- **Personal Extension:** Event Waitlist