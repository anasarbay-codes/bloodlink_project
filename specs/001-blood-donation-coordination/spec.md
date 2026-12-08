# Feature Specification: Blood Donation Coordination Platform

**Feature Branch**: Not created (no `before_specify` hook configured)

**Created**: 2026-12-05

**Status**: Draft

**Input**: User description: "Specify BloodLink's functional scope against the existing documentation, include implementation status, and do not implement features."

## Clarifications

### Session 2026-12-05

- Q: Who should have authority to record a donation as confirmed, and what proof must they have? → A: Donors may self-report completion, setting it to confirmed immediately; an administrator may review afterward.
- Q: How should the specification handle your self-report decision while the current constitution still requires transfusion-center verification for confirmed donations? → A: Remove donation confirmation from this spec until the governance decision is resolved.
- Q: What evidence should an administrator record before marking a transfusion center as verified and allowing it on new requests? → A: Do not mark centers verified until the project agrees on a verification standard.
- Q: How long should a donor's consented location remain usable for distance-based matching before it must be refreshed? → A: Retain it until the donor withdraws consent or changes availability.
- Q: When a user leaves BloodLink, how should their personal identifiers be handled while request and status history must be preserved? → A: Defer user-initiated erasure details until qualified local review; keep logical account deactivation in scope and do not physically delete business history.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Join and Use Both Account Modes (Priority: P1)

As a visitor, I want to register and sign in, complete my profile, and use the same account as
a donor, a requester, or both, so I can participate without maintaining duplicate accounts.

**Why this priority**: Every private workflow depends on a verified account, and the project's
design explicitly gives one user both capabilities.

**Independent Test**: Register a test account, complete onboarding in either mode, enable the
other capability, and verify that the same account can reach both relevant areas.

**Acceptance Scenarios**:

1. **Given** a visitor without an account, **When** they complete registration and sign in,
   **Then** they reach onboarding with an authenticated account.
2. **Given** an authenticated user without a local profile, **When** they complete onboarding
   more than once, **Then** one profile remains and its role is not elevated by submitted data.
3. **Given** a user with donor and requester capabilities, **When** they switch the active
   mode, **Then** existing requests, commitments, and donor availability remain unchanged.

### User Story 2 - Create and Follow a Blood Request (Priority: P1)

As a requester, I want to submit a blood request for a verified transfusion center and follow
its review and progress, so potential donors can be mobilized through an authorized process.

**Why this priority**: A safe, reviewable request is the central unit of coordination.

**Independent Test**: With a verified center and requester account, create a valid request,
moderate it as an administrator, then inspect its status and history as its owner.

**Acceptance Scenarios**:

1. **Given** a valid request and verified center, **When** the requester submits it,
   **Then** it is saved as pending review and is not visible as an open request.
2. **Given** a pending request, **When** an administrator approves or rejects it,
   **Then** its state changes accordingly and the requester is informed.
3. **Given** a request owned by another user, **When** a requester attempts to change or
   cancel it, **Then** the action is denied and no private information is revealed.
4. **Given** a request with active commitments, **When** it is cancelled or expires,
   **Then** its prior states and commitments remain in its history.

### User Story 3 - Find and Respond to a Request (Priority: P1)

As a donor, I want to find requests that meet the platform's conservative matching criteria
and make or withdraw a commitment, so I can offer help without being told that a match is
clinical advice.

**Why this priority**: Donor discovery and a capacity-safe response connect requests to
potential donors while leaving medical decisions to authorized professionals.

**Independent Test**: Provide eligible and ineligible donor profiles and requests; verify
search visibility, matching exclusions, capacity enforcement, and commitment history.

**Acceptance Scenarios**:

1. **Given** an open, unexpired request and an available donor with a matching declared blood
   group, **When** the donor searches, **Then** the request may appear with public center
   details and approximate distance only where the donor consented to location use.
2. **Given** a donor with no eligible profile or a request they own, **When** they try to
   respond, **Then** the platform refuses the commitment.
3. **Given** one remaining place and multiple simultaneous eligible responses, **When** they
   are submitted, **Then** no more than one response occupies the place.
