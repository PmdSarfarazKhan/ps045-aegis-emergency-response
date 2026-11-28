# PS045 Review and Viva Guide

## Project in one minute

**Aegis** coordinates emergency incident reports, rescue inventory, and field response dispatches. It is split into independent Spring Boot services. Eureka registers service instances, the API Gateway routes client traffic, JWTs protect requests, and each data service persists to its own PostgreSQL database.

```mermaid
flowchart LR
    Client[Control room / responder] --> Gateway[API Gateway :8090]
    Gateway -->|Eureka + load balancing| Auth[Auth :8081]
    Gateway -->|Eureka + load balancing| Incident[Incident :8082]
    Gateway -->|Eureka + load balancing| Resource[Resource :8083]
    Gateway -->|Eureka + load balancing| Response[Response :8084]
    Response -->|load-balanced REST| Incident
    Response -->|reserve / release| Resource
    Auth --> AuthDB[(aegis_auth)]
    Incident --> IncidentDB[(aegis_incident)]
    Resource --> ResourceDB[(aegis_resource)]
    Response --> ResponseDB[(aegis_response)]
    Eureka[Eureka :8761] -. service registry .- Gateway
    Eureka -. service registry .- Auth
    Eureka -. service registry .- Incident
    Eureka -. service registry .- Resource
    Eureka -. service registry .- Response
```

## Demonstration sequence

1. Start PostgreSQL and create the four databases using `scripts/create-databases.sql`.
2. Set `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, and the initial official account variables locally. The setup prompts in README keep passwords out of source files.
3. Start Eureka, Auth, Incident, Resource, Response, then Gateway. Check the Eureka page at `http://localhost:8761`.
4. Log in as the seeded official and keep the returned bearer token in the API client's authorization header.
5. Create an incident and rescue resource, dispatch the resource to that incident, and move the response through `EN_ROUTE`, `ON_SCENE`, and `COMPLETED`.
6. Read the incident and resource again: the incident should be `RESOLVED`, and the allocated quantity should be available again.

For a visual demonstration, open `http://localhost:8090` after all six applications register. Sign in as the seeded official to show the Eureka service list, JWT token panel, incident register, resource inventory, and the dispatch lifecycle. Use `docs/HACKATHON_REVIEW_GUIDE.md` for a short rubric-by-rubric talk track.

Use the complete PowerShell requests in the **API demo** section of [README.md](README.md). Do not show or share the JWT signing key or account passwords during the review.

## Questions to be ready for

**Why microservices?** Incident reporting, inventory, and response workflows can be developed, deployed, and scaled independently. Each owns its data and exposes an API to the others.

**What does Eureka do?** Services register their names and instances with Eureka. The Gateway and Response Service discover instances by service ID instead of hard-coding machine addresses.

**How does load balancing work?** Gateway routes use `lb://service-name`; Response Service uses a load-balanced `RestTemplate`. Start a second instance with a different `SERVER_PORT` to show multiple instances registered under one service ID.

**How is JWT used?** Auth hashes passwords with BCrypt and signs short-lived HS256 tokens containing the username and role. The Gateway checks the token, and each service checks it again before applying role rules.

**How do you prevent allocating unavailable resources?** Resource Service locks the resource row while it checks and decrements `availableQuantity`. It returns a unique allocation reference; that reference can release the reservation once.

**How do services coordinate a dispatch?** Response Service checks the incident, reserves the resource, stores a workflow, and changes the incident to `IN_PROGRESS`. When the response is completed or cancelled, it releases that reservation and updates the incident status.

**How are schemas created?** Each data service has a Flyway migration in its own module. Hibernate validates the migrated schema at startup.

**How was it tested?** Maven `clean verify` runs H2-backed integration tests for authentication, incident persistence, resource reservation/release, and response orchestration, plus a unit test for response-state transitions.

## Rubric evidence

- **Microservices:** four business services, Eureka registry, API Gateway, and independent database schemas.
- **JWT security:** responder registration, environment-seeded official account, BCrypt password storage, token validation, and method-level role checks.
- **CRUD and load balancing:** incident/resource CRUD, response tracking, discovery-based routes, and a repeatable second-instance demonstration.
- **Inter-service communication:** Response Service verifies incidents and reserves/releases resource stock through discovered service IDs.
- **Quality:** request validation, centralized API errors, Flyway migrations, integration/unit tests, and deployment notes in the README.

Detailed requirement traceability is in [`docs/RUBRIC_TRACEABILITY.md`](docs/RUBRIC_TRACEABILITY.md). The stakeholder survey instrument is ready in [`docs/STAKEHOLDER_QUESTIONNAIRE.md`](docs/STAKEHOLDER_QUESTIONNAIRE.md); no survey results have been collected, so the article draft in [`docs/LINKEDIN_ARTICLE_DRAFT.md`](docs/LINKEDIN_ARTICLE_DRAFT.md) labels findings as pending rather than inventing them. “DTI” is interpreted there as Design Thinking and Innovation; replace that expansion if the course uses another definition.
