# OpenShop

OpenShop is a RESTful e-commerce API built with Spring Boot. It provides endpoints for managing products, categories, shopping carts, orders, and user authentication.

## Features

- User authentication with JWT access tokens and rotating refresh tokens
- Product and category management
- Shopping cart functionality
- Order processing with stock management and PDF invoices
- Admin-specific endpoints
- Enhanced logging with MDC (Mapped Diagnostic Context)

## Getting Started

### Prerequisites

- Java 21
- Maven
- MySQL
- Node.js 22+ (for the frontend)

### Configuration

The backend reads its configuration from environment variables. Copy `.env.example` and set:

- `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`
- `JWT_SECRET_KEY` (Base64-encoded, at least 32 bytes)
- `JWT_EXPIRATION_TIME` (milliseconds)
- `JWT_REFRESH_EXPIRATION_TIME` (milliseconds, optional; defaults to 7 days)
- `ALLOWED_ORIGINS` (comma-separated frontend origins)
- `ADMIN_EMAIL` / `ADMIN_PASSWORD` (optional: seeds an initial admin account on startup if the email does not exist)

### Backend

```bash
export $(grep -v '^#' .env | xargs)
mvn spring-boot:run
```

Swagger UI is available at `http://localhost:8080/swagger-ui/index.html`.

### Frontend

```bash
cd frontend
npm install
npm run dev
```

The Vite dev server proxies `/api` and `/actuator` to `http://localhost:8080`.

## Technologies Used

- Spring Boot 3.3.8
- Spring Security
- Spring Data JPA
- JWT Authentication
- MySQL
- Lombok
- MapStruct
- Swagger/OpenAPI
- SLF4J/Logback with MDC

## Project Structure

- `controller`: REST API endpoints
- `service`: Business logic
- `repository`: Data access layer
- `entity`: Database models
- `dto`: Data transfer objects
- `config`: Application configuration
- `security`: Authentication and authorization
- `filter`: Request filters including MDC filter
- `util`: Utility classes including MDC utilities
- `frontend`: React + Vite storefront and admin UI

