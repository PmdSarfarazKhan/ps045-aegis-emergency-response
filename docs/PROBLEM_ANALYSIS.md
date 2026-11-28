# PS045 — Problem Analysis and Requirement Specification

## 1. Problem statement

During a flood, fire, storm, or public emergency, reports often arrive through separate channels while operations teams track people, equipment, and dispatches in disconnected lists. This makes it difficult to answer four time-critical questions: **what happened, where is it, what capacity is available, and who is responding?** Stale inventory can cause double assignment, while disconnected status updates delay coordination between a control room and field teams.

The Aegis prototype provides a shared API-backed operations view for incident reports, rescue assets, and response workflows. It is an academic coordination prototype, not a certified life-safety dispatch product. A real deployment would need resilient communications, identity governance, audit retention, geographic data, operational procedures, and disaster-recovery validation.

## 2. Stakeholders and needs

| Stakeholder | Need | Aegis capability |
| --- | --- | --- |
| Emergency official / control room | Prioritize reports and manage inventory | Incident register, severity/status, official-only resource administration |
| Field responder | Report conditions and see/advance an assigned response | Responder login, incident reporting, response ledger and status updates |
| Resource coordinator | Avoid assigning unavailable equipment | Available quantity, atomic reservation, allocation reference and release |
| Operations lead | See service availability and response progress | Eureka registration panel and response workflow |
| Faculty/reviewer | Inspect architecture and repeat a demo | STS-compatible Maven modules, README, questionnaire, traceability and review script |

## 3. Scope

**In scope:** account registration/login; short-lived JWTs and roles; incident CRUD and status; rescue resource CRUD and allocation; response dispatch and lifecycle; service discovery; Gateway routing; synchronous load-balanced service calls; PostgreSQL persistence; local dashboard; automated tests; local setup and deployment guidance.

**Out of scope for this prototype:** live GPS/dispatch map, SMS/telephony, offline-first mobile clients, external identity federation, geospatial hazard prediction, multi-region failover, message-broker event delivery, production observability and a public cloud deployment.

## 4. Functional requirements

| ID | Requirement | Acceptance evidence |
| --- | --- | --- |
| FR-01 | A user can register as a responder and log in. | `POST /api/auth/register`, `POST /api/auth/login`; dashboard sign-in |
| FR-02 | The system issues a signed, expiring JWT and distinguishes `OFFICIAL` and `RESPONDER`. | Auth response includes token; service method rules enforce roles |
| FR-03 | An authenticated user can report, list, filter, and read incidents. | `/api/incidents`; incident register and report dialog |
| FR-04 | An official can update and delete incidents and administer rescue resources. | Role-protected PUT/DELETE and resource create/update/delete |
| FR-05 | Resource availability is checked and reserved without exceeding stock. | Resource row lock, allocation record/reference, integration test |
| FR-06 | A user can dispatch a resource to a valid open incident and identify the responder. | `POST /api/responses`; dashboard dispatch form |
| FR-07 | A response follows allowed states and terminal updates release stock. | `DISPATCHED → EN_ROUTE → ON_SCENE → COMPLETED`; cancellation path |
| FR-08 | Services register and are found by logical service ID. | Eureka UI; dashboard `/api/system/services` |
| FR-09 | Client requests flow through a JWT-checking Gateway and service-ID routes. | Gateway port 8090, `lb://...` routes, protected API returns 401 without token |
| FR-10 | Response Service communicates with Incident and Resource Services using discovery and load balancing. | `ResponseWorkflowService` calls logical IDs via `@LoadBalanced RestTemplate` |
| FR-11 | Invalid requests and missing/conflicting records produce useful API errors. | Bean Validation and shared exception handler |
| FR-12 | Service data persists independently. | Four PostgreSQL databases and per-service Flyway migrations |

## 5. Quality requirements and constraints

| ID | Requirement / constraint | Design choice |
| --- | --- | --- |
| NFR-01 | Role-sensitive actions must be authenticated and authorized. | HS256 JWT validation at Gateway and each service; role checks at controllers |
| NFR-02 | Independent services must own their data. | Separate PostgreSQL database per data-owning service; no cross-service foreign keys |
| NFR-03 | Inventory cannot be over-allocated under concurrent requests. | Pessimistic row locking around availability validation/decrement |
| NFR-04 | Local development must work without Docker. | PostgreSQL installed locally; STS/Maven run instructions |
| NFR-05 | Secrets must not be committed. | DB and JWT credentials are read from environment variables |
| NFR-06 | The reviewer should be able to reproduce a short end-to-end scenario. | Gateway dashboard and PowerShell/API walkthrough |

**Assumptions:** one local PostgreSQL instance is available; network connectivity between services is available; a control-room official bootstraps the first official account; `DB_USERNAME`, `DB_PASSWORD`, and a shared `JWT_SECRET` are provided by the local operator.

## 6. Success criteria for the demo

1. Eureka shows the five application clients (Auth, Incident, Resource, Response, Gateway) as registered.
2. A responder or seeded official can authenticate and receive a JWT; a protected call without a token receives `401`.
3. The reviewer reports an incident, then an official adds a resource.
4. The reviewer dispatches a unit; available inventory decreases and incident status becomes `IN_PROGRESS`.
5. The response advances through `EN_ROUTE`, `ON_SCENE`, and `COMPLETED`; stock is released and the incident becomes `RESOLVED`.

## 7. Risks and honest limitations

The response workflow makes synchronous downstream calls. Compensation is attempted if the response record/incident update fails after allocation, but this is not a distributed ACID transaction; a network failure during compensation can require manual reconciliation. JWTs are stateless and local HS256 secrets must be shared across services. Eureka presence is not equivalent to dependency health. The current prototype does not include audit log retention, observability dashboards, or a public hosted deployment.
