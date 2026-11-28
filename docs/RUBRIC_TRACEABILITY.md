# Hackathon Rubric Traceability

This matrix maps each rubric row to inspectable evidence and a reproducible review action. The “target” is the level the implementation is designed to demonstrate; it is not an external score guarantee.

| Rubric | Top-level evidence | Review action | Target evidence |
| --- | --- | --- | --- |
| 1. Problem Analysis and Requirement Specification | [`PROBLEM_ANALYSIS.md`](PROBLEM_ANALYSIS.md), FR/NFR acceptance criteria, constraints and limitations | Explain coordination failure and show a requirement being met by incident report → dispatch → inventory return | Deep analysis, complete structure (Level 1 target) |
| 2. Microservice Identification and Service Discovery | [`ARCHITECTURE.md`](ARCHITECTURE.md), six Maven modules, Eureka client configs, independent schemas | Open Eureka, identify service boundaries/data ownership; run a second instance on a distinct port | Highly modular design (Level 1 target) |
| 3. API Gateway Configuration | `api-gateway` routes/security, dashboard at `http://localhost:8090`, Gateway filter | Show root dashboard, login, protected API; test missing token gets 401; inspect `lb://` routes | Optimized and secure configuration (Level 1 target, subject to local demo) |
| 4. LinkedIn Article with DTI Concepts and Review | [`LINKEDIN_ARTICLE_DRAFT.md`](LINKEDIN_ARTICLE_DRAFT.md), [`STAKEHOLDER_QUESTIONNAIRE.md`](STAKEHOLDER_QUESTIONNAIRE.md), architecture and [public GitHub repository](https://github.com/PmdSarfarazKhan/ps045-aegis-emergency-response) | Present problem, stakeholder-centered design, innovation/DTI mapping, prototype, limitations and next research; publish the reviewed article and collect genuine survey responses before stating findings | The public project link and DTI concepts are ready. Article publication and survey results remain pending, so Level 1 is not yet complete. |

## Supporting evidence

- API and local setup: project [`README.md`](../README.md)
- Short presentation and viva answers: [`VIVA_GUIDE.md`](../VIVA_GUIDE.md)
- Stakeholder questions with blank response table: [`STAKEHOLDER_QUESTIONNAIRE.md`](STAKEHOLDER_QUESTIONNAIRE.md)
- LinkedIn-ready article draft, with no fabricated results: [`LINKEDIN_ARTICLE_DRAFT.md`](LINKEDIN_ARTICLE_DRAFT.md)
- Integration/unit tests in each service's `src/test/java` tree

## Evidence status to state accurately

- The project is a local prototype; no cloud deployment has been performed.
- `mvn test` completed successfully on 2026-11-29 using Java 21.0.7. Five tests passed across auth, incident, resource allocation, response status, and response workflow (0 failures, 0 errors).
- `mvn package -DskipTests` then packaged executable JARs for all six services. Tests were skipped in this packaging run; the preceding `mvn test` run is the test evidence.
- All six local actuator health endpoints returned HTTP 200; Eureka listed five registered clients (Auth, Incident, Resource, Response, and Gateway).
- The Gateway dashboard returned HTTP 200, and a request to the protected incident route without a token returned HTTP 401.
- The questionnaire has been prepared; participants and results are pending. Do not report survey findings or imply completion.
- The LinkedIn article remains a draft. It now contains the public project URL, but publication is still pending.
