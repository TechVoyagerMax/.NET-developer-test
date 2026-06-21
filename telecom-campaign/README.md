# Telecom Customer Service Campaign

A Spring Boot REST application that manages a 1-week loyalty-discount campaign for a telecom company.
Agents submit daily reward forms, a monthly CSV purchase report is imported, and the merged results
are exposed through a secure API for CRM integrations.

---

## Table of Contents

1. [What the Application Does](#what-the-application-does)
2. [Architecture & Package Structure](#architecture--package-structure)
3. [What Every Class Represents](#what-every-class-represents)
4. [Technology Stack](#technology-stack)
5. [Setup & Running](#setup--running)
6. [API Endpoints](#api-endpoints)
7. [SOAP Integration (FindPerson)](#soap-integration-findperson)
8. [CSV Import Format](#csv-import-format)
9. [Security (API Key)](#security-api-key)
10. [Business Rules](#business-rules)
11. [Running Tests](#running-tests)
12. [End-to-End Usage Walkthrough](#end-to-end-usage-walkthrough)

---

## What the Application Does

```
Week 1 (campaign)
  Agents fill daily form → POST /api/rewards
  System validates customer via SOAP FindPerson
  Max 5 customers / agent / day, 7-day campaign

One month later
  Company receives CSV with successful purchases
  POST /api/imports/csv  ← uploads the file

Any time
  GET /api/reports/campaign  ← merged result for CRM
```

---

## Architecture & Package Structure

```
telecom-campaign/
├── pom.xml                                   Maven build (Java 17, Spring Boot 3.2)
│
└── src/
    ├── main/
    │   ├── java/com/telecom/campaign/
    │   │   ├── CampaignApplication.java      Spring Boot entry point (@SpringBootApplication)
    │   │   │
    │   │   ├── config/
    │   │   │   └── AppConfig.java            Reads campaign rules from application.properties
    │   │   │
    │   │   ├── domain/
    │   │   │   ├── model/
    │   │   │   │   ├── Agent.java            JPA entity — an employee who submits rewards
    │   │   │   │   ├── Reward.java           JPA entity — one customer reward per form submission
    │   │   │   │   └── PurchaseRecord.java   JPA entity — one row from the monthly CSV
    │   │   │   └── repository/
    │   │   │       ├── AgentRepository.java
    │   │   │       ├── RewardRepository.java
    │   │   │       └── PurchaseRecordRepository.java
    │   │   │
    │   │   ├── soap/
    │   │   │   ├── FindPersonClient.java     Calls the SOAP service over HTTP/HTTPS
    │   │   │   └── model/
    │   │   │       └── PersonInfo.java       Maps the Person object from the SOAP response
    │   │   │
    │   │   ├── csv/
    │   │   │   └── CsvParser.java            Parses any CSV into List<Map<column, value>>
    │   │   │
    │   │   ├── service/
    │   │   │   ├── AgentService.java         Create / look up agents
    │   │   │   ├── CustomerLookupService.java  Wraps FindPersonClient for the service layer
    │   │   │   ├── RewardService.java        Core business logic — enforces all campaign rules
    │   │   │   ├── CsvImportService.java     Parses CSV and persists PurchaseRecord rows
    │   │   │   └── ReportService.java        Merges Reward + PurchaseRecord for CRM output
    │   │   │
    │   │   ├── api/
    │   │   │   ├── GlobalExceptionHandler.java  Converts exceptions → JSON error responses
    │   │   │   ├── dto/
    │   │   │   │   ├── AgentRequest.java
    │   │   │   │   ├── RewardRequest.java
    │   │   │   │   ├── RewardResponse.java
    │   │   │   │   ├── CampaignResultDto.java
    │   │   │   │   └── ImportResultDto.java
    │   │   │   └── controller/
    │   │   │       ├── AgentController.java      POST/GET /api/agents
    │   │   │       ├── RewardController.java     POST/GET /api/rewards
    │   │   │       ├── CustomerController.java   GET /api/customers/search
    │   │   │       ├── ImportController.java     POST /api/imports/csv
    │   │   │       └── ReportController.java     GET /api/reports/campaign
    │   │   │
    │   │   └── security/
    │   │       ├── ApiKeyFilter.java          Checks X-API-KEY header on every request
    │   │       └── SecurityConfig.java        Registers the filter, disables sessions/CSRF
    │   │
    │   └── resources/
    │       └── application.properties         All configuration (DB, campaign dates, API key)
    │
    └── test/
        ├── java/.../service/
        │   └── RewardServiceTest.java         Unit tests for all 5 business rules
        └── resources/
            └── sample_purchases.csv           Sample CSV for manual testing
```

---

## What Every Class Represents

### Domain Models (`domain/model/`)

| Class | Table | Purpose |
|---|---|---|
| `Agent` | `agents` | An employee who can submit reward forms. Identified by email. |
| `Reward` | `rewards` | One customer reward submitted by an agent on a specific day. `customerId` stores the customer's SSN retrieved from the SOAP service. |
| `PurchaseRecord` | `purchase_records` | One row from the monthly CSV. `customerId` must match `Reward.customerId` to link the two. |

### Repositories (`domain/repository/`)

Spring Data JPA interfaces — no implementation needed, Spring generates the SQL.

- `RewardRepository.countByAgentIdAndRewardDate(...)` — used to enforce the 5/day limit
- `RewardRepository.existsByAgentIdAndCustomerIdAndRewardDate(...)` — prevents duplicates
- `PurchaseRecordRepository.existsByCustomerIdAndPurchaseDate(...)` — skips duplicate CSV rows

### Services (`service/`)

| Class | Responsibility |
|---|---|
| `AgentService` | Create agents, look them up by ID. |
| `CustomerLookupService` | Thin wrapper around `FindPersonClient`. Returns `Optional<PersonInfo>`. |
| `RewardService` | Validates all 5 campaign rules (see [Business Rules](#business-rules)), calls SOAP, saves the reward. |
| `CsvImportService` | Reads the uploaded file via `CsvParser`, validates each row, saves `PurchaseRecord` entities, reports errors per row. |
| `ReportService` | Loads all rewards and all purchase records, builds a lookup map (`customerId → PurchaseRecord`), and produces the merged result list. |

### SOAP Integration (`soap/`)

| Class | Responsibility |
|---|---|
| `FindPersonClient` | Builds a SOAP 1.1 envelope, sends it to `http://www.crcind.com/csp/samples/SOAP.Demo.cls` via Apache HttpClient 5, parses the XML response with DOM. SSL verification is disabled (`soap.ssl-bypass=true`) because the demo server's certificate has expired. |
| `PersonInfo` | Plain Java object that maps the `<Person>` element from the SOAP response (Name, SSN, DOB, Home address). The SSN becomes the `customerId` used throughout the system. |

### Security (`security/`)

| Class | Responsibility |
|---|---|
| `ApiKeyFilter` | A `OncePerRequestFilter` that reads the `X-API-KEY` header and returns `401 Unauthorized` if it is missing or incorrect. |
| `SecurityConfig` | Registers the filter into the Spring Security chain. CSRF is disabled (stateless REST), no sessions are created. |

### Config (`config/`)

| Class | Responsibility |
|---|---|
| `AppConfig` | Parses `campaign.start-date`, computes the end date, exposes `isWithinCampaignPeriod(LocalDate)` and `getMaxRewardsPerAgentPerDay()`. Single source of truth for campaign rules. |

---

## Technology Stack

| Concern | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2 |
| REST API | Spring Web (spring-boot-starter-web) |
| Database | MySQL 8 via Spring Data JPA + Hibernate |
| SOAP client | Apache HttpClient 5 (manual XML / DOM) |
| CSV parsing | OpenCSV 5.9 |
| Security | Spring Security — custom API-key filter |
| Validation | Jakarta Bean Validation (spring-boot-starter-validation) |
| Build | Maven |
| Boilerplate reduction | Lombok |
| Unit tests | JUnit 5 + Mockito |

---

## Setup & Running

### Prerequisites

- Java 17+
- Maven 3.8+
- MySQL 8 running locally

### 1. Create the MySQL database

```sql
CREATE DATABASE telecom_campaign;
-- Hibernate will create the tables automatically on first start (ddl-auto=update)
```

### 2. Configure the application

Open `src/main/resources/application.properties` and set your MySQL credentials:

```properties
spring.datasource.username=root
spring.datasource.password=YOUR_PASSWORD
```

Adjust the campaign window if needed (must include today for the reward endpoint to work during demo):

```properties
campaign.start-date=2026-06-16
campaign.duration-days=7
```

Change the API key to something secret:

```properties
api.key=telecom-secret-key-2026
```

### 3. Build

```bash
cd telecom-campaign
mvn clean package -DskipTests
```

### 4. Run

```bash
mvn spring-boot:run
```

Or run the JAR directly:

```bash
java -jar target/campaign-1.0.0.jar
```

The application starts on **http://localhost:8080**.

---

## API Endpoints

Every request must include:

```
X-API-KEY: telecom-secret-key-2026
```

### Agents

| Method | URL | Body / Params | Description |
|---|---|---|---|
| `POST` | `/api/agents` | `{"name":"…","email":"…"}` | Register a new agent |
| `GET` | `/api/agents` | — | List all agents |
| `GET` | `/api/agents/{id}` | — | Get one agent |

### Customers (SOAP lookup)

| Method | URL | Params | Description |
|---|---|---|---|
| `GET` | `/api/customers/search` | `?name=Smith` | Search for a customer via SOAP |

### Rewards (daily form)

| Method | URL | Body | Description |
|---|---|---|---|
| `POST` | `/api/rewards` | `{"agentId":1,"customerName":"Smith, John"}` | Submit a reward for a customer |
| `GET` | `/api/rewards` | — | List all rewards |
| `GET` | `/api/rewards/agent/{id}` | — | List rewards by agent |

### CSV Import

| Method | URL | Body | Description |
|---|---|---|---|
| `POST` | `/api/imports/csv` | `multipart/form-data`, field=`file` | Upload the monthly purchase CSV |

### Reports

| Method | URL | Description |
|---|---|---|
| `GET` | `/api/reports/campaign` | Full merged result list (rewards + purchases) |
| `GET` | `/api/reports/campaign/summary` | Totals: rewarded / purchased / not purchased |

---

## SOAP Integration (FindPerson)

**Service URL:** `http://www.crcind.com/csp/samples/SOAP.Demo.cls`
**WSDL:** `http://www.crcind.com/csp/samples/SOAP.Demo.cls?WSDL`

This is the InterSystems Caché SOAP Demo service. It provides a `FindPerson` operation that accepts
a name string and returns a list of `Person` objects with these fields:

```xml
<Person>
  <Name>Smith, John A</Name>
  <SSN>555-12-3456</SSN>
  <DOB>1960-04-07</DOB>
  <Home>
    <Street>154 Cedar Street</Street>
    <City>Springfield</City>
    <State>NY</State>
    <Zip>10014</Zip>
  </Home>
</Person>
```

**How we use it:**
1. When an agent submits `POST /api/rewards` with a `customerName`, the system calls `FindPerson(customerName)`.
2. If found: the customer's **SSN becomes the `customerId`** stored in the `rewards` table and `soapVerified=true`.
3. If the service is unreachable (expired certificate, network error): the reward is stored with an `UNVERIFIED-NAME` id and `soapVerified=false`. No reward is rejected purely because of SOAP unavailability.

**SSL note:** The demo server certificate has expired. `soap.ssl-bypass=true` in `application.properties`
configures the HTTP client to accept any certificate. This is only acceptable for this demo scenario.

---

## CSV Import Format

The file must be UTF-8 encoded CSV with these headers (case-insensitive):

```
customerId,customerName,purchaseDate,amount,status
```

| Column | Required | Format | Notes |
|---|---|---|---|
| `customerId` | Yes | String | Must match the SSN stored in `Reward.customerId` |
| `customerName` | No | String | Display name, for readability |
| `purchaseDate` | Yes | YYYY-MM-DD | ISO date |
| `amount` | Yes | Decimal | e.g. `150.00` |
| `status` | Yes | String | `SUCCESSFUL`, `FAILED`, `PENDING` |

A sample file is at `src/test/resources/sample_purchases.csv`.

**Duplicate rows** (same `customerId` + `purchaseDate`) are silently skipped.
Each row is processed independently — row errors are reported but do not stop the import.

---

## Security (API Key)

All endpoints are protected by the `X-API-KEY` header.

```bash
# Valid request
curl -H "X-API-KEY: telecom-secret-key-2026" http://localhost:8080/api/agents

# Missing key → 401
curl http://localhost:8080/api/agents
# {"error":"Unauthorized — include a valid X-API-KEY header"}
```

**CRM integration:** Configure the CRM system to include the header in every HTTP request.
The key is stored in `application.properties → api.key`.

---

## Business Rules

All five rules are enforced in `RewardService.submit()`:

| # | Rule | Error |
|---|---|---|
| 1 | Today must be within the campaign window (start-date + duration-days) | `400 Campaign is not active` |
| 2 | The `agentId` must exist in the `agents` table | `404 Agent not found` |
| 3 | The agent must have fewer than 5 rewards today | `400 Daily limit reached` |
| 4 | The same customer cannot be rewarded twice by the same agent on the same day | `400 already been rewarded` |
| 5 | Customer is looked up via SOAP; missing customer is a warning, not a blocker | reward stored as unverified |

---

## Running Tests

```bash
mvn test
```

`RewardServiceTest` covers all 5 rules with Mockito — no database required.

---

## End-to-End Usage Walkthrough

### Step 1 — Start the app

```bash
mvn spring-boot:run
```

### Step 2 — Register an agent

```bash
curl -s -X POST http://localhost:8080/api/agents \
  -H "X-API-KEY: telecom-secret-key-2026" \
  -H "Content-Type: application/json" \
  -d '{"name":"Ana Popovic","email":"ana@telecom.com"}'
```

Response includes the agent `id` (e.g. `1`).

### Step 3 — Search for a customer (optional, uses SOAP)

```bash
curl -s "http://localhost:8080/api/customers/search?name=Smith" \
  -H "X-API-KEY: telecom-secret-key-2026"
```

### Step 4 — Submit a reward (the daily form)

```bash
curl -s -X POST http://localhost:8080/api/rewards \
  -H "X-API-KEY: telecom-secret-key-2026" \
  -H "Content-Type: application/json" \
  -d '{"agentId":1,"customerName":"Smith, John A"}'
```

The response shows `soapVerified: true/false` and the current `dailyRewardCount`.

Try submitting 6 times for the same agent on the same day — the 6th returns `400 Daily limit reached`.

### Step 5 — Upload the monthly purchase CSV

```bash
curl -s -X POST http://localhost:8080/api/imports/csv \
  -H "X-API-KEY: telecom-secret-key-2026" \
  -F "file=@src/test/resources/sample_purchases.csv"
```

Response shows how many rows were inserted, skipped, and any errors.

### Step 6 — View the merged campaign report

```bash
curl -s http://localhost:8080/api/reports/campaign \
  -H "X-API-KEY: telecom-secret-key-2026"
```

Each entry shows the customer's reward record linked with their purchase status.

```bash
curl -s http://localhost:8080/api/reports/campaign/summary \
  -H "X-API-KEY: telecom-secret-key-2026"
```

Returns:
```json
{
  "totalRewarded": 5,
  "purchased": 3,
  "notPurchased": 2
}
```

---

## How the Data Flows

```
Agent
  │
  ├─ POST /api/rewards ──► RewardService
  │                            │
  │                     ┌──── FindPersonClient ──► SOAP crcind.com
  │                     │          │
  │                     │     PersonInfo.ssn → customerId
  │                     │
  │                  rewards table
  │
  │
CSV file
  │
  ├─ POST /api/imports/csv ──► CsvImportService ──► purchase_records table
  │
  │
  └─ GET /api/reports/campaign ──► ReportService
                                       │
                                  JOIN on customerId
                                       │
                                 CampaignResultDto[]  ──► CRM system
```
