# Finance Data Processing and Access Control Backend

A Spring Boot REST API backend for a finance dashboard system with role-based access control, financial records management, and summary analytics.

---

## Tech Stack

| Layer        | Technology              |
|--------------|-------------------------|
| Language     | Java 19                 |
| Framework    | Spring Boot 3.2         |
| Database     | H2 (In-Memory)          |
| ORM          | Spring Data JPA         |
| Build Tool   | Maven                   |
| API Type     | REST                    |

---

## Project Structure

```
src/main/java/com/finance/
├── FinanceApplication.java          # Entry point
├── model/
│   ├── User.java                    # User entity (roles, status)
│   └── Transaction.java             # Financial record entity
├── repository/
│   ├── UserRepository.java          # User DB operations
│   └── TransactionRepository.java  # Transaction queries + aggregations
├── service/
│   ├── UserService.java             # User business logic
│   └── TransactionService.java     # Transaction + dashboard logic
├── controller/
│   ├── AppController.java           # Health check + global error handler
│   ├── UserController.java          # User CRUD APIs
│   ├── TransactionController.java  # Transaction CRUD APIs
│   └── DashboardController.java    # Dashboard summary APIs
└── middleware/
    ├── AccessControlFilter.java     # Mock auth + role enforcement
    └── SecurityConfig.java          # Spring Security config
```

---

## Setup & Running

### Prerequisites
- Java 19+
- Maven (or use `./mvnw` wrapper)

### Run Locally

```bash
# Clone the repo
git clone <your-repo-url>
cd finance-backend

# Run the app
./mvnw spring-boot:run
```

The server starts at: `http://localhost:8080`

### H2 Database Console
Access at: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:financedb`
- Username: `sa`
- Password: *(empty)*

---

## Authentication (Mock)

Since this is an assessment project, authentication is simulated using a request header:

```
X-User-Id: <user_id>
```

Include this header in every request. The system will resolve the user and enforce their role.

**Pre-seeded users:**

| ID | Name           | Role    | Status   |
|----|----------------|---------|----------|
| 1  | Admin User     | ADMIN   | ACTIVE   |
| 2  | Analyst User   | ANALYST | ACTIVE   |
| 3  | Viewer User    | VIEWER  | ACTIVE   |
| 4  | Inactive User  | VIEWER  | INACTIVE |

---

## Role-Based Access Control

| Action                        | VIEWER | ANALYST | ADMIN |
|-------------------------------|--------|---------|-------|
| View transactions             | ✅     | ✅      | ✅    |
| View recent activity          | ✅     | ✅      | ✅    |
| View dashboard summary        | ❌     | ✅      | ✅    |
| View category totals          | ❌     | ✅      | ✅    |
| View monthly trends           | ❌     | ✅      | ✅    |
| Create/Update/Delete records  | ❌     | ❌      | ✅    |
| Manage users                  | ❌     | ❌      | ✅    |

---

## API Endpoints

### Health Check
```
GET /api/health
```
No auth required. Returns server status.

---

### User Management

| Method | Endpoint          | Description          | Access  |
|--------|-------------------|----------------------|---------|
| GET    | /api/users        | List all users       | ADMIN   |
| GET    | /api/users/{id}   | Get user by ID       | ADMIN / Self |
| POST   | /api/users        | Create new user      | ADMIN   |
| PATCH  | /api/users/{id}   | Update role/status   | ADMIN   |
| DELETE | /api/users/{id}   | Delete user          | ADMIN   |

**Create User — Request Body:**
```json
{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "pass123",
  "role": "ANALYST"
}
```

---

### Financial Records (Transactions)

| Method | Endpoint                 | Description             | Access       |
|--------|--------------------------|-------------------------|--------------|
| GET    | /api/transactions        | List/filter transactions| ALL          |
| GET    | /api/transactions/{id}   | Get transaction by ID   | ALL          |
| POST   | /api/transactions        | Create transaction      | ADMIN        |
| PUT    | /api/transactions/{id}   | Update transaction      | ADMIN        |
| DELETE | /api/transactions/{id}   | Soft delete transaction | ADMIN        |

**Filter Query Parameters:**
```
?type=INCOME
?type=EXPENSE
?category=Salary
?startDate=2026-01-01&endDate=2026-03-31
?type=EXPENSE&startDate=2026-02-01&endDate=2026-02-28
```

**Create Transaction — Request Body:**
```json
{
  "amount": 50000.00,
  "type": "INCOME",
  "category": "Salary",
  "date": "2026-03-01",
  "notes": "March salary"
}
```

---

### Dashboard Summary APIs

| Method | Endpoint                          | Description                       | Access          |
|--------|-----------------------------------|-----------------------------------|-----------------|
| GET    | /api/dashboard/summary            | Total income, expense, net balance| ANALYST, ADMIN  |
| GET    | /api/dashboard/category-totals    | Totals grouped by category        | ANALYST, ADMIN  |
| GET    | /api/dashboard/monthly-trends     | Monthly income/expense trends     | ANALYST, ADMIN  |
| GET    | /api/dashboard/recent-activity    | Last 5 transactions               | ALL             |

---

## Sample curl Commands

```bash
# Health check
curl http://localhost:8080/api/health

# Get all transactions (as Viewer)
curl -H "X-User-Id: 3" http://localhost:8080/api/transactions

# Get dashboard summary (as Analyst)
curl -H "X-User-Id: 2" http://localhost:8080/api/dashboard/summary

# Create a transaction (as Admin)
curl -X POST http://localhost:8080/api/transactions \
  -H "X-User-Id: 1" \
  -H "Content-Type: application/json" \
  -d '{"amount": 25000, "type": "INCOME", "category": "Freelance", "date": "2026-04-01", "notes": "New project"}'

# Try forbidden action (Viewer creating a transaction) - returns 403
curl -X POST http://localhost:8080/api/transactions \
  -H "X-User-Id: 3" \
  -H "Content-Type: application/json" \
  -d '{"amount": 100, "type": "EXPENSE", "category": "Food", "date": "2026-04-01"}'
```

---

## Assumptions Made

1. **Mock Authentication**: Used `X-User-Id` header instead of JWT tokens for simplicity. In production, this would be replaced with proper JWT-based authentication.
2. **In-Memory Database**: H2 is used so no external DB setup is needed. Data resets on restart.
3. **Soft Delete**: Transactions are not permanently deleted — a `deleted` flag is set to `true` to preserve data integrity.
4. **Role Hierarchy**: ADMIN > ANALYST > VIEWER. Admin inherits all analyst and viewer permissions.
5. **Password Storage**: Passwords stored as plain text for this assessment. Production systems would use bcrypt hashing.

---

## Design Decisions

- **Separation of Concerns**: Controllers handle HTTP, Services handle business logic, Repositories handle data access.
- **Filter-based Auth**: `AccessControlFilter` runs before every request to validate and inject the current user.
- **Aggregation Queries**: Dashboard endpoints use JPQL aggregate queries directly in the repository layer for efficiency.
- **Input Validation**: `@Valid` annotations with `@NotNull`, `@NotBlank`, `@Positive` ensure data integrity at the API boundary.
