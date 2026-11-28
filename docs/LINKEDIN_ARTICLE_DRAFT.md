# LinkedIn Article Draft — Aegis Emergency Response Coordination

> **Draft only.** No survey responses have been collected and this article has not been published. The public repository is available at the link below. The course-specific expansion “DTI” is interpreted as **Design Thinking and Innovation**; confirm that this matches the faculty's terminology. Personalize the article to reflect your contribution and disclose AI assistance according to your course requirements before publishing.

## From disconnected emergency updates to one coordinated response view

In an emergency, information moves quickly: a field report arrives, a control room assesses its urgency, a team is assigned, and equipment must be available where it is needed. When reports, inventory, and dispatch updates live in separate tools, coordinators may not have one reliable picture of what is happening.

For PS045, I built **Aegis**, a Spring Boot and Spring Cloud prototype that connects incident reporting, rescue-resource allocation, and field response tracking through a set of small services.

### Starting with the problem and stakeholders

The initial problem analysis focused on the people who need to coordinate: emergency officials, resource coordinators, and field responders. Their central questions are practical: Where is the incident? How urgent is it? What capacity is available? Which team is responding, and what is its latest status?

The prototype turns those questions into acceptance criteria: users can report an incident; officials can administer the resource register; available stock is reserved when a dispatch is created; and the response lifecycle is visible from dispatch through completion or cancellation. A stakeholder questionnaire has been prepared to validate these assumptions. **Responses have not yet been collected**, so this article reports no survey findings.

### Design Thinking and Innovation concepts

The project applies the DTI lens (here, Design Thinking and Innovation) in a simple, reviewable way:

- **Empathize:** identify the distinct needs of officials, responders, and resource coordinators before defining screens and APIs.
- **Define:** frame the challenge as keeping incident, capacity, and response status aligned under time pressure.
- **Ideate:** choose a shared operations view backed by separate incident, resource, and response capabilities.
- **Prototype:** build a Gateway-hosted dashboard with incident register, inventory, dispatch workflow, JWT session view, and Eureka registration status.
- **Test and learn:** prepare a questionnaire and an end-to-end demo; gather genuine user feedback next, then revise priorities. No research outcomes are claimed yet.
- **Innovation:** combine service discovery, role-based JWT access, and a reservation ledger so that a dispatch updates both response tracking and visible resource capacity.

![Design Thinking and Innovation stages applied to the Aegis emergency-response prototype](../assets/presentation/dti-concept.svg)

### How the system is structured

Aegis contains an Auth Service, Incident Service, Resource Service, Response Service, Eureka Discovery Server, and Spring Cloud API Gateway. The data-owning services each use their own PostgreSQL database. The Gateway routes using logical Eureka service IDs and checks bearer tokens. Response Service verifies the incident and reserves the selected resource using load-balanced inter-service calls. The resource allocation reference supports returning exactly the reserved units when a response is completed or cancelled.

The local dashboard is available through the Gateway. A reviewer can log in, report an incident, register a rescue asset as an official, dispatch units, advance the response status, and inspect service registrations. A second service instance can be started on a different port to demonstrate discovery and client-side load balancing.

### Local technical validation

On 29 November 2026, the Maven test run passed all five automated tests with no failures. Packaging then produced executable JARs for all six services. In the running local stack, all six actuator health endpoints returned HTTP 200, Eureka listed the Gateway and four business services, the dashboard returned HTTP 200, and a protected incident request without a bearer token returned HTTP 401. These checks demonstrate local technical behavior; they do not replace field research or production readiness review.

### What this prototype does not claim

Aegis is an academic prototype, not a production or certified emergency dispatch system. Its workflow is synchronous and does not provide distributed ACID transactions; a downstream failure during compensation may need reconciliation. The local Eureka count is registration evidence, not a deep health check. There is no hosted deployment, live GPS, offline mode, message broker, or completed stakeholder study at this stage.

### Next steps

The next iteration is to collect voluntary stakeholder feedback, document the real results and limitations, improve usability based on what participants report, and exercise failure scenarios. For real emergency use, the system would need formal safety, privacy, security, reliability, and operational review.

**Project repository:** https://github.com/PmdSarfarazKhan/ps045-aegis-emergency-response

**Project review:** PS045 — Emergency Incident Response & Rescue Resource Allocation System

**Tags:** #SpringBoot #Microservices #DesignThinking #EmergencyResponse #SoftwareArchitecture #StudentProject
