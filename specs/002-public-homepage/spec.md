# Feature Specification: BloodLink Public HomePage

**Feature Branch**: `Not created (no before_specify hook configured)`

**Created**: 2026-12-08

**Status**: Draft

**Input**: User description: "Specify the public BloodLink HomePage at `/` using the stated French content, navigation, theme, accessibility, and responsive requirements; do not implement it."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Discover BloodLink (Priority: P1)

As an unauthenticated visitor, I want to understand BloodLink's purpose so I can discover how it brings donors and people requesting blood together.

**Why this priority**: Explaining the platform is the primary purpose of the public landing page and helps visitors choose whether to continue.

**Independent Test**: Open `/` without an account and verify that the page identifies BloodLink, explains its purpose in French, and provides access to its in-page sections.

**Acceptance Scenarios**:

1. **Given** a visitor who is not signed in, **When** they open `/`, **Then** the HomePage loads without requiring authentication and explains that BloodLink coordinates donors and requests.
2. **Given** the HomePage is open, **When** the visitor selects “Fonctionnement” or “Pourquoi BloodLink”, **Then** the page moves to the corresponding section without navigating to another page.

### User Story 2 - Access Sign In or Sign Up (Priority: P1)

As a visitor, I want to open the existing sign-in or registration page so I can access or create a BloodLink account.

**Why this priority**: Visitors need clear paths to the existing authentication journeys without creating a second authentication experience.

**Independent Test**: Activate each authentication link from the HomePage and verify its destination is the existing Clerk route.

**Acceptance Scenarios**:

1. **Given** the visitor is on `/`, **When** they activate “Connexion”, **Then** they are taken to `/sign-in`.
2. **Given** the visitor is on `/`, **When** they activate “Inscription”, “Donner du sang”, or “Demander du sang”, **Then** they are taken to `/sign-up`.
3. **Given** the visitor is on the final call to action or footer, **When** they select its sign-in or registration link, **Then** it opens `/sign-in` or `/sign-up` respectively.

### User Story 3 - Understand the Donation Process (Priority: P1)

As a visitor, I want to understand the main steps for donors and blood requesters so I know what participation involves.

**Why this priority**: A clear, safe explanation sets accurate expectations before a visitor registers.

**Independent Test**: Read the “Fonctionnement” section and confirm its three steps are understandable and describe donation through a transfusion center.

**Acceptance Scenarios**:

1. **Given** the visitor reaches “Fonctionnement”, **When** they read the section, **Then** they see, in order, “Créer un compte”, “Trouver une correspondance”, and “Participer au don via un centre de transfusion”.
2. **Given** the visitor reads the process, **When** they interpret how a donation takes place, **Then** the page does not suggest direct person-to-person blood exchange or present a match as clinical approval.

### User Story 4 - Choose a Preferred Activity (Priority: P2)

As a visitor, I want to compare donor and requester activities before registering so I can choose how to begin.

**Why this priority**: Visitors should understand both participation paths before they commit to registration.

**Independent Test**: Review both activity cards, verify each has a registration call to action, and confirm neither implies a separate account type.

**Acceptance Scenarios**:

1. **Given** the visitor reaches the activities section, **When** they review the donor card, **Then** it is titled “Je souhaite donner du sang”, includes a short French description, and offers a registration action to `/sign-up`.
2. **Given** the visitor reviews the requester card, **When** they read “J'ai besoin de sang”, **Then** it includes a short French description and offers a registration action to `/sign-up`.
3. **Given** the visitor reads either activity card, **When** they consider account creation, **Then** the content makes clear that donor and requester activities are both available to the same USER account.

### User Story 5 - Change and Retain the Visual Theme (Priority: P2)

As a visitor, I want to switch between Light Mode and Dark Mode and retain my choice after refreshing the HomePage.

**Why this priority**: A retained theme choice improves comfort and consistency for returning visitors.

**Independent Test**: Change the theme, verify the specified colors and readable controls, refresh `/`, and verify the same theme remains selected.

**Acceptance Scenarios**:

1. **Given** no saved theme preference exists, **When** the visitor opens the HomePage, **Then** Light Mode is displayed.
2. **Given** the visitor selects Dark Mode, **When** the page changes theme, **Then** the Dark Mode palette is applied and the toggle communicates the current mode accessibly.
3. **Given** a visitor has selected either theme, **When** they refresh the page in the same browser, **Then** their selected theme is restored.

### User Story 6 - Use the HomePage Across Devices (Priority: P2)

As a visitor, I want to use the HomePage on a mobile phone, tablet, or desktop so I can discover and access BloodLink on my device.

**Why this priority**: Public access should not depend on a particular screen size or input method.

**Independent Test**: Check representative mobile, tablet, and desktop viewport widths and complete the primary navigation and registration actions using a keyboard.

