# Payment Processing System

## Overview

A robust, production-ready backend application that handles payment processing through integration with Authorize.Net Sandbox API. This system provides a complete RESTful API for processing various payment operations including purchases, authorizations, captures, cancellations, and refunds.

**Key Capabilities:**
- Secure payment processing with Authorize.Net integration
- JWT-based authentication and authorization
- Comprehensive transaction and order management
- Full audit trail of all payment operations
- RESTful API design with clear error handling
- Unit test coverage ≥60%

**Architecture:**
The application follows a layered architecture with clear separation of concerns:
- **Presentation Layer**: REST controllers handling HTTP requests/responses
- **Service Layer**: Business logic and transaction orchestration
- **Integration Layer**: Authorize.Net SDK wrapper for payment gateway communication
- **Persistence Layer**: JPA repositories for data access
- **Security Layer**: JWT authentication and authorization

## Features

- **Purchase**: Single-step authorization and capture in one transaction
- **Authorize**: Two-step payment flow - authorization (step 1)
- **Capture**: Two-step payment flow - capture previously authorized transaction (step 2)
- **Cancel**: Void an authorized transaction before it's captured
- **Refund**: Full and partial refunds on completed transactions

## Technology Stack

- Java 17
- Spring Boot 3.2.0
- Spring Security (JWT)
- Spring Data JPA
- Authorize.Net Java SDK 2.0.2
- PostgreSQL (default for all profiles); optional H2 dev profile if needed
- JUnit 5 + Mockito (testing)
- JaCoCo (code coverage)

## Quick Start

**Quick Start (PostgreSQL default):**

```bash
# Set optional gateway/JWT secrets
export AUTHORIZE_NET_API_LOGIN_ID=your_api_login_id
export AUTHORIZE_NET_TRANSACTION_KEY=your_transaction_key
export JWT_SECRET=your-256-bit-secret-key-minimum-32-characters-long

# Ensure Postgres is running locally (default: paymentdb/paymentuser/paymentpass)

mvn clean install
mvn spring-boot:run
# App: http://localhost:8080
```

**Optional: Run with H2 (in-memory) using profile `h2`:**

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
# H2 console: http://localhost:8080/h2-console
```

## Prerequisites

Before setting up the application, ensure you have the following installed:

- **Java 17 or higher** - Verify with `java -version`
- **Maven 3.6+** - Verify with `mvn -version`
- **Authorize.Net Sandbox account** - Get credentials from [Authorize.Net Developer Center](https://developer.authorize.net/)
- **PostgreSQL 12+** (default for all profiles)

## Setup Instructions

### 1. Clone the Repository

```bash
git clone <repository-url>
cd Payment_Processing_System
```

### 2. Configure Authorize.Net Credentials

Set environment variables or update `application.properties`:

```properties
authorize.net.api.login.id=YOUR_API_LOGIN_ID
authorize.net.transaction.key=YOUR_TRANSACTION_KEY
authorize.net.environment=sandbox
```

Or set environment variables:

```bash
export AUTHORIZE_NET_API_LOGIN_ID=your_api_login_id
export AUTHORIZE_NET_TRANSACTION_KEY=your_transaction_key
```

### 3. Configure JWT Secret

Set JWT secret in `application.properties` or as environment variable:

```properties
jwt.secret=your-256-bit-secret-key-change-this-in-production-minimum-32-characters
```

Or:

```bash
export JWT_SECRET=your-256-bit-secret-key-change-this-in-production-minimum-32-characters
```

### 4. Database Setup

#### PostgreSQL (Default)

**Step 1: Install PostgreSQL**

**Windows:**
```bash
# Download and install from https://www.postgresql.org/download/windows/
# Or use chocolatey:
choco install postgresql
```

**macOS:**
```bash
brew install postgresql
brew services start postgresql
```

**Linux (Ubuntu/Debian):**
```bash
sudo apt-get update
sudo apt-get install postgresql postgresql-contrib
sudo systemctl start postgresql
```

**Step 2: Create Database**

```bash
# Connect to PostgreSQL
psql -U postgres

# Create database and user
CREATE DATABASE paymentdb;
CREATE USER paymentuser WITH PASSWORD 'your_secure_password';
GRANT ALL PRIVILEGES ON DATABASE paymentdb TO paymentuser;
\q
```

**Step 3: Configure Application**

Defaults are already set in `application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/paymentdb
spring.datasource.username=paymentuser
spring.datasource.password=paymentpass
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.hibernate.ddl-auto=update
```

Override via environment variables:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/paymentdb
export SPRING_DATASOURCE_USERNAME=paymentuser
export SPRING_DATASOURCE_PASSWORD=your_secure_password
```

**Step 4: Run (default uses Postgres)**

```bash
mvn spring-boot:run
```

**Optional H2 profile (ephemeral) for quick dev only:**

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

### 5. Build the Project

```bash
# Clean and compile
mvn clean compile

# Run tests and build
mvn clean install

# Skip tests (if needed)
mvn clean install -DskipTests
```

### 6. Run the Application

#### Development Mode (H2 Database)

```bash
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

#### Production Mode (PostgreSQL)

```bash
# Using Maven
mvn spring-boot:run -Dspring-boot.run.profiles=prod

# Or using JAR
java -jar target/payment-processor-1.0.0.jar --spring.profiles.active=prod
```

#### Verify Application is Running

- If using Docker: app listens on `http://localhost:8080`; DB on `localhost:5433`.