4. **Given** a donor has already made the same active commitment, **When** they repeat the
   response, **Then** the existing commitment is returned rather than creating a duplicate.

### User Story 4 - Maintain Safe Requests and Centers (Priority: P1)

As an administrator, I want to maintain center records and moderate requests, while center
verification remains blocked until its standard is approved, so unsafe or unauthorized
activity is not presented as approved.

**Why this priority**: The documented workflow requires request review and verified centers
before publication; hospitals are not direct platform actors.

**Independent Test**: Use an administrator account to create and update center records,
verify an attempt is blocked before a standard is approved, and test moderation against a
verified fixture; resolve a report and suspend a user, then verify audit history and
non-admin denial.

**Acceptance Scenarios**:

1. **Given** a request for an unverified center, **When** it is submitted or reviewed,
   **Then** it cannot become open.
2. **Given** no center-verification standard has been approved, **When** an administrator
   attempts to verify a center, **Then** verification is blocked.
3. **Given** a non-administrator, **When** they attempt an administrative action,
   **Then** the action is denied.
4. **Given** an administrator makes a moderation or status decision, **When** the decision is
   saved, **Then** its actor, target, time, and outcome are retained without storing tokens
   or medical records.

### User Story 5 - Follow Activity and Review History (Priority: P2)

As an authenticated user, I want a dashboard, private notifications, and histories that
follow my account rather than my current mode, so I can understand what needs attention and
what happened previously.

**Why this priority**: Persistent, private activity information supports follow-through and
continuity when users switch between donor and requester tasks.

**Independent Test**: Create requests, commitments, and notifications for a test user; switch
modes, mark a notification read, disconnect and reconnect, and verify the same account-owned
history remains available.

**Acceptance Scenarios**:

1. **Given** an authenticated user with activity in both modes, **When** they open their
   dashboard or history, **Then** the content is scoped to their account and reflects the
   relevant activity.
2. **Given** an unread notification, **When** its owner marks it read, **Then** its read state
   persists across sessions.
3. **Given** a user reconnects after missing a real-time alert, **When** they open their
   notifications, **Then** persisted notifications are available without exposing another
   user's notifications.

### Edge Cases

- Registration succeeds with the identity provider but the local profile does not yet exist;
  onboarding can be retried without creating a second account.
- The authentication token is absent, expired, invalid, or associated with a suspended account.
- A user changes mode while a commitment is active or while donor availability is enabled.
- The requester is also the donor attempting to respond to their own request.
- A request uses an unverified center, has an invalid or elapsed closing time, or receives no
  eligible donors.
- A donor withdraws location consent, changes availability, has no current location, or is no
  longer available; invalidated location data must not be used for matching.
- A center becomes inactive after requests already refer to it.
- Concurrent responses compete for the last place, or one donor responds to multiple requests.
- A reservation expires after the cleanup process is delayed; the server still checks its
  expiry before accepting another action.
- A requester cancels a request while donor commitments exist; the request and commitment
  histories remain intact.
- A user asks to report or confirm donation completion; this workflow is deferred until the
  governance decision is resolved.
- A notification is delivered more than once, or the recipient is disconnected at delivery.
- A user attempts to read or modify another user's profile, request, commitment, notification,
  location, or history.
- A business entity is deactivated or removed from active use while historical records refer
  to it; references and status history remain intact.

## Current Implementation Status

The requested functions are proposed scope, not claims about existing behavior. The frontend
currently shows a starter demonstration screen. The backend contains configuration and
placeholder classes, and the available automated test only checks application context
startup. The design document describes most workflows as proposed; those descriptions are
not evidence that they work in the application.

| Requested functionality | Status | Repository evidence |
|---|---|---|
| Registration and authentication using Clerk | Partial — scaffolding only | Clerk dependency is declared, but there is no integrated sign-in flow or backend Clerk-token validation; existing JWT-related classes are placeholders. |
| User profile management | Missing | No working profile workflow or domain model. |
| Donor availability management | Missing | No working donor profile or availability workflow. |
| Blood request creation and management | Missing | Requests and moderation appear in design documentation only. |
| Blood request search and filtering | Missing | No request search workflow. |
| Donor/requester matching | Missing | Matching rules are proposals in the design document only. |
| Donation response and confirmation | Response missing; confirmation deferred | No commitment workflow exists; confirmation is excluded pending a governance decision. |
| Notification management | Missing | No persistent notification workflow. |
| Blood transfusion center information | Missing | Centers are described in the design document, but no working catalog exists. |
| Donation and request history | Missing | No history workflow or business records. |
| Administration and moderation | Missing | No working administration or moderation workflow. |
| User dashboards | Missing | No role/mode dashboards; the current screen is starter content. |

