# Votezy - Online Voting System

![Java](https://img.shields.io/badge/Java-17%2B-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-green)
![Spring Security](https://img.shields.io/badge/Spring%20Security-Authentication-green)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-blue)
![Vercel](https://img.shields.io/badge/Frontend-Vercel-black)
![Render](https://img.shields.io/badge/Backend-Render-purple)

## Project Overview

Votezy is a full-stack online voting system designed to
demonstrate digital election management, voter authentication,
dynamic candidate management and vote visualization.

The upgraded system supports multiple elections, allowing
registered voters to participate in different elections using
the same account while preserving previous election results.

## Live Website

[Visit Votezy](https://votezy-voting-system.vercel.app)

Deployment note: The live website may still display the
previous release until the election-management upgrade
and database migration are deployed.

## Key Features

### Unified Authentication

- Common login page for all accounts.
- Independent voter registration.
- Automatic role recognition.
- No separate administrator login page.
- Account-based election management privileges.
- Session-based authentication.
- BCrypt password hashing.

### Election Management

- Create multiple elections.
- Configure election names.
- Add candidates before voting opens.
- Edit candidate names and party names.
- Remove candidates from draft elections.
- Open and close elections.
- Preserve previous election records.
- View archived election results.

### Voting System

- Authenticated voter participation.
- One vote per voter account per election.
- Database-level duplicate vote protection.
- Election-specific candidate selection.
- Voting restricted to open elections.
- Candidate details locked during voting.

### Dashboard and Analytics

- Registered account count.
- Current election candidate count.
- Current election vote count.
- Graphical vote distribution.
- Candidate and party information.
- Current leader identification.
- Tie handling.
- Archived election results.

### Responsive User Interface

- Desktop and mobile-friendly design.
- Responsive navigation menu.
- Interactive forms and notifications.
- Role-specific navigation.
- Dynamic dashboard updates.

## Latest Upgrade

| Feature | Previous Version | Upgraded Version |
|---|---|---|
| Authentication | Separate admin and voter login | Unified login |
| Admin credentials | Separate admin password | Authorized account credentials |
| Elections | Single election | Multiple elections |
| Candidate management | Restricted after voting | Configurable in draft elections |
| Party management | Fixed during voting | Editable before voting opens |
| Voting limit | One vote per account overall | One vote per account per election |
| Previous results | Current election only | Archived election history |
| Dashboard | Combined records | Current election records |

## Election Lifecycle

```mermaid
flowchart TD
    A[Authorized Account Login] --> B[Create Draft Election]
    B --> C[Add Candidates and Parties]
    C --> D[Open Voting]
    D --> E[Voters Cast Votes]
    E --> F[Close Election]
    F --> G[Preserve Election Results]
    G --> H[View Election History]
    G --> B
```

## System Architecture

```mermaid
flowchart TD
    U[User Browser] --> F[Frontend - Vercel]
    F --> B[REST API - Spring Boot]
    B --> S[Spring Security]
    S --> L[Business Logic]
    L --> J[Spring Data JPA / JDBC]
    J --> P[Neon PostgreSQL]
```

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | HTML, CSS, JavaScript |
| UI Framework | Bootstrap |
| Data Visualization | Chart.js |
| Notifications | SweetAlert2 |
| Backend | Java, Spring Boot |
| Security | Spring Security, BCrypt, CSRF Protection |
| Database | PostgreSQL |
| Persistence | Spring Data JPA, Hibernate, JDBC |
| Build Tool | Maven |
| Containerization | Docker |
| Frontend Hosting | Vercel |
| Backend Hosting | Render |
| Database Hosting | Neon |
| Version Control | Git and GitHub |

## Project Structure

```text
Votezy_Voting/
|
|-- votezy frontend/
|   |-- index.html
|   |-- login.html
|   |-- register.html
|   |-- dashboard.html
|   |-- candidates.html
|   |-- voters.html
|   |-- voting.html
|   |-- results.html
|   |-- assets/
|   |   |-- css/
|   |   |-- js/
|   |-- vercel.json
|
|-- votezy-backend/
|   |-- src/main/java/
|   |   |-- config/
|   |   |-- controller/
|   |   |-- dto/
|   |   |-- entity/
|   |   |-- repository/
|   |   |-- service/
|   |-- src/main/resources/
|   |-- Dockerfile
|   |-- pom.xml
|
|-- .gitignore
|-- README.md
```

## Database Design

| Table | Purpose |
|---|---|
| voters | Registered accounts, password hashes and roles |
| candidates | Election-specific candidates and parties |
| votes | Recorded election-specific votes |
| elections | Election names, statuses and timestamps |
| election_state | Identifies the current election |

Each vote belongs to a specific election. A composite
unique constraint on election ID and voter ID prevents
multiple votes by the same account in an election.

## REST API Overview

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /api/auth/register | Register voter |
| POST | /api/auth/login | Authenticate account |
| POST | /api/auth/logout | End session |
| GET | /api/auth/me | Current account details |
| GET | /api/csrf | Retrieve security token |
| GET | /api/elections/current | Current election |
| POST | /api/elections/create | Create election |
| POST | /api/elections/open | Open voting |
| POST | /api/elections/close | Close election |
| GET | /api/elections/history | Election history |
| GET | /api/candidates | Current candidates |
| POST | /api/candidates/add | Add candidate |
| PUT | /api/candidates/update/{id} | Update candidate |
| DELETE | /api/candidates/delete/{id} | Remove candidate |
| POST | /api/votes/cast | Cast vote |
| GET | /api/dashboard/winner | Current leader |
| GET | /api/dashboard/vote-distribution | Vote analytics |
| GET | /api/election-results/history/{id} | Archived results |

Management operations require an authorized account.
State-changing requests require CSRF protection.

## Local Installation

### Prerequisites

- Java 17 or later
- Git
- PostgreSQL database
- Maven Wrapper included in the repository
- VS Code or IntelliJ IDEA

### Clone Repository

```bash
git clone https://github.com/Rohitrahangdale-15/Votezy-Voting-System.git
cd Votezy-Voting-System
```

### Database Configuration

Configure the following environment variables:

| Variable | Description |
|---|---|
| DB_URL | PostgreSQL JDBC connection URL |
| DB_USERNAME | Database username |
| DB_PASSWORD | Database password |
| PORT | Backend server port |
| VOTEZY_COOKIES_SECURE | Enable secure session cookies |

The upgraded database schema and election-state record
must be initialized before running the new backend.

Use a separate development database for local testing.
Never commit database credentials to GitHub.

### Start Backend

```powershell
cd votezy-backend
.\mvnw.cmd spring-boot:run
```

### Start Frontend

Serve the frontend directory using Spring Boot static
resources or configure a frontend host with an API
proxy to the Spring Boot backend.

## Security Features

- Role-based access control.
- BCrypt password hashing.
- Session-based authentication.
- CSRF protection.
- Server-side input validation.
- Database-level duplicate vote prevention.
- Election-specific candidate validation.
- Restricted candidate changes during voting.
- Environment-based database credentials.

## Deployment

| Component | Platform |
|---|---|
| Frontend | Vercel |
| Backend | Render |
| Database | Neon PostgreSQL |
| Source Code | GitHub |

## Developers

Votezy is a collaborative full-stack development project.

| Developer | GitHub Profile |
|---|---|
| Rohit Rahangdale | [@Rohitrahangdale-15](https://github.com/Rohitrahangdale-15) |
| Paridhi Turkar | [@paridhi-turkar3](https://github.com/paridhi-turkar3) |

## Project Purpose

Developed as an academic full-stack project to demonstrate
Java backend development, database integration, authentication,
election management and cloud deployment.

Votezy is intended for educational demonstrations.
It is not a certified public election platform and does
not provide verified voter eligibility or anonymous ballots.

---

Developed collaboratively by Rohit Rahangdale and Paridhi Turkar.
