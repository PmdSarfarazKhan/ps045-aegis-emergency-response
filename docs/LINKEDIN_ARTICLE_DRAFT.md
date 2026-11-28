# Aegis: Applying Design Thinking and Innovation to Emergency Response

> **Draft for review.** Personalize the wording to match your contribution and follow your course’s AI-assistance disclosure rules. A stakeholder questionnaire is ready, but responses have not been collected; this article makes no survey claims.

Emergencies create a coordination challenge as much as a response challenge. A field report must reach the right people, coordinators need to know which resources are available, and response teams need a clear way to share progress. When these updates sit in disconnected tools, it becomes harder to maintain one current picture of the incident and the response.

For my PS045 Service-Oriented Architecture project, I developed **Aegis**, a local prototype for coordinating emergency incident reports, rescue resources, and field response workflows. I used AI assistance during implementation and documentation, then reviewed and ran the project locally. The work is helping me understand how service boundaries, security, and data ownership support a real coordination need.

![Aegis architecture showing JWT security, API Gateway, Eureka discovery, four Spring services, and PostgreSQL](../assets/linkedin-aegis-architecture.png)

*Aegis separates emergency capabilities into services and routes requests through a secured API Gateway.*

## From the problem to requirements

The project brief points to several people who need to coordinate: emergency officials, resource coordinators, and field responders. Their practical questions are: **What happened? Where is it? How urgent is it? Which resources are available? Who is responding, and what is the latest status?**

I translated those questions into requirements for incident reporting, rescue inventory, dispatch, and response status updates. A dispatch should not reserve more units than are available. The system should also restrict administrative actions, such as adding rescue inventory, to authorized officials.

## Applying the DTI process

I used DTI to mean **Design Thinking and Innovation** and mapped the project to five stages:

- **Empathize:** identify the needs and concerns of officials, coordinators, and responders from the project brief. Direct stakeholder research is still pending.
- **Define:** frame the coordination gap as keeping incident details, resource availability, and field updates aligned.
- **Ideate:** propose a shared operations view backed by independently owned service capabilities.
- **Prototype:** implement the APIs, dashboard, authentication, service discovery, and database persistence.
- **Test and learn:** exercise the workflow locally and prepare a questionnaire to gather stakeholder feedback in a future iteration.

The questionnaire is ready, but **no responses or findings are being claimed**. Actual feedback is the next step for validating the assumptions and improving the design.

![DTI stages for Aegis: Empathize, Define, Ideate, Prototype, and Test; questionnaire prepared, survey results pending](../assets/linkedin-dti-process.png)

## The service design

Aegis contains four business services. **Auth Service** issues JWTs and assigns roles. **Incident Service** records and tracks reports. **Resource Service** manages rescue assets and available quantities. **Response Service** coordinates dispatch and status changes. A Spring Cloud API Gateway provides one API entry point; Eureka Discovery Server keeps service locations; Spring Cloud LoadBalancer supports calls through service IDs. Each data-owning service uses its own PostgreSQL database.

During a dispatch, Response Service verifies the incident, asks Resource Service to reserve a unit, records the workflow, and updates the incident status. When the response is completed or cancelled, the allocation reference is used to release the same units. This is a synchronous, saga-like workflow with compensation; it is not a distributed ACID transaction.

## Local validation

On 29 November 2026, the local demo ran through the Gateway using a responder JWT. The response workflow completed, the incident moved to `RESOLVED`, and the rescue resource returned to three available units. I confirmed the corresponding incident, response, and resource rows in PostgreSQL. The local dashboard showed the Eureka registrations, including two Incident instances. The automated suite includes domain unit tests, H2-backed integration tests, YAML-backed provider contract tests for Incident and Resource, and consumer contract checks for Response. GitHub Actions passed `mvn clean verify` with 17 tests across 10 classes and no failures, errors, or skips.

## What comes next

Aegis is an academic prototype, not a certified or operational emergency dispatch system. It does not yet provide live GPS tracking, offline operation, or a completed stakeholder study. Next, I plan to collect voluntary feedback, review failure and compensation scenarios, and refine the interface based on what participants actually need. Any real emergency deployment would require formal safety, privacy, security, reliability, and operational review.

**Project repository:** https://github.com/PmdSarfarazKhan/ps045-aegis-emergency-response

**Project:** PS045 — Emergency Incident Response & Rescue Resource Allocation System

#DesignThinking #Innovation #Microservices #SpringBoot #SoftwareArchitecture #EmergencyResponse #PostgreSQL #StudentProject