No requested end-user functionality is confirmed as complete. The repository does contain
project documentation and application scaffolding; this specification does not treat either
as implemented platform behavior.

## Requirements *(mandatory)*

The scope is the user-facing and administrative workflows listed in the user request,
constrained by the project constitution and architecture document. Requirements below
describe outcomes and observable behavior; the status inventory above describes current
implementation, not a commitment that code already exists.

### Functional Requirements

- **FR-001 (P1)**: Visitors MUST be able to register, sign in, and sign out using Clerk.
  Protected actions MUST require a valid authenticated identity.
  **Acceptance**: A valid signed-in identity can proceed to onboarding; missing, invalid, or
  expired credentials cannot read or change protected information.
- **FR-002 (P1)**: The system MUST associate one local account with one verified Clerk identity
  and MUST make first-time profile creation safe to retry.
  **Acceptance**: Repeating onboarding for the same identity does not duplicate the profile
  or alter its security role; client-submitted data cannot grant administrator access.
- **FR-003 (P1)**: Users MUST be able to view and update their own permitted profile
  information and preferences.
  **Acceptance**: A user can retrieve and update their own profile; attempts to update
  another account's profile are denied without revealing private fields.
- **FR-004 (P1)**: A user MUST be able to act as both donor and requester from one account;
  the active display mode MUST NOT be an authorization boundary.
  **Acceptance**: Switching modes changes the relevant experience without requiring a second
  account or changing commitments, history, or donor availability.
- **FR-005 (P1)**: Users MUST be able to create and maintain a donor profile with a declared
  blood group, availability, and optional location use.
  **Acceptance**: A donor can update their own profile; matching excludes unavailable
  profiles and profiles without the information needed for the selected search.
- **FR-006 (P1)**: Location use MUST be optional and controlled by explicit donor consent.
  Location data remains usable for matching only while consent remains active and the donor's
  availability state is unchanged from when the location was submitted.
  **Acceptance**: Withdrawing consent or changing availability deletes the stored location
  and stops location-based matching until a fresh location is submitted with consent;
  requesters never see a donor's exact location or home address.
- **FR-007 (P1)**: Requesters MUST be able to submit a request with a declared blood group,
  declared urgency, positive target donor count, verified collection center, and future
  expiry.
  **Acceptance**: A valid new request is saved as pending review; invalid fields, an
  unverified center, or an elapsed expiry prevent submission; patient identity and medical
  records are not required.
- **FR-008 (P1)**: Requesters MUST be able to view and manage only their own requests and
  cancel requests in PENDING_REVIEW, OPEN, or RESERVED states.
  **Acceptance**: Owners can see current status and permitted actions; other users cannot
  modify the request; cancellation ends its active reservations and retains all previous
  request and commitment statuses.
- **FR-009 (P1)**: Administrators MUST be able to approve or reject pending requests with a
  recorded outcome and reason.
  **Acceptance**: Only an authorized administrator can moderate; only an approved request
  for a verified center can become available for donor search; the requester is notified.
- **FR-010 (P1)**: Donors MUST be able to search and filter requests that are open and not
  expired, using declared blood group, urgency, and public center or area information.
  **Acceptance**: Results exclude the user's own requests, unverified centers, closed
  requests, and expired requests; location-based results require donor consent and reveal
  only approximate distance.
- **FR-011 (P1)**: The MVP matching process MUST use the same declared ABO/Rh group as the
  conservative candidate filter and MUST NOT describe a result as clinical compatibility.
  **Acceptance**: A differing declared group is not presented as a match in the MVP; matching
  results state that final eligibility and compatibility are determined by the authorized
  transfusion center.
