# Aegis Emergency Incident Response Platform

A Spring Cloud microservices project for PS045. It records emergencies, tracks rescue inventory, and coordinates response dispatches. The repository is a Maven multi-module project and imports into Spring Tool Suite (STS) as one existing Maven project.

**Public source repository:** [PmdSarfarazKhan/ps045-aegis-emergency-response](https://github.com/PmdSarfarazKhan/ps045-aegis-emergency-response)

For a quick presentation overview and viva answers, see [VIVA_GUIDE.md](VIVA_GUIDE.md). Rubric evidence and the stakeholder questionnaire/article draft are in [`docs/`](docs/).

## Runtime versions

- Java 17 language target (the project has been built in Eclipse with its bundled JDK 21.0.7; use JDK 17 or later to run it).
- Spring Boot 3.5.16 and Spring Cloud 2025.0.3 (the 3.5-compatible release train).
- PostgreSQL 14 or later.
- Maven 3.9 or the Maven installation bundled with STS.

The services run as ordinary executable Spring Boot applications. PostgreSQL credentials and the JWT signing key are read from environment variables; no real credentials are stored in the repository.

## Services and ports

| Module | Port | Responsibility | Database |
| --- | ---: | --- | --- |
| `discovery-server` | 8761 | Eureka registry | — |
| `auth-service` | 8081 | Responder registration, official bootstrap, login, JWT issuance | `aegis_auth` |
| `incident-service` | 8082 | Incident CRUD and status workflow | `aegis_incident` |
| `resource-service` | 8083 | Rescue resource CRUD and concurrency-safe allocation | `aegis_resource` |
| `response-service` | 8084 | Dispatch and response status workflow | `aegis_response` |
| `api-gateway` | 8090 | JWT check and load-balanced API routing | — |

Each business service owns its database. Services register with Eureka. The gateway routes through `lb://` service IDs, and Response Service uses a load-balanced REST client to reach Incident and Resource Services. A dispatch verifies the incident, reserves stock, stores the workflow record and its allocation reference, then marks the incident in progress. Completing or cancelling a response returns that exact reservation once.

## PostgreSQL setup

1. If PostgreSQL is stopped on Windows, open **Services** and start **postgresql-x64-18 (PostgreSQL Server 18)**. This project defaults to port `5432`. Then open pgAdmin and connect to the local server.
2. Connect to the server and open Query Tool on the built-in `postgres` database.
3. Run the four `CREATE DATABASE` statements in [scripts/create-databases.sql](scripts/create-databases.sql) one at a time. Use a PostgreSQL account that can create databases. The default local database user is `postgres`; the app does not assume its password.
4. Flyway applies each service's checked-in schema migration when that service starts. Hibernate validates the resulting schema.

You can create only the missing databases with `scripts/setup-databases.ps1`. It asks for the PostgreSQL username and password locally (the password entry is hidden), checks which project databases already exist, then creates the missing ones. It does not change or remove existing databases.

Default JDBC URLs are `jdbc:postgresql://localhost:5432/aegis_auth`, `.../aegis_incident`, `.../aegis_resource`, and `.../aegis_response`. Override a service's URL with `DB_URL` if your local PostgreSQL port or host differs. Set `DB_USERNAME` and `DB_PASSWORD` in the process environment for every service.

### Set local environment variables in PowerShell

Run this in one PowerShell window. Password prompts do not echo the values, and these process-level values disappear when the window closes. Keep the values private; do not paste them into chat or commit them.

```powershell
$env:DB_USERNAME = Read-Host 'PostgreSQL username'
$secureDbPassword = Read-Host 'PostgreSQL password' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secureDbPassword).Password

$keyBytes = New-Object byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($keyBytes)
$env:JWT_SECRET = [Convert]::ToBase64String($keyBytes)
$rng.Dispose()

$env:INITIAL_OFFICIAL_USERNAME = Read-Host 'Initial emergency official username'
$secureOfficialPassword = Read-Host 'Initial emergency official password (12+ characters)' -AsSecureString
$env:INITIAL_OFFICIAL_PASSWORD = [System.Net.NetworkCredential]::new('', $secureOfficialPassword).Password
```

The same `JWT_SECRET` must be present in Auth, Gateway, Incident, Resource, and Response services. Use a new secret for each real deployment. The initial official is created only when both `INITIAL_OFFICIAL_*` values are set and that username is not already present. Later official accounts can be created by an authenticated official through `POST /api/auth/officials`. Public registration always creates a `RESPONDER`, so callers cannot choose their own role.

## Import and run in Spring Tool Suite

1. In STS, choose **File → Import → Maven → Existing Maven Projects**.
2. Select this project directory and make sure the root `pom.xml` is checked. Finish and wait for Maven dependencies to resolve.
3. Set the environment variables above for the STS process, or add them under **Run Configurations → Environment** for each service launch. Do not save real passwords in a checked-in properties file.
4. Start these main classes with **Run As → Spring Boot App**, in order: `DiscoveryServerApplication`, `AuthServiceApplication`, `IncidentServiceApplication`, `ResourceServiceApplication`, `ResponseServiceApplication`, then `ApiGatewayApplication`.
5. Visit [Eureka at http://localhost:8761](http://localhost:8761). The four business services and gateway should appear as registered applications. Open the Aegis operator dashboard at `http://localhost:8090`; APIs are served through the same Gateway at `http://localhost:8090/api/...`.
6. Sign in with the official account configured through `INITIAL_OFFICIAL_USERNAME` and `INITIAL_OFFICIAL_PASSWORD`, or create a responder account from the sign-in screen. The dashboard supports incident reporting, asset administration for officials, dispatch workflow updates, service-registration visibility, and a masked JWT view. It refreshes operational data every 30 seconds, keeps last-good data visible with an outage warning, and offers full-text incident search plus status and severity filters. The priority queue shows open incidents only; the Eureka registry is labeled separately because the registry does not register itself as a client.

For the review load-balancing demo, run `scripts/start-local.ps1 -IncludeIncidentReplica` to start a second Incident Service instance on port `8085`. The launcher gives both Incident instances the same database, Eureka registry, and JWT signing key. Eureka and the dashboard then show two `INCIDENT-SERVICE` instances. Send repeated `GET /api/incidents` requests through the Gateway (`lb://incident-service`). The Gateway and Response Service both use logical service IDs with Spring Cloud LoadBalancer. For STS, launch `IncidentServiceApplication` a second time on port `8085`, with the same `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, and `EUREKA_URL` environment values. Avoid launching two instances on the same port. Eureka registration shows availability to discovery; it is not a deep dependency health probe.

### Run from the command line

For a quick local run, open PowerShell in the project root and run:

```powershell
.\scripts\setup-databases.ps1
.\scripts\start-local.ps1
.\scripts\run-demo.ps1
```

Skip the first command if the four databases already exist. The launcher builds missing JARs with Maven when `mvn` is on PATH, reads PostgreSQL and initial official credentials from the current process environment when supplied (otherwise it prompts locally, hiding password input), generates a temporary random JWT key, then starts each service as a hidden process and waits for its health endpoint. Secrets are passed to the service processes and are not written to project files. Logs and a PID list are saved under `.run/`. `scripts/stop-local.ps1` stops only the Java processes recorded by the launcher after checking their process path and start time. The source ZIP is optimized for STS import and does not include generated `target/` build outputs.

If Maven is not on PATH, import the root `pom.xml` into STS as described above, run **Maven → Update Project**, then **Run As → Maven build...** with goal `package`. Rerun `scripts/start-local.ps1` after the JARs have been generated.

## Build and tests

From this project directory, with Maven 3.9+ and Java 17+ available:

```powershell
mvn clean verify
```

The tests use in-memory H2 databases, so Maven tests do not need PostgreSQL or Docker. They are organized by testing level:

- **Unit:** Incident and rescue-resource domain rules, and response-state transitions (`IncidentDomainTest`, `RescueResourceDomainTest`, `ResponseStatusTest`).
- **Integration:** Auth registration/login, Incident persistence, Resource allocation, and Response orchestration against H2 (`*IntegrationTest`).
- **Contract:** `IncidentProviderContractTest` and `ResourceProviderContractTest` exercise the controllers with MockMvc and assert the documented create/read HTTP shapes. Their matching YAML examples are under each service's `src/test/resources/contracts`. `ServiceContractTest` checks the JSON fields Response Service sends to and reads from those downstream APIs.

`mvn clean verify` runs the unit, integration, and provider/consumer contract tests as part of Maven verification. To run a module and required shared modules, use `mvn -pl incident-service -am verify` (replace `incident-service` as needed).

The public repository also runs `mvn clean verify` through GitHub Actions on pushes and pull requests targeting `main`. Show the CI result for the latest pushed commit after it completes.

## API demo

For a repeatable end-to-end run, use `scripts/run-demo.ps1`. It reads `DEMO_USERNAME` and `DEMO_PASSWORD` from the current PowerShell process when set, or prompts for them locally with hidden password entry. It creates an incident, reuses one existing resource with available units, dispatches it, advances the workflow to completion, and confirms that the unit is returned. If the catalog has no available resource, add inventory as an official through the API or Postman first. The access token stays in memory and is not written to a file.

The manual API sequence below demonstrates adding new inventory and therefore requires an official account. It creates an incident, registers a rescue boat resource, dispatches it, and moves the response to completion.

```powershell
$base = 'http://localhost:8090'
$loginBody = @{ username = $env:INITIAL_OFFICIAL_USERNAME; password = $env:INITIAL_OFFICIAL_PASSWORD } | ConvertTo-Json
$login = Invoke-RestMethod -Method Post -Uri "$base/api/auth/login" -ContentType 'application/json' -Body $loginBody
$headers = @{ Authorization = "Bearer $($login.accessToken)" }

$incidentBody = @{
  title = 'Flooding near North Bridge'
  description = 'Water is rising and residents need evacuation support.'
  category = 'FLOOD'
  location = 'North Bridge'
  severity = 'HIGH'
  reporterName = 'Emergency Control Room'
} | ConvertTo-Json
$incident = Invoke-RestMethod -Method Post -Uri "$base/api/incidents" -Headers $headers -ContentType 'application/json' -Body $incidentBody

$resourceBody = @{
  name = 'North Rescue Boat Team'
  category = 'RESCUE_BOAT'
  description = 'Inflatable boat with trained crew.'
  deploymentZone = 'North'
  totalQuantity = 3
} | ConvertTo-Json
$resource = Invoke-RestMethod -Method Post -Uri "$base/api/resources" -Headers $headers -ContentType 'application/json' -Body $resourceBody

$dispatchBody = @{
  incidentId = $incident.id
  resourceId = $resource.id
  quantity = 1
  responderName = 'North Team 1'
} | ConvertTo-Json
$response = Invoke-RestMethod -Method Post -Uri "$base/api/responses" -Headers $headers -ContentType 'application/json' -Body $dispatchBody

Invoke-RestMethod -Method Patch -Uri "$base/api/responses/$($response.id)/status" -Headers $headers -ContentType 'application/json' -Body '{"status":"EN_ROUTE"}'
Invoke-RestMethod -Method Patch -Uri "$base/api/responses/$($response.id)/status" -Headers $headers -ContentType 'application/json' -Body '{"status":"ON_SCENE"}'
$completed = Invoke-RestMethod -Method Patch -Uri "$base/api/responses/$($response.id)/status" -Headers $headers -ContentType 'application/json' -Body '{"status":"COMPLETED"}'

Invoke-RestMethod -Method Get -Uri "$base/api/incidents/$($incident.id)" -Headers $headers
Invoke-RestMethod -Method Get -Uri "$base/api/resources/$($resource.id)" -Headers $headers
$completed
```

Without a token, a protected gateway route returns `401`. A responder token can report/read incidents and coordinate responses, while resource inventory changes and incident edits/deletes require the `OFFICIAL` role. Request validation errors include the field name and message; missing records return `404`; invalid allocations and workflow transitions return a client error.

## Postman collection

Import `postman/Aegis-PS045.postman_collection.json` and `postman/Aegis-Local.postman_environment.json` into Postman, then select the **Aegis Local** environment. Set `officialUsername` and `officialPassword` to the official credentials configured locally. Keep those values and the environment file private. Run the **Aegis PS045 End-to-End Review** collection in order. The login request saves the returned JWT to the active environment; later requests use it to show incident/resource create, read, update, authorization, dispatch, status changes, and final database-backed values through the Gateway. **06 — Load Balancing** sends eight incident list requests through `lb://incident-service`; keep both Incident instances registered in Eureka. The **07 — Optional CRUD Cleanup** folder contains DELETE requests; run it after saving the demonstration evidence. The responder-role folder creates a fresh responder for its access-control check; set `responderPassword` to a private value of at least 12 characters first.

## Review 3 checklist

- Review walkthrough: [`docs/HACKATHON_REVIEW_3_GUIDE.md`](docs/HACKATHON_REVIEW_3_GUIDE.md)
- Rubric mapping and evidence: [`docs/RUBRIC_TRACEABILITY.md`](docs/RUBRIC_TRACEABILITY.md)
- GitHub repository: <https://github.com/PmdSarfarazKhan/ps045-aegis-emergency-response>
- LinkedIn article: [`docs/LINKEDIN_ARTICLE_DRAFT.md`](docs/LINKEDIN_ARTICLE_DRAFT.md) is a draft. Publish it from the author's LinkedIn account, then place the resulting public article URL in the course portal's LinkedIn field; do not submit the GitHub draft file as a LinkedIn article link.

## API summary

| Method | Path | Role | Purpose |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Create a responder account |
| `POST` | `/api/auth/login` | Public | Issue a 20-minute HS256 bearer token |
| `POST` | `/api/auth/officials` | Official | Create another official account |
| `GET/POST` | `/api/incidents` | Both | List/filter or report incidents |
| `GET/PUT/DELETE` | `/api/incidents/{id}` | Read both; mutation official | Read, edit, or delete an incident |
| `PATCH` | `/api/incidents/{id}/status` | Both | Change incident status |
| `GET/POST` | `/api/resources` | Read both; create official | List or add rescue resources |
| `GET/PUT/DELETE` | `/api/resources/{id}` | Read both; mutation official | Read, edit, or delete inventory |
| `POST` | `/api/resources/{id}/allocate` | Both | Reserve available units |
| `POST` | `/api/resources/{id}/release` | Both | Return units using the allocation reference returned by allocate |
| `GET/POST` | `/api/responses` | Both | List or dispatch a response |
| `GET/PATCH/DELETE` | `/api/responses/{id}` | Read/status both; delete official | Read, advance, or remove a terminal response |

Response transitions are `DISPATCHED → EN_ROUTE → ON_SCENE → COMPLETED`, with cancellation permitted before a terminal state. Inventory allocation uses a database row lock to prevent concurrent requests from reserving more units than are available.

## Deployment guidance

Build executable JARs with `mvn clean package`. Deploy the six service JARs as separate processes on a private network, with PostgreSQL reachable from each data service. Provide `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, and `EUREKA_URL` through the deployment platform's secret/environment manager; use unique database credentials with least privilege. Set `SERVER_PORT` per instance and keep Eureka and service ports private behind the API Gateway. Put the gateway behind a TLS-terminating reverse proxy, restrict actuator exposure, configure database backups, and monitor `/actuator/health`.

The checked-in Flyway migrations create the initial schema. For production, review and version future migrations and keep `spring.jpa.hibernate.ddl-auto=validate`; do not enable automatic schema updates. This workspace contains deployable application modules and deployment guidance, but no cloud account or server deployment has been configured.
