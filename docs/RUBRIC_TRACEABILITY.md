# Hackathon Review 3 — Rubric Traceability

| Criterion | Project evidence | Live review demonstration |
| --- | --- | --- |
| 1. Testing Implementation | Unit tests for Incident, Resource, and Response domain rules; H2 integration tests for Auth, Incident, Resource, and Response; JUnit MockMvc provider contracts for Incident and Resource; consumer JSON contract test for Response | Run `mvn clean verify`; show 17 passing tests across 10 classes and the [passing GitHub Actions run](https://github.com/PmdSarfarazKhan/ps045-aegis-emergency-response/actions/runs/46186838289). |
| 2. CRUD Operations with Load Balancing | Incident and Resource create/list/get/update/delete endpoints; Eureka discovery; Gateway `lb://` routes; Spring Cloud LoadBalancer; second Incident instance on `8085` | Use Postman CRUD requests through `:8090`; show both Incident instances on `:8082` and `:8085` in Eureka; repeat the incident list request. |
| 3. JWT Authentication | BCrypt password hashing, expiring signed JWT, role claim, JWT verification at Gateway and services, official-only inventory operations | Login and show token type/role/expiry; missing token gives `401`; responder inventory write gives `403`. |
| 4. GitHub and LinkedIn Article Link Upload in Portal | Public GitHub repository; LinkedIn article draft in `docs/LINKEDIN_ARTICLE_DRAFT.md` with DTI concepts and architecture visuals | Publish the article from the author's LinkedIn account, then upload the GitHub repository URL and resulting public LinkedIn article URL into their matching course-portal fields. Verify both links appear as saved. |

## Project links

- GitHub: <https://github.com/PmdSarfarazKhan/ps045-aegis-emergency-response>
- LinkedIn draft: [`LINKEDIN_ARTICLE_DRAFT.md`](LINKEDIN_ARTICLE_DRAFT.md)
- Full walkthrough: [`HACKATHON_REVIEW_3_GUIDE.md`](HACKATHON_REVIEW_3_GUIDE.md)
- Architecture: [`ARCHITECTURE.md`](ARCHITECTURE.md)
- Requirements: [`PROBLEM_ANALYSIS.md`](PROBLEM_ANALYSIS.md)

## Verified local evidence on 2026-11-29

- Seven Aegis processes reported healthy, including two Incident instances.
- Official JWT login succeeded; protected access without a token returned `401`.
- Incident and Resource create/read/update/delete succeeded; deleted temporary records returned `404` on follow-up reads.
- A responder's official-only inventory write returned `403`.
- Eight incident list requests passed through the Gateway while Eureka listed `INCIDENT-SERVICE` on ports `8082` and `8085`.
- PostgreSQL contains Incident `5` in `RESOLVED`, Response `4` in `COMPLETED`, and Resource `2` with all `3` units available after the response completed.

The LinkedIn article is not claimed as published. The course-portal criterion is complete only after both public URLs are entered and shown as saved in the portal. The application remains an academic prototype, not certified emergency software.