- **FR-012 (P1)**: Eligible donors MUST be able to make a commitment to an open request,
  subject to its remaining target capacity.
  **Acceptance**: Active reservations never exceed the target; a donor can have at most one
  active reservation; repeated submission of the same active commitment returns the existing
  commitment; simultaneous attempts cannot overfill capacity.
- **FR-013 (P1)**: Donors MUST be able to cancel an eligible active commitment, and the
  system MUST expire overdue reservations.
  **Acceptance**: A released place becomes available only when the request remains valid;
  expiry is checked when actions occur even if background cleanup is delayed; all status
  changes remain in the history.
- **FR-014 (P2)**: Users MUST be able to view their notifications and mark them read.
  Notifications MUST be private, persisted, and recoverable after a disconnected session.
  **Acceptance**: Only the recipient can list or update a notification; a repeated delivery
  does not create multiple visible copies; reconnecting exposes missed persisted notices.
- **FR-015 (P1)**: Authenticated users MUST be able to view public information for verified,
  active collection centers.
  **Acceptance**: Unverified or inactive centers are not offered for new requests; public
  center information contains no private donor or patient data.
- **FR-016 (P1)**: Administrators MUST be able to create, update, and deactivate
  collection-center records. No center may be marked verified until stakeholders approve a
  documented verification standard.
  **Acceptance**: Before approval of that standard, center verification is blocked and no
  request can proceed to OPEN using an unverified center. After approval, only administrators
  may verify centers using evidence that meets the standard; deactivation prevents new
  requests while existing references and histories remain intact.
- **FR-017 (P1)**: Users MUST be able to view their own request and commitment history,
  independently of their currently selected mode.
  **Acceptance**: The owner can see historical statuses and permitted details after
  cancellation, expiry, or mode changes; another user cannot access that history.
- **FR-018 (P1)**: Administrators MUST be able to review reports, suspend or reactivate
  accounts, and inspect moderation activity.
  **Acceptance**: Each administrative action is restricted to an administrator and recorded
  with actor, target, time, and outcome; a suspended account cannot perform ordinary
  platform actions.
- **FR-019 (P2)**: The system MUST provide account-scoped donor, requester, and administrator
  dashboards showing the relevant current activity.
  **Acceptance**: Donor views show eligible requests and active commitments; requester views
  show owned requests and progress; administrator views show moderation work; all views
  exclude information the viewer is not authorized to see.
- **FR-020 (P1)**: The system MUST enforce authentication, authorization, ownership, and
  input validation for every protected operation.
  **Acceptance**: Tests for absent or invalid identity, wrong owner, insufficient privilege,
  suspended account, and malformed input result in denial or a clear validation response
  without disclosing protected data.
- **FR-021 (P1)**: Business entities MUST be logically deleted or deactivated rather than
  physically deleted, and blood-request status history MUST be preserved. User-initiated
  personal-data erasure is out of scope until qualified local review defines the retention
  policy.
  **Acceptance**: Deactivation does not cascade-delete requests, commitments, notifications,
  or audit history; no user-initiated erasure is offered before the policy is approved; any
  legally required personal-data removal follows that policy without rewriting request
  history.

### Key Entities *(include if data involved)*

- **Account**: A unique authenticated person with a local profile, account status, and
  permission level.
- **Donor profile**: A user's declared blood group, availability, and optional consented
  location information.
- **Collection center**: Public center information and its verification and active status.
- **Blood request**: An owned request with a declared need, target donor count, center,
  expiry, and preserved lifecycle statuses.
- **Donation commitment**: A donor's response to a request, including reservation,
  cancellation, or expiry. Completion reporting and confirmation are deferred from this
  specification.
- **Notification**: A private, persistent notice for one account with a read state.
- **Moderation record**: An administrative decision or report outcome associated with its
  actor and target.
- **Audit record**: A minimal record of sensitive administrative actions and state
  transitions; it excludes authentication tokens and medical records.

### Business Rules

- **BR-001**: A single account may use donor and requester capabilities; active mode is a
  presentation preference, not a permission grant.
- **BR-002**: Hospitals are not direct platform actors. The platform does not arrange
  person-to-person blood exchange or replace authorized transfusion centers.