**Acceptance Scenarios**:

1. **Given** a mobile viewport, **When** the visitor opens and operates the navigation, **Then** all HomePage links and theme controls remain available without content being clipped or requiring horizontal page scrolling.
2. **Given** a tablet or desktop viewport, **When** the visitor views the page, **Then** all sections, content, and primary actions are visible and usable in a responsive layout.
3. **Given** a visitor uses only a keyboard, **When** they move through the page, **Then** every interactive element can be reached and activated, focus is visible, and in-page navigation reaches its target.

### Edge Cases

- A visitor opens `/` directly without an authenticated session; the page remains available and does not redirect to a protected area.
- A saved theme preference is absent or unreadable; the page starts in Light Mode and remains usable.
- The visitor changes theme while using the mobile navigation; both controls remain operable and the selected theme is retained.
- A narrow viewport or enlarged text causes layout pressure; content and controls remain available without horizontal page scrolling or overlap.
- The blood donation illustration cannot be displayed; the page content and actions remain understandable and usable.
- A visitor follows an in-page link when the matching section is near the bottom of the document; the intended section remains identifiable and reachable.
- An authentication route is unavailable; the HomePage continues to expose only the specified destinations and does not substitute an unimplemented page.
- A visitor reads platform capabilities that are not yet operational; wording does not imply a guarantee or present them as currently available.

## Requirements *(mandatory)*

### Scope and Boundaries

- This feature specifies only the public HomePage at `/`.
- The only permitted destinations outside the HomePage are `/sign-in` and `/sign-up`. All other navigation is within-page navigation.
- No About, Contact, FAQ, onboarding, dashboard, administration, or other page is included.
- The feature does not create authentication forms, change Clerk configuration, or add backend, database, API, donor/requester business, or administrative behavior.

### Existing Documentation Alignment and Discrepancies

- The project constitution and `001-blood-donation-coordination` specification require one USER account to support donor and requester modes. This HomePage specification follows that rule and does not present them as separate account types.
- The constitution requires donation activity to proceed through an authorized transfusion center and prohibits describing platform matching as clinical approval. The process content in this specification preserves those safeguards.
- The existing `001-blood-donation-coordination` specification says the repository has no integrated sign-in flow. The current frontend source declares Clerk Sign In and Sign Up routes and a Clerk provider. Route wiring is present, but that alone does not establish that authentication is operational in every environment; the HomePage must link to the declared routes and must not change their configuration.
- The requested `BloodLink_Design_UI_UX.md` reference was not found in the repository. This specification uses the exact palette and typography supplied in the feature request and does not infer additional design tokens from the missing reference.

### Functional Requirements

- **FR-001 (P1)**: The HomePage MUST be reachable at `/` by visitors who are not signed in.
  **Acceptance**: A visitor without a session can open `/` and view the HomePage without being redirected to an authenticated area.
- **FR-002 (P1)**: The navigation MUST include the BloodLink logo, “Accueil”, “Fonctionnement”, “Pourquoi BloodLink”, a Light/Dark Mode toggle, “Connexion”, and “Inscription”. “Accueil” and the logo MUST return to the HomePage's introductory section; section links MUST move to their corresponding HomePage sections.
  **Acceptance**: Every navigation item has a working in-page target or one of the two allowed authentication destinations; no other page destination is present.
- **FR-003 (P1)**: The hero MUST display the headline “Chaque don peut sauver une vie.”, a short French description of BloodLink, a professional blood donation illustration, and “Donner du sang” and “Demander du sang” actions.
  **Acceptance**: Both activity actions lead to `/sign-up`; the illustration has appropriate French alternative text unless it is purely decorative.
- **FR-004 (P1)**: The “Fonctionnement” section MUST present, in order, the three steps “Créer un compte”, “Trouver une correspondance”, and “Participer au don via un centre de transfusion”.
  **Acceptance**: All three steps appear in that order, and the wording does not represent matching as clinical advice or permit direct exchange between individuals.
- **FR-005 (P1)**: The HomePage MUST present donor and requester activity cards titled “Je souhaite donner du sang” and “J'ai besoin de sang”, each with a short French description and a registration action to `/sign-up`.
  **Acceptance**: The cards explain the activities without suggesting that they require separate accounts; a single USER account supports both modes.
- **FR-006 (P1)**: The “Pourquoi BloodLink” section MUST present Géolocalisation, Notifications en temps réel, Compatibilité sanguine, Sécurité des comptes, Rapidité de mise en relation, and Solidarité communautaire as intended platform capabilities.
  **Acceptance**: The wording does not guarantee unimplemented functionality, clinical compatibility, donation outcomes, or service availability.
- **FR-007 (P1)**: The final call-to-action section MUST display “Ensemble, sauvons des vies.” and registration and login actions.
  **Acceptance**: Registration leads to `/sign-up`; login leads to `/sign-in`.
