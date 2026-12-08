<!--
Sync Impact Report
Version change: unversioned scaffold -> 1.0.0 (initial project-specific constitution)
Modified principles:
- PRINCIPLE_1_NAME placeholder -> I. Domain Integrity and Donor Safety
- PRINCIPLE_2_NAME placeholder -> II. Secure Identity and Privacy
- PRINCIPLE_3_NAME placeholder -> III. Layered Architecture and Simplicity
- PRINCIPLE_4_NAME placeholder -> IV. Durable Data and History
- PRINCIPLE_5_NAME placeholder -> V. Verified Quality and Incremental Change
Added sections: Project Baseline and Technical Constraints; Development Workflow and Quality Gates
Removed sections: none
Follow-up TODO: confirm the original ratification date.
-->

# BloodLink Constitution

## Core Principles

### I. Domain Integrity and Donor Safety
BloodLink MUST support one user account in both donor and requester modes; changing a mode
MUST NOT revoke existing commitments or change donor availability. Hospitals are not direct
platform actors. BloodLink coordinates potential donors and requests but MUST NOT replace
authorized transfusion centers, confirm clinical compatibility, or facilitate direct blood
exchange between individuals. A donation MUST proceed through the applicable authorized
transfusion-center process. Rationale: platform matching is not a medical decision or a
substitute for Morocco's authorized donation process.

### II. Secure Identity and Privacy
The backend MUST validate Clerk-issued authentication tokens and MUST enforce authorization
and resource ownership on every protected operation; frontend checks are not authorization.
All inputs MUST be validated at the server boundary. Personal, health-related, and location
data MUST be minimized, access-controlled, and disclosed only for a defined platform need.
Credentials and API keys MUST NOT be committed or exposed; sensitive configuration MUST use
environment variables or an approved secret manager.

### III. Layered Architecture and Simplicity
The application MUST retain Spring Boot on the backend and React with TypeScript on the
frontend. Frontend-backend communication MUST use REST APIs with shared, documented
contracts. Backend responsibilities MUST remain separated across controllers, services,
repositories, entities, and DTOs; frontend components MUST be reusable where reuse improves
consistency. Changes MUST follow SOLID principles, established naming conventions, and
centralized exception handling. WebSocket with STOMP MAY be used when a concrete real-time
need justifies it, such as private notifications. Redis MUST NOT be introduced without a
documented requirement, alternatives review, and explicit design approval.

### IV. Durable Data and History
The existing database technology MUST be preserved unless an approved decision includes a
data-preserving migration plan. Schema changes MUST use versioned database migrations,
preserve existing data, maintain referential integrity, and define appropriate constraints
and relationships. Business entities MUST be logically deleted rather than physically
deleted. Blood requests and their status history MUST remain available as historical
records; deletion or anonymization of personal data MUST follow approved retention and
privacy requirements without erasing business history.

### V. Verified Quality and Incremental Change
Changes MUST be tested at the risk-appropriate level. Critical business rules, authentication
and authorization, REST endpoints, and frontend-backend integration MUST have tests or
documented verification. API contract changes MUST be coordinated across frontend and backend.
Contributors MUST extend the existing application incrementally, reuse suitable components
and services, and identify architectural inconsistencies before proposing structural changes.
The application MUST NOT be rebuilt from scratch as a substitute for understanding its
current behavior.

## Project Baseline and Technical Constraints

This constitution establishes governance and target constraints; it does not assert that
every target is already implemented.

**Observed repository baseline**

- The backend build declares Spring Boot, Java 17, JPA, Spring Security, WebSocket support,
  and both MySQL and PostgreSQL drivers. The active development datasource is configured
  for MySQL. The shared JPA configuration currently sets Hibernate schema auto-update,
  which does not meet the versioned-migration rule for governed schema changes.
- The frontend is a React and TypeScript Vite application and declares Clerk and STOMP
  client dependencies.
- Backend configuration currently includes local JWT settings, while the checked-in
  security and JWT service classes are placeholders. Dependency declarations and
  configuration are not proof that Clerk token validation or authorization is complete.
- The README lists hospitals as actors and describes JWT security. The architecture document
  instead records Clerk and a single user with donor/requester modes; this constitution
  adopts the latter as the project direction and treats the README discrepancy as requiring
  correction when that documentation is next updated.
- The architecture document selects MySQL for the MVP, REST APIs, private WebSocket/STOMP
  notifications, and describes Flyway migrations as a planned addition. It treats Artemis
  as optional future messaging. These plans are not evidence that the features or migration
  tooling are operational.

**Target constraints**

- Use the existing configured database, currently MySQL in development; do not switch to
  PostgreSQL, MariaDB, or another database without explicit approval and a safe migration
  plan. Keep database-specific choices visible in design and migration documentation.
- Clerk is the platform identity provider. Backend verification of Clerk tokens and
  resource-level authorization are required even where existing JWT-related code or
  documentation describes an earlier approach.
- REST is the default communication mechanism. Introduce WebSocket/STOMP only for a
  justified real-time workflow and secure each subscription and destination by identity
  and ownership. Do not add Redis without a separately documented, approved need.
- Hospitals and transfusion centers may be represented as authorized collection locations
  or institutional process participants where appropriate, but MUST NOT be modeled as
  direct platform user actors under this constitution.

## Development Workflow and Quality Gates

- Work MUST use Git feature branches. Changes MUST be reviewed before merging into `main`.
- Frontend and backend contributors MUST maintain shared API contracts and coordinate
  breaking or behavior-changing contract updates.
- Schema changes MUST include versioned migrations and MUST be verified against existing
  data; migrations MUST NOT silently discard or rewrite historical request states.
- Tests MUST cover the affected critical business rules and security boundaries. REST
  endpoint and frontend-backend integration changes MUST be verified with focused automated
  tests where feasible; remaining manual verification MUST be recorded in the change review.
- Significant architectural decisions and deviations from this constitution MUST be
  documented with rationale, alternatives considered, and any migration or operational
  consequences.

## Governance

This constitution governs feature specifications, implementation plans, code changes, and
reviews. A contributor proposing an exception MUST document its scope, rationale, risks, and
remediation or expiry conditions. Exceptions and amendments require review by the project
maintainers before merge; no exception may waive safe blood-donation procedures, backend
authorization, privacy protections, or preservation of historical business records.

Amendments MUST update this document in the same reviewed change that introduces the
governance change. Each amendment MUST record its impact and use semantic versioning:
MAJOR for incompatible principle or governance changes, MINOR for new principles or material
expansion, and PATCH for clarifications and non-semantic corrections. Reviews MUST check
changes for compliance with the principles, tests and API contracts, database integrity,
privacy, and any documented exception. The project MUST revisit this constitution when
architecture or applicable donation processes change.

**Version**: 1.0.0 | **Ratified**: TODO(RATIFICATION_DATE): original adoption date unknown | **Last Amended**: 2026-12-05