1. Check health: `http://localhost:8080/actuator/health` (if actuator is enabled)
2. Check logs for: `Started PaymentProcessorApplication`
3. Test login endpoint: `POST http://localhost:8080/api/auth/login`

**Application Startup Sequence:**
1. Spring Boot initializes
2. Database connection established (H2 or PostgreSQL)
3. JPA creates/updates tables automatically
4. Security configuration loads
5. Application ready on port 8080

## Testing

### Run All Tests

```bash
mvn test
```

### Run Tests with Coverage Report

```bash
mvn clean test jacoco:report
```

Coverage report will be generated at: `target/site/jacoco/index.html`

### Coverage Requirement

The project maintains ≥60% code coverage as required.

### Test Authorize.Net Integration

For integration testing with Authorize.Net Sandbox, use test card numbers:

- **Success**: 4111111111111111
- **Decline**: 4000000000000002
- **Error**: 4000000000000119

## Background Workers

### Current Implementation

**This application uses synchronous processing** - all payment operations are processed immediately within the HTTP request/response cycle. There are no background workers or asynchronous job processors in the current implementation.

**Processing Model:**
- All payment operations (Purchase, Authorize, Capture, Cancel, Refund) are executed synchronously
- The API waits for Authorize.Net response before returning to the client
- Transaction state is updated immediately in the database
- No queuing or background job processing

### Why Synchronous?

The current implementation prioritizes:
- **Simplicity**: Easier to understand, debug, and maintain
- **Immediate Feedback**: Clients receive instant confirmation of payment status
- **Transaction Consistency**: All operations complete atomically
- **Lower Latency**: No queue overhead for typical payment volumes

### Monitoring Background Workers

If background workers are implemented, monitor them via:
- Application logs
- Spring Actuator endpoints (`/actuator/scheduledtasks`)
- Database job status tables
- Health check endpoints

## Running the Application - Detailed Guide

### Development Environment

1. **Start the Application:**
   ```bash
   mvn spring-boot:run
   ```

2. **Verify Database Connection:**
   - H2 Console: `http://localhost:8080/h2-console`
   - Check application logs for "HikariPool" connection messages

3. **Test Authentication:**
   ```bash
   curl -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"testuser","password":"password"}'
   ```

4. **Test Payment Endpoint:**
   ```bash
   # Get token from login response, then:
   curl -X POST http://localhost:8080/api/payments/purchase \
     -H "Authorization: Bearer YOUR_TOKEN" \
     -H "Content-Type: application/json" \
     -d '{
       "amount": 100.00,
       "cardNumber": "4111111111111111",
       "expirationDate": "12/25",
       "cvv": "123"
     }'
   ```

### Production Environment

1. **Build JAR:**
   ```bash
   mvn clean package -DskipTests
   ```

2. **Run with Production Profile:**
   ```bash
   java -jar target/payment-processor-1.0.0.jar \
     --spring.profiles.active=prod \
     --spring.datasource.url=jdbc:postgresql://localhost:5432/paymentdb \
     --spring.datasource.username=paymentuser \
     --spring.datasource.password=your_password
   ```

3. **Run as Service (Linux):**
   ```bash
   # Create systemd service file: /etc/systemd/system/payment-processor.service
   [Unit]
   Description=Payment Processing System
   After=postgresql.service
   
   [Service]
   User=paymentuser
   ExecStart=/usr/bin/java -jar /opt/payment-processor/payment-processor-1.0.0.jar
   Restart=always
   
   [Install]
   WantedBy=multi-user.target
   
   # Enable and start
   sudo systemctl enable payment-processor
   sudo systemctl start payment-processor
   ```

### Troubleshooting

**Application won't start:**
- Check Java version: `java -version` (must be 17+)
- Check port 8080 is available: `netstat -an | grep 8080`
- Check database connection in logs

**Database connection errors:**
- Verify PostgreSQL is running: `sudo systemctl status postgresql`
- Check credentials in `application.properties`
- Verify database exists: `psql -U postgres -l`

**Authorize.Net errors:**
- Verify API credentials are correct
- Check network connectivity
- Review Authorize.Net sandbox status

## Project Structure

```
src/
├── main/
│   ├── java/com/payment/processor/
│   │   ├── config/          # Configuration classes
│   │   ├── controller/       # REST controllers
│   │   ├── dto/             # Data Transfer Objects
│   │   ├── entity/          # JPA entities
│   │   ├── exception/       # Exception handlers
│   │   ├── integration/     # Authorize.Net integration
│   │   ├── repository/      # JPA repositories
│   │   ├── security/        # JWT security
│   │   └── service/         # Business logic
│   └── resources/
│       └── application.properties
└── test/
    └── java/com/payment/processor/
        └── [test classes]
```

## Security

- JWT-based authentication for all payment endpoints
- Token expiration: 1 hour (configurable)
- HTTPS required in production
- Card data is masked in logs and stored encrypted

## Error Handling

The application provides comprehensive error handling:

- **400 Bad Request**: Validation errors, invalid state
- **401 Unauthorized**: JWT authentication failures
- **404 Not Found**: Transaction/Order not found
- **409 Conflict**: State conflicts
- **502 Bad Gateway**: Authorize.Net API failures
- **500 Internal Server Error**: Unexpected errors

## License

This project is for educational/demonstration purposes.

## Author

Payment Processing System - Authorize.Net Integration
