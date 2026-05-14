# Customer Support Ticket Microservice

Spring Boot microservice for managing customer support tickets with XML validation,
ActiveMQ messaging, audit logging, and ticket prioritization.

---

## Tech Stack

| Layer       | Technology                     |
|-------------|-------------------------------|
| Framework   | Spring Boot 3.2                |
| API         | Spring Web (REST)              |
| XML Binding | JAXB + XSD validation          |
| Messaging   | Spring JMS + ActiveMQ          |
| Persistence | Spring Data JPA + H2 / MySQL   |
| Testing     | JUnit 5 + Mockito              |

---

## Project Structure

```
src/main/java/com/support/tickets/
├── TicketServiceApplication.java
├── controller/
│   └── TicketController.java
├── service/
│   ├── TicketService.java
│   ├── XmlValidationService.java
│   ├── PrioritizationService.java
│   └── AuditService.java
├── messaging/
│   ├── TicketEventPublisher.java   ← publishes to ActiveMQ with retry
│   └── TicketEventListener.java    ← consumes from ActiveMQ, logs audit
├── model/
│   ├── SupportTicket.java
│   ├── TicketAuditLog.java
│   ├── FailedMessage.java
│   └── enums: IssueType, Priority, TicketStatus, CustomerTier
├── dto/
│   ├── TicketXmlRequest.java       ← JAXB-annotated
│   ├── TicketResponse.java
│   ├── TicketUpdateRequest.java
│   └── TicketEvent.java
├── repository/
│   ├── SupportTicketRepository.java
│   ├── TicketAuditLogRepository.java
│   └── FailedMessageRepository.java
├── config/
│   └── JmsConfig.java
└── exception/
    ├── TicketNotFoundException.java
    ├── XmlValidationException.java
    └── GlobalExceptionHandler.java
```

---

## Running the Service

### Prerequisites
- Java 17+
- Maven 3.8+
- ActiveMQ (or use in-memory broker for dev)

### Start (H2 + in-memory ActiveMQ)

```bash
cd ticket-service
mvn spring-boot:run
```

The service starts on **http://localhost:8080**
H2 console at **http://localhost:8080/h2-console** (JDBC URL: `jdbc:h2:mem:ticketdb`)

---

## API Reference

### POST /tickets — Submit a new ticket (XML)

```bash
curl -X POST http://localhost:8080/tickets \
  -H "Content-Type: application/xml" \
  -d '<?xml version="1.0"?>
<Ticket>
  <customerId>501</customerId>
  <issueType>TECHNICAL</issueType>
  <priority>HIGH</priority>
  <description>Unable to access dashboard</description>
  <submittedAt>2025-10-22T05:30:00Z</submittedAt>
</Ticket>'
```

### GET /tickets/{id}

```bash
curl http://localhost:8080/tickets/1
```

### PUT /tickets/{id}

```bash
curl -X PUT http://localhost:8080/tickets/1 \
  -H "Content-Type: application/json" \
  -d '{"priority":"MEDIUM","status":"IN_PROGRESS"}'
```

### DELETE /tickets/{id}

```bash
curl -X DELETE http://localhost:8080/tickets/1
```

### GET /tickets (with filters)

```bash
curl "http://localhost:8080/tickets?status=OPEN&priority=HIGH"
```

---

## Ticket Prioritization Rules

| Customer Tier | Issue Type        | Effective Priority |
|---------------|-------------------|--------------------|
| ENTERPRISE    | TECHNICAL/BILLING | HIGH (forced)      |
| ENTERPRISE    | any other         | at least MEDIUM    |
| PREMIUM       | TECHNICAL/BILLING | HIGH (forced)      |
| PREMIUM       | any other         | at least MEDIUM    |
| STANDARD      | TECHNICAL         | at least MEDIUM    |
| STANDARD      | any other         | as declared        |

Customer IDs ≥ 5000 → ENTERPRISE, ≥ 1000 → PREMIUM, < 1000 → STANDARD (demo logic).

---

## ActiveMQ Retry Policy

- Up to **3 attempts** with exponential backoff (400ms → 800ms)
- On final failure: message saved to `failed_messages` table
- JMS listener logs every received event to `ticket_audit_logs`

---

## Running Tests

```bash
mvn test
```

Tests cover:
- `PrioritizationServiceTest` — all tier/issue combinations
- `TicketServiceTest` — create, update, close, not-found
- `TicketEventPublisherTest` — retry success, retry exhaustion, dead-letter store
