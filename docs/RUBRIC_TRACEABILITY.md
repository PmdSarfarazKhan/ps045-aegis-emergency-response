# Hackathon Rubric Traceability

This matrix maps each rubric row to inspectable evidence and a reproducible review action. The “target” is the level the implementation is designed to demonstrate; it is not an external score guarantee.

| Rubric | Top-level evidence | Review action | Target evidence |
| --- | --- | --- | --- |
| 1. Problem Analysis and Requirement Specification | [`PROBLEM_ANALYSIS.md`](PROBLEM_ANALYSIS.md), FR/NFR acceptance criteria, constraints and limitations | Explain coordination failure and show a requirement being met by incident report → dispatch → inventory return | Deep analysis, complete structure (Level 1 target) |
| 2. Microservice Identification and Service Discovery | [`ARCHITECTURE.md`](ARCHITECTURE.md), six Maven modules, Eureka client configs, independent schemas | Open Eureka, identify service boundaries/data ownership; run a second instance on a distinct port | Highly modular design (Level 1 target) |
| 3. API Gateway Configuration | `api-gateway` routes/security, dashboard at `http://localhost:8090`, Gateway filter | Show root dashboard, login, protected API; test missing token gets 401; inspect `lb://` routes | Optimized and secure configuration (Level 1 target, subject to local demo) |
| 4. LinkedIn Article with DTI Concepts and Review | [`LINKEDIN_ARTICLE_DRAFT.md`](LINKEDIN_ARTICLE_DRAFT.md), [`STAKEHOLDER_QUESTIONNAIRE.md`](STAKEHOLDER_QUESTIONNAIRE.md), architecture and repo link placeholder | Present problem, stakeholder-centered design, innovation/DTI mapping, prototype, limitations and next research; collect real survey responses before stating findings | DTI concepts clearly listed (Level 2 target). Level 1 requires publishing and a public repository link; this draft is not published and no repo link is claimed. |

## Supporting evidence

- API and local setup: project [`README.md`](../README.md)
- Short presentation and viva answers: [`VIVA_GUIDE.md`](../VIVA_GUIDE.md)
- Stakeholder questions with blank response table: [`STAKEHOLDER_QUESTIONNAIRE.md`](STAKEHOLDER_QUESTIONNAIRE.md)
- LinkedIn-ready article draft, with no fabricated results: [`LINKEDIN_ARTICLE_DRAFT.md`](LINKEDIN_ARTICLE_DRAFT.md)
- Integration/unit tests in each service's `src/test/java` tree

## Evidence status to state accurately

- The project is a local prototype; no cloud deployment has been performed.
- Eclipse Maven `verify` completed successfully on 2026-11-28. The five auth, incident, resource-allocation, response-status, and response-workflow tests passed (0 failures, 0 errors).
- All six local services returned actuator health `UP`; Eureka showed five registered clients (Auth, Incident, Resource, Response, and Gateway).
- Live Gateway check returned `401` for an incident request without a token; official login issued a JWT and the same authenticated read returned `200`.
- Live role check registered a responder, issued its JWT, and returned `403` when that responder tried to create rescue inventory.
- A Gateway-driven PostgreSQL demo persisted incident 2 as `RESOLVED`, response 1 as `COMPLETED`, and resource 1 with all 3 units available after its allocation was released.
- Rerun the build and tests after importing the project into another environment.
- The questionnaire has been prepared; participants and results are pending.
- The LinkedIn article has been drafted only. Do not present it as published.
- A public GitHub repository URL must be inserted only after the repository is created and made public by its owner.