- **FR-008 (P1)**: The footer MUST include the BloodLink logo, a short French description, internal HomePage navigation, sign-in and sign-up links, and copyright information.
  **Acceptance**: Footer links use only valid HomePage anchors, `/sign-in`, or `/sign-up`; no link targets an unimplemented page.
- **FR-009 (P1)**: The HomePage MUST provide Light Mode and Dark Mode using these exact design tokens:

  | Token | Light Mode | Dark Mode |
  | --- | --- | --- |
  | Primary | `#DC2626` | `#F87171` |
  | Secondary | `#991B1B` | `#DC2626` |
  | Background | `#F8FAFC` | `#0F172A` |
  | Surface | `#FFFFFF` | `#1E293B` |
  | Text | `#0F172A` | `#F1F5F9` |

  Typography MUST be Inter. The HomePage MUST remain visually consistent with the existing Clerk authentication interface without changing that interface's configuration. The selected theme MUST be retained after a refresh in the same browser.
  **Acceptance**: Each mode uses the corresponding listed values, the initial mode is Light Mode if no preference is saved, a selected mode is restored after refresh, and a visual review confirms a consistent BloodLink presentation across the HomePage and existing Clerk interface.
- **FR-010 (P1)**: All visible HomePage content MUST be in French. The page MUST NOT display fabricated statistics, testimonials, or medical claims.
  **Acceptance**: A content review finds French copy throughout the HomePage, no invented evidence or metrics, and no claim that BloodLink makes clinical decisions.
- **FR-011 (P1)**: The HomePage MUST adapt to mobile, tablet, and desktop and provide a responsive mobile navigation.
  **Acceptance**: At viewport widths of 320 px, 768 px, and 1280 px, all sections and primary actions remain available without horizontal page scrolling, clipping, or overlapping content.
- **FR-012 (P1)**: All HomePage controls and navigation MUST be usable by keyboard, visibly indicate focus, and provide accessible names. Text, controls, and their backgrounds MUST meet WCAG 2.1 AA contrast thresholds.
  **Acceptance**: Keyboard-only review can reach and activate every control; focus is visible; normal text has at least 4.5:1 contrast, large text at least 3:1, and essential control boundaries or states at least 3:1 against adjacent colors.
- **FR-013 (P1)**: HomePage navigation MUST be limited to in-page anchors, `/sign-in`, and `/sign-up`.
  **Acceptance**: A link audit finds no external destinations or routes to out-of-scope pages; every in-page link resolves to a section on `/`.

### Key Entities *(include if data involved)*

- **Visitor**: An unauthenticated person who views and navigates the public HomePage.
- **Theme preference**: The visitor's selected Light Mode or Dark Mode, retained for a subsequent visit in the same browser.
- **Activity mode**: Donor or requester activity available to the same USER account; these modes are not separate account types.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of unauthenticated test visits can load `/` and access the HomePage content without signing in.
- **SC-002**: 100% of HomePage authentication and activity registration actions lead to their specified `/sign-in` or `/sign-up` destinations, and 100% of in-page navigation links reach an existing HomePage section.
- **SC-003**: The required process has exactly three ordered steps; both activity modes and all six intended capabilities are present; no out-of-scope page links, fabricated statistics, testimonials, or medical claims appear.
- **SC-004**: In all theme checks, the specified color tokens and Inter typography are present, and the selected theme is restored after refresh in the same browser.
- **SC-005**: At 320 px, 768 px, and 1280 px viewport widths, all primary content and actions remain usable without horizontal page scrolling, clipping, or overlap.
- **SC-006**: 100% of interactive HomePage controls are operable by keyboard, have visible focus, and meet the specified WCAG 2.1 AA contrast thresholds.
- **SC-007**: At least 9 out of 10 representative visitors can identify BloodLink's purpose, explain the three process steps, and state that donor and requester activities use the same account after viewing the HomePage.

## Assumptions

- The HomePage is public and the Clerk sign-in and registration routes remain the existing destinations; this feature only links to them.
- Where no theme preference is available, Light Mode is the default. Theme retention is required for repeat visits in the same browser, not across devices or accounts.
- “All visible content” means content on the public HomePage; existing Clerk pages remain outside this feature and their configuration is unchanged.
- The illustration will be an approved, professional blood-donation image appropriate to the existing design system; no specific source asset is assumed.
- The six platform capabilities are intended product capabilities, not assurances that they are implemented or operational.
- Donation takes place through an authorized transfusion center. BloodLink does not make clinical decisions or replace that center's process.
- The supplied palette and Inter typography are the authoritative design requirements for this feature because the referenced UI/UX design file is absent from the repository.
- Success criteria are verified against the HomePage as user-visible outcomes; the usability target is a draft planning target and does not represent a public statistic.
