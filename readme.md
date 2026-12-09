# Event Ticketing Management System

## 1. Project Overview

The Event Ticketing Management System is a Java-based REST API developed as an individual coursework project for the Object Oriented Programming module (5COSC019W).

The system manages events, venues, attendees, and ticket purchases. It provides functionality for managing event information, handling ticket bookings, and applying ticket pricing rules.

## 2. Technologies Used

- **Programming Language:** Java 17+
- **Framework:** Spring Boot 4.x
- **Build Tool:** Maven
- **API Documentation:** Swagger UI / OpenAPI
- **Testing:** JUnit 5 and Mockito
- **Data Storage:** In-memory Java Collections (Map)

## 3. Main Features

- Create, view, update, and delete events.
- Manage venue information and seating capacity.
- Manage attendee information.
- Manage different ticket types.
- Purchase tickets for events.
- Prevent ticket sales from exceeding venue capacity.
- Prevent ticket purchases for past events.
- Apply early-bird ticket pricing.
- Search and retrieve event information.
- View tickets associated with an event.

## 4. Ticket Types

The system uses an object-oriented inheritance structure with an abstract `Ticket` class and the following subclasses:

- `StandardTicket`
- `VipTicket`
- `ConcessionTicket`

Each ticket type can implement its own pricing behaviour.

## 5. Early-Bird Pricing

This project implements Variant A: Early-Bird Pricing.

The system applies a discounted ticket price when a ticket is purchased within the configured early-bird period.

The pricing rules are configurable through the application properties.

## 6. Project Structure

The application follows a layered architecture with project-specific package names.

```text
src/
└── main/
    ├── java/
    │   └── com/nivethith/eventticketing/
    │       ├── eventapi/
    │       ├── ticketinglogic/
    │       ├── eventdata/
    │       ├── model/
    │       ├── exception/
    │       └── configuration/
    └── resources/
        └── application.properties
```

### Package Responsibilities

- **eventapi:** Handles REST API endpoints and HTTP requests.
- **ticketinglogic:** Implements business operations and application rules.
- **eventdata:** Manages in-memory repositories and data access.
- **model:** Contains Event, Venue, Attendee, Ticket, and ticket subclasses.
- **exception:** Contains custom exceptions and error handling.
- **configuration:** Contains application and Spring configuration.

## 7. Running the Application

### Prerequisites

- Java Development Kit (JDK) 17 or later.
- Maven Wrapper (included in the project).

### Run using Maven Wrapper

**Windows:**

```bash
mvnw.cmd spring-boot:run
```

**Linux / macOS:**

```bash
./mvnw spring-boot:run
```

The application will run locally at:

```text
http://localhost:8080
```

## 8. API Documentation

Once the application is running, Swagger UI will be available at:

```text
http://localhost:8080/swagger-ui/index.html
```

## 9. Running Tests

**Windows:**

```bash
mvnw.cmd test
```

**Linux / macOS:**

```bash
./mvnw test
```

## 10. Data Storage

The application uses in-memory repositories implemented with Java Maps. No external database is required.

Sample records will be initialised when the application starts. Since the data is stored in memory, changes will not persist after the application is restarted.