- **BR-003**: A blood request is not open to donors until it has been approved and references
  a verified center.
- **BR-004**: A match is a mobilization aid based on declared information, not medical advice
  or confirmation of donor eligibility.
- **BR-005**: This specification covers donor responses as commitments only. Donation
  completion reporting and confirmation are deferred until the governance decision is
  resolved.
- **BR-006**: Active reservations never exceed the request target; a donor cannot hold
  multiple active reservations.
- **BR-007**: Request and commitment histories remain associated with their owners and retain
  prior statuses after cancellation, expiry, or deactivation.
- **BR-008**: Personal and location data are disclosed only to the minimum extent needed for
  the workflow. Exact donor location and patient identity are not exposed to requesters.
  Location data is invalidated when consent is withdrawn or availability changes.
- **BR-009**: Administrators alone may moderate requests, manage center verification, handle
  reports, and suspend accounts; each such action is auditable.
- **BR-010**: Requests start in PENDING_REVIEW; approval moves a request to OPEN only when
  its center is verified, and rejection moves it to REJECTED. Requesters may cancel
  PENDING_REVIEW, OPEN, or RESERVED requests; expiry moves an eligible request to EXPIRED.
  An OPEN request moves to RESERVED when its target is filled with active reservations and
  returns to OPEN if a reservation is released before expiry. Every transition is retained.
  FULFILLED is not part of this specification while donation confirmation is deferred.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: At least 9 out of 10 representative test users complete registration and
  account setup, including selecting a mode, within 3 minutes without facilitator help.
- **SC-002**: At least 9 out of 10 requester test users submit a valid request with a
  verified center and can later identify its current status within 3 minutes.
- **SC-003**: In a demonstration containing 1,000 test requests, 95% of donor searches show
  results within 1 second, consistent with the architecture document's stated demonstration
  target.
- **SC-004**: In the authorization test suite, zero attempts by unauthenticated users,
  non-owners, or non-administrators successfully read or change protected records.
- **SC-005**: In all capacity and concurrency tests, active reservations never exceed the
  request target, including when multiple donors compete for the last place.
- **SC-006**: 100% of request cancellation, expiry, or entity-deactivation tests preserve
  prior request statuses and existing commitments.
- **SC-007**: In usability tests, at least 9 out of 10 participants can explain that a match
  is not clinical approval and that any actual donation occurs through an authorized center.

## Assumptions

- Clerk is the selected identity provider, as stated in the project documentation and user
  request. The backend remains responsible for validating identity and enforcing permissions.
- The local account has a USER or ADMIN permission level; donor and requester are capabilities
  available to a regular user, not separate security roles.
- A requester may be acting for another person. Patient identity, diagnosis, prescription,
  and medical records are outside this scope.
- The project has not selected a center-verification standard. Until stakeholders approve
  one, administrators may maintain center records but cannot mark them verified, and requests
  cannot proceed to OPEN. No particular Moroccan authority, directory, or evidence source is
  assumed. Automated institutional integration is not assumed.
- The user's preferred donor self-report policy is recorded in Clarifications, but donation
  completion reporting and confirmation are excluded from this specification until the
  governance decision is resolved.
- Matching uses identical declared ABO/Rh groups for the MVP. It does not evaluate expanded
  clinical compatibility or donor eligibility.
- The architecture document's proposed maximum request count, matching radius, and
  reservation duration are not finalized here; product and center partners must confirm
  them before implementation. The selected location-retention rule is recorded in
  Clarifications and has no automatic time-based expiry.
- Data-retention periods, anonymization rules, and obligations for personal and health-related
  data in Morocco require review with qualified local stakeholders before production.
- User-initiated personal-data erasure is deferred until that review; logical account
  deactivation is in scope and must preserve business history.
- The numeric success targets above are draft acceptance goals for planning and can be
  revised by project stakeholders before implementation.
- Notifications are in-app and persisted, with real-time delivery while the user is connected.
  SMS, email, and external push delivery are out of scope unless separately approved.
- Out of scope: blood inventory, diagnosis, prescription, clinical compatibility decisions,
  direct exchange, payments, product transport, automated hospital integration, and
  donation completion reporting and confirmation pending the governance decision.
