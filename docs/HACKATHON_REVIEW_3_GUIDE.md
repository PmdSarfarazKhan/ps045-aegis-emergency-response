# Hackathon Review 3 — Demo Guide

## Start the local demo

PostgreSQL must be running at `localhost:5432`, with the four Aegis databases created. From the project root:

```powershell
.\scripts\start-local.ps1 -IncludeIncidentReplica
```

The launcher starts Eureka, Auth, Incident, Resource, Response, and the Gateway, then starts a second Incident instance on `8085`. Use the same database, Eureka URL, and JWT secret for both Incident instances. Password prompts are hidden, and the launcher creates a temporary JWT key for the local run.

Open these pages:

- Dashboard: `http://localhost:8090`
- Eureka: `http://localhost:8761`
- Postman: import `postman/Aegis-PS045.postman_collection.json` and `postman/Aegis-Local.postman_environment.json`
- Database: open pgAdmin and expand `aegis_incident`, `aegis_resource`, and `aegis_response`

## 1. Testing Implementation

Run the full suite from the root:

```powershell
mvn clean verify
```

Explain the three layers:

| Level | Code to show | What it proves |
| --- | --- | --- |
| Unit | `IncidentDomainTest`, `RescueResourceDomainTest`, `ResponseStatusTest` | Initial incident state, quantity reservation/release limits, and legal response transitions |
| Integration | `AuthApiIntegrationTest`, `IncidentApiIntegrationTest`, `ResourceAllocationIntegrationTest`, `ResponseWorkflowIntegrationTest` | Spring endpoints, persistence, security, allocation, and cross-service workflow with H2 |
| Contract | `IncidentProviderContractTest` and `ResourceProviderContractTest` exercise the provider controllers with MockMvc; matching YAML examples are under each service's `src/test/resources/contracts`. `ServiceContractTest` in Response Service checks the consumer's wire JSON. | Provider status codes and JSON fields remain compatible with callers; Response Service keeps using the agreed downstream fields. |

The provider and consumer contract tests run with JUnit as part of `verify`. The integration tests use H2; the live demonstration uses PostgreSQL. Show the **Maven CI** result for the latest pushed commit after it completes.

**Verified CI evidence:** [`mvn clean verify` passed on commit `1885e62`](https://github.com/PmdSarfarazKhan/ps045-aegis-emergency-response/actions/runs/46186838289) with **17 tests across 10 test classes, 0 failures, 0 errors, and 0 skipped**.

## 2. CRUD Operations with Load Balancing

Run the Postman collection through the Gateway. Use the Incident and Resource folders to show create, list/read, and update. The **Optional CRUD Cleanup** folder demonstrates DELETE; run it only after recording the response and database evidence.

In the dashboard or Eureka, point to two `INCIDENT-SERVICE` instances on `8082` and `8085`. Then send several `GET {{baseUrl}}/api/incidents` requests. Gateway uses `lb://incident-service`, so Spring Cloud LoadBalancer selects from the two discovered instances. The Response service also calls Incident and Resource by service ID.

**Say:** “Both instances share the Incident database and service ID. The Gateway resolves the logical service ID through Eureka, then Spring Cloud LoadBalancer selects a registered instance for each request.”

## 3. JWT Authentication

1. Set the local official username and password in the Postman environment; do not save credentials in the repository.
2. Run **Login as official — generate JWT** and show the returned token type, role, and expiry. Keep the token private.
3. Run the no-token request and show `401`.
4. Run **Optional Responder Role Check** and show a responder's inventory write returning `403`.

**Say:** “Auth verifies a BCrypt password hash and issues a signed, expiring JWT. The Gateway and each business service validate that token; the role claim controls official-only inventory operations.”

## 4. GitHub and LinkedIn links in the course portal

- GitHub project: <https://github.com/PmdSarfarazKhan/ps045-aegis-emergency-response>
- LinkedIn article draft: `docs/LINKEDIN_ARTICLE_DRAFT.md` in the repository.
- Publish the article from the author's LinkedIn account and copy its public URL. In the course portal, upload the public GitHub repository URL and the public LinkedIn article URL into their matching fields. A repository draft link is not a LinkedIn article URL.

The portal must display the saved URLs before treating this criterion as complete. Do not state the article is published until its public page exists.

## Current local demonstration evidence

The live run completed the following through the Gateway:

- Official login returned a JWT without displaying it; a missing token returned `401`.
- Incident and Resource create/read/update/delete passed; temporary delete checks returned `404` afterward.
- A responder's inventory write returned `403`.
- Eight incident list requests were made through the Gateway with two Incident instances registered in Eureka (`8082`, `8085`).
- Incident `5` is `RESOLVED`, Response `4` is `COMPLETED`, and Resource `2` has `3/3` units available. The rows were checked directly in PostgreSQL.

The currently running local services are in the published checkout. To stop only the Aegis processes recorded by the launcher, run `scripts/stop-local.ps1` from this project root.

## Questions to expect

**Why contract tests?** They catch changes to provider JSON that would break the consuming services.

**Why H2 in automated tests and PostgreSQL in the demo?** H2 keeps CI isolated and repeatable; PostgreSQL proves the configured persistence path locally.

**Is this a distributed transaction?** No. The Response service coordinates synchronous calls and uses compensation; this prototype does not claim distributed ACID guarantees.

**Is it production emergency software?** No. It is a course prototype and needs formal safety, privacy, security, reliability, and operational review before any real emergency use.
