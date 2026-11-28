# Aegis Architecture

## Service decomposition

| Service | Port | Owns | Main responsibility |
| --- | ---: | --- | --- |
| Discovery Server | 8761 | Service registry | Eureka registry and service-instance lookup |
| Auth Service | 8081 | `aegis_auth` | Responder registration, official bootstrap, password hashing and JWT issuance |
| Incident Service | 8082 | `aegis_incident` | Incident CRUD, severity, status and reporting metadata |
| Resource Service | 8083 | `aegis_resource` | Rescue asset inventory, availability and reservation ledger |
| Response Service | 8084 | `aegis_response` | Dispatch record and response-state transitions |
| API Gateway | 8090 | — | Browser/API entry point, JWT validation and load-balanced routes |

```mermaid
flowchart LR
  User[Official / responder browser] -->|HTTPS in deployment; HTTP locally| GW[API Gateway :8090]
  GW -->|lb://auth-service| Auth[Auth :8081]
  GW -->|lb://incident-service| Inc[Incident :8082]
  GW -->|lb://resource-service| Res[Resource :8083]
  GW -->|lb://response-service| Flow[Response :8084]
  Flow -->|JWT + load-balanced REST| Inc
  Flow -->|JWT + allocate / release| Res
  Auth --> ADB[(PostgreSQL: aegis_auth)]
  Inc --> IDB[(PostgreSQL: aegis_incident)]
  Res --> RDB[(PostgreSQL: aegis_resource)]
  Flow --> FDB[(PostgreSQL: aegis_response)]
  Eureka[Eureka :8761] -. registers / discovers .- Auth
  Eureka -. registers / discovers .- Inc
  Eureka -. registers / discovers .- Res
  Eureka -. registers / discovers .- Flow
  Eureka -. registers / discovers .- GW
```

## Key runtime flows

### Login and authorization

1. The client sends username/password to the public Auth login route.
2. Auth compares a BCrypt hash and signs a short-lived HS256 JWT containing the username, role, issuer, and expiry.
3. The browser keeps the access token in session storage and sends it in the `Authorization: Bearer` header.
4. Gateway validates signature, issuer, and expiry. The destination service validates the token again and applies method-level role rules.
5. Public registration always assigns `RESPONDER`; only an `OFFICIAL` may create another official.

### Dispatch and allocation

1. Response Service discovers Incident Service and verifies the incident is not resolved or closed.
2. It discovers Resource Service and requests allocation. Resource Service locks the row, checks available units, decrements availability, and records a unique allocation reference.
3. Response Service saves a `DISPATCHED` workflow with that reference and changes the incident to `IN_PROGRESS`.
4. On cancellation or completion, it updates the incident and asks Resource Service to release that specific reference once.
5. Completion resolves the incident; cancellation returns it to `CONFIRMED`.

This is a synchronous saga-like flow with compensation, not a distributed transaction. The system attempts to release stock if persistence or incident update fails after allocation. A downstream outage during compensation can still require manual reconciliation.

## Data ownership and consistency

Each data service owns its schema, migrations, and database. Cross-service relationships are represented by identifiers rather than database foreign keys. Response Service calls remote APIs through Eureka service IDs. Resource reservation is protected by a database row lock and a persisted allocation ledger; a reference can be released only once.

## Gateway and security boundaries

The Gateway exposes static dashboard resources plus `/api/auth/**` publicly. Other API paths, including service status, require a valid bearer token. Gateway routes use explicit `lb://` destinations. Business services are also protected directly, so the Gateway is not the only security boundary. This demo does not implement TLS itself; deployment should put the Gateway behind a TLS-terminating reverse proxy and keep internal ports private.

## Scaling and availability demonstration

Run a second instance of one business service with the same application name and a distinct `SERVER_PORT` (for example, Incident Service on 8085). Eureka should list two instances under the same service ID. The Gateway's load-balancer route and Response Service's `@LoadBalanced RestTemplate` resolve the logical ID to a registered instance. This demonstrates client-side discovery/load balancing; it is not a failover guarantee or production load test.
