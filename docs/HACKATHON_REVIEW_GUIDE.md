# Hackathon Review Guide

## 90-second opening

“Aegis addresses the coordination gap between emergency incident reports, rescue capacity, and field response updates. It is built as separate Spring Boot services: Auth, Incident, Resource, and Response. Eureka provides service discovery, while the API Gateway checks JWTs and routes clients through service IDs. Response Service verifies an incident and reserves resource stock through load-balanced calls. The dashboard shows incidents, available units, response progress, and Eureka registrations. I’ll demonstrate a dispatch from report through completion and show how the inventory reservation is returned. This is a local academic prototype; it is not a certified emergency system.”

## Rubric-by-rubric explanation

### 1. Problem analysis and requirement specification

**Show:** `docs/PROBLEM_ANALYSIS.md`.

**Say:** “I identified four operational questions—what happened, where it is, what is available, and who is responding. The requirements are traceable to API actions and acceptance criteria. Stakeholders include officials, responders, and resource coordinators. I also documented constraints and limitations rather than claiming production readiness.”

**Point out:** FR-05 prevents over-allocation, FR-06/07 define dispatch and lifecycle, and NFR-01 defines the access control boundary.

### 2. Microservices and discovery

**Show:** Eureka at `http://localhost:8761`, then `docs/ARCHITECTURE.md`.

**Say:** “Incident, Resource, and Response are separate business capabilities with separate PostgreSQL databases. They communicate through APIs and stable service IDs, not shared tables. Eureka stores registered instances. For a basic load-balancing demonstration I can run a second Incident instance on port 8085 under the same service ID.”

**If Eureka shows its self-preservation notice:** “This local registry has a small number of clients, so a small heartbeat dip can approach its renewal threshold. Eureka avoids expiring leases during low-renewal periods to reduce false outages. The five registered clients are listed `UP`, and all six service health endpoints returned `UP`.”

### 3. API Gateway

**Show:** `http://localhost:8090`, then the dashboard and a protected action.

**Say:** “The Gateway is the browser's single API entry point. It has explicit `lb://` routes for each service. Login and static dashboard resources are public; protected API requests need a JWT. Each downstream service also validates the token and applies its role rules, so security is checked beyond the Gateway.”

### 4. DTI article / review

**Show:** `docs/LINKEDIN_ARTICLE_DRAFT.md`, its architecture and DTI images in `assets/`, and `docs/STAKEHOLDER_QUESTIONNAIRE.md`.

**Say:** “I use DTI to mean Design Thinking and Innovation. I mapped stakeholder needs, defined the coordination problem, built a service-based prototype, and prepared a questionnaire for validation. I have not collected responses, so I do not claim survey findings.” Personalize the post, disclose AI assistance according to course guidance, and review it before publishing.

## Live demonstration sequence

1. **Discovery:** show Eureka registrations; explain the Gateway runs at port 8090.
2. **Authentication:** sign in as the locally configured official; show the masked token panel. Mention the token is short-lived and stored only for the browser session.
3. **Incident:** create a sample “Flooding near North Bridge” report with HIGH severity.
4. **Resource:** as official, add a rescue boat with three available units.
5. **Dispatch:** assign one unit to the incident. Point out that Response Service verifies the incident, Resource Service reserves the unit, and the incident changes to `IN_PROGRESS`.
6. **Workflow:** advance `DISPATCHED → EN_ROUTE → ON_SCENE → COMPLETED`.
7. **Outcome:** refresh the dashboard and inspect the API response. Explain that completion resolves the incident and releases the allocation; confirm the returned available quantity in the live response before describing it as observed.
8. **Authorization (if time):** call a protected API without a bearer token to show `401`, or sign in as a responder to show official-only inventory administration is hidden and rejected server-side.

## PostgreSQL evidence

On this laptop, expand the saved pgAdmin server **Aegis Local PostgreSQL 18**. Its connection uses host `localhost`, port `5432`, maintenance database `postgres`, and user `postgres`; enter the local database password in pgAdmin when prompted, and keep **Save password** off. On another machine, register a server with those same values. Open Query Tool on each database after running `scripts/run-demo.ps1`:

```sql
-- aegis_auth (show role separation; never query password_hash)
SELECT username, role, created_at FROM app_users ORDER BY id DESC;

-- aegis_incident
SELECT id, title, status, location FROM incidents ORDER BY id DESC;

-- aegis_resource
SELECT id, name, total_quantity, available_quantity, active
FROM rescue_resources ORDER BY id DESC;

-- aegis_response
SELECT id, incident_id, resource_id, quantity, responder_name, status
FROM response_workflows ORDER BY id DESC;
```

Verified on 2026-11-29: the API demo ran through the Gateway with a responder JWT. Incident 4 is `RESOLVED`, response 3 is `COMPLETED`, and resource 1 returned to 3 available units after dispatch completion. These rows were confirmed directly in PostgreSQL. Rerun `scripts/run-demo.ps1` and check the read-only queries before presenting; IDs and rows may differ after a database reset.

## Postman

Import `postman/Aegis-PS045.postman_collection.json` and `postman/Aegis-Local.postman_environment.json`, select **Aegis Local**, set the official username/password locally, and run the collection in order. The login request saves its JWT into the active environment for the protected requests.

## Questions and concise answers

**Why split services?** Incident reporting, inventory, and response coordination have different data and scaling needs. Each service owns its database and API.

**What is Eureka?** A registry of service IDs and instances. Clients discover current addresses at runtime.

**What does `lb://incident-service` mean?** The Gateway asks Spring Cloud LoadBalancer to choose an instance registered under that service ID.

**Why use JWT?** Auth issues a signed, expiring token after password verification. The Gateway and services verify it; the role claim controls official-only actions.

**How do you avoid double allocation?** Resource Service locks the resource row before checking and decrementing available stock, and records a unique allocation reference.

**Is the multi-service dispatch atomic?** No. It is a synchronous saga-like workflow with a compensation attempt. It is not distributed ACID; a failure during compensation can require reconciliation.

**How is it tested?** It has H2-backed Spring Boot integration tests for Auth, Incident, Resource allocation, and Response orchestration, plus a response-state unit test. A prior local Maven run passed all five tests; rerun them after importing the project into STS to confirm the current environment.

**Has the LinkedIn article or survey been completed?** The article draft and images are prepared, and the questionnaire is ready; no survey responses have been collected and nothing has been published yet.

## Before the review

- If the database is stopped, start **postgresql-x64-18 (PostgreSQL Server 18)** from Windows Services; the project expects port `5432`. Then verify the four project databases exist in pgAdmin.
- For STS launches, provide the PostgreSQL and initial official credentials as process environment variables. The local launcher reads those values if present; otherwise, it prompts locally and creates a temporary JWT key.
- Start services in README order; wait for Eureka registrations.
- Open `http://localhost:8090` and prepare an official login.
- If any service fails, use the command-line/API demo in README and describe the failure honestly; do not claim an unverified run.
