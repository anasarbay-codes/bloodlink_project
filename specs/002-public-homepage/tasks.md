---
description: "Implementation tasks for the BloodLink public HomePage"
---

# Tasks: BloodLink Public HomePage

**Input**: Design documents from `specs/002-public-homepage/`

**Prerequisites**: `spec.md` and the existing frontend baseline. `plan.md` is currently the unfilled Spec Kit template; these tasks use the requirements in `spec.md`, the implementation constraints supplied with the feature, and the verified repository structure. No backend, database, API, or data-model work is in scope.

**Tests**: Focused UI tests are included because the implementation request requires verification of navigation, themes, and existing authentication behavior.

**Organization**: Tasks are grouped by the six user stories in `spec.md`. Existing dependencies and test tooling are reused; no UI library is introduced.

## Phase 1: Setup

**Purpose**: Prepare the document metadata and the required Inter font using the existing frontend package manager.

- [x] T001 [P] Add `@fontsource-variable/inter` to `frontend/package.json` and update `frontend/package-lock.json` so Inter is available locally without a runtime font-host dependency.
- [x] T002 [P] Set the document language to French and the BloodLink page title in `frontend/index.html`.

---

## Phase 2: Foundational

**Purpose**: Establish the public HomePage entry point and shared visual tokens before implementing the user-story sections.

- [x] T003 Replace the starter Home component with a public HomePage component in `frontend/src/pages/HomePage.tsx` and render it from `/` in `frontend/src/App.tsx`; preserve the existing `/sign-in/*`, `/sign-up/*`, and `/account` routes, Clerk components, and redirect settings.
- [x] T004 Define scoped Light Mode and Dark Mode tokens, typography, and shared HomePage layout styles in `frontend/src/styles/theme.css` and `frontend/src/pages/HomePage.css`, then import these styles from `frontend/src/pages/HomePage.tsx`. Use Light Mode as the default and avoid changing Clerk configuration or unrelated global styles.

**Checkpoint**: `/` renders the HomePage shell; existing authentication and account routes remain declared and unchanged.

---

## Phase 3: User Story 1 - Discover BloodLink (Priority: P1)

**Goal**: Explain BloodLink's purpose in French and let visitors navigate to the introductory and “Pourquoi BloodLink” content.

**Independent Test**: Open `/` without authentication and verify the brand, hero message, donation illustration, French platform description, six intended capabilities, and working HomePage anchor targets.

### Tests for User Story 1

- [x] T005 [P] [US1] Add HomePage discovery and internal-anchor assertions in `frontend/src/test/HomePage.test.tsx`.

### Implementation for User Story 1

- [x] T006 [P] [US1] Create a professional, accessible blood-donation illustration as `frontend/src/assets/blood-donation.svg`; do not reuse the existing generic starter illustration as donation artwork.
- [x] T007 [P] [US1] Create a reusable BloodLink brand mark and wordmark in `frontend/src/components/common/Logo.tsx` using existing icon assets or a small inline vector.
- [x] T008 [US1] Build the HomePage navigation in `frontend/src/components/common/Navbar.tsx` with Accueil, Fonctionnement, and Pourquoi BloodLink links targeting `#home`, `#how-it-works`, and `#why-bloodlink`.
- [x] T009 [US1] Build the French hero with the required headline, concise platform description, donation illustration, and accessible text alternatives in `frontend/src/components/home/HeroSection.tsx`.
- [x] T010 [US1] Build the “Pourquoi BloodLink” section in `frontend/src/components/home/WhyBloodLinkSection.tsx` with all six intended capabilities, phrased without operational guarantees or clinical claims.
- [x] T011 [US1] Compose the Logo, navigation, hero, and “Pourquoi BloodLink” section in `frontend/src/pages/HomePage.tsx`, providing `home`, `how-it-works`, and `why-bloodlink` targets; leave the “Fonctionnement” target as a section placeholder for US3 to complete.

**Checkpoint**: The visitor can identify BloodLink and reach the implemented discovery content without signing in.

---

## Phase 4: User Story 2 - Access Sign In or Sign Up (Priority: P1)

**Goal**: Connect every HomePage authentication action to the existing Clerk routes while preserving the existing protected account flow.

**Independent Test**: Activate each login and registration action and verify the exact destination; verify existing Clerk route and redirect regression tests remain valid.

### Tests for User Story 2

- [x] T012 [P] [US2] Add navigation tests for `/sign-in` and `/sign-up` destinations from the navbar, hero, final call to action, and footer in `frontend/src/test/HomePageNavigation.test.tsx`.
- [x] T013 [P] [US2] Update the HomePage navigation portion of `frontend/src/test/AccountFlow.test.tsx` to stop relying on a HomePage `/account` link while retaining assertions for the existing `/account`, Clerk redirect, and session-protection behavior.

### Implementation for User Story 2

- [x] T014 [P] [US2] Add “Connexion” and “Inscription” links to the existing Clerk destinations in `frontend/src/components/common/Navbar.tsx`.
- [x] T015 [P] [US2] Link “Donner du sang” and “Demander du sang” hero actions to `/sign-up` in `frontend/src/components/home/HeroSection.tsx`.
- [x] T016 [P] [US2] Create the “Ensemble, sauvons des vies.” call-to-action section with `/sign-up` and `/sign-in` links in `frontend/src/components/home/CTASection.tsx`.
- [x] T017 [P] [US2] Create the French footer with the BloodLink logo, short description, internal anchors, `/sign-in`, `/sign-up`, and copyright in `frontend/src/components/common/Footer.tsx`.
- [x] T018 [US2] Compose the final call to action and footer in `frontend/src/pages/HomePage.tsx`; follow FR-013 by keeping `/account` out of HomePage navigation while leaving its route and Clerk behavior intact.

**Checkpoint**: All HomePage authentication actions use only the existing Clerk routes; the existing account route remains protected and unchanged.

---

## Phase 5: User Story 3 - Understand the Donation Process (Priority: P1)

**Goal**: Explain the three required steps and reinforce that donations take place through an authorized transfusion center.

**Independent Test**: Verify the three steps appear in the specified order and the copy does not suggest direct exchange or clinical approval.

- [x] T019 [P] [US3] Add assertions for the ordered three-step process and safe transfusion-center wording in `frontend/src/test/HomePageProcess.test.tsx`.
- [x] T020 [US3] Build the “Fonctionnement” section with the three required French steps in `frontend/src/components/home/HowItWorksSection.tsx`, using the `how-it-works` anchor target.
- [x] T021 [US3] Add `HowItWorksSection` to the page composition in `frontend/src/pages/HomePage.tsx` and verify the navbar's `#how-it-works` link resolves to it.

**Checkpoint**: Visitors can follow the process from account creation to participation through a transfusion center.

---

## Phase 6: User Story 4 - Choose a Preferred Activity (Priority: P2)

**Goal**: Present donor and requester activities as modes available to the same USER account.

**Independent Test**: Verify both exact card titles, their descriptions, the shared-account explanation, and each `/sign-up` action.

- [x] T022 [P] [US4] Add donor/requester card assertions, shared-account wording, and registration destinations in `frontend/src/test/HomePageActivities.test.tsx`.
- [x] T023 [US4] Build donor and requester activity cards with French descriptions and `/sign-up` actions in `frontend/src/components/home/UserModesSection.tsx`; state clearly that both modes use the same USER account.
- [x] T024 [US4] Add `UserModesSection` to the page composition in `frontend/src/pages/HomePage.tsx`.

**Checkpoint**: Visitors can compare both activities without being led to separate account types.

---

## Phase 7: User Story 5 - Change and Retain the Visual Theme (Priority: P2)

**Goal**: Let visitors switch between the required themes and restore their selection after refresh.

**Independent Test**: Verify default Light Mode, exact tokens in both modes, accessible toggle naming, and persisted selection after a reload in the same browser.

- [x] T025 [P] [US5] Add theme selection, default, accessible-toggle, and persistence assertions in `frontend/src/test/HomePageTheme.test.tsx`.
- [x] T026 [US5] Implement a typed theme hook that defaults to Light Mode and persists/restores the visitor's preference in `frontend/src/hooks/useTheme.ts`.
- [x] T027 [US5] Create an accessible Light/Dark Mode toggle component with an explicit current-mode label in `frontend/src/components/common/ThemeToggle.tsx`.
- [x] T028 [US5] Connect the theme hook and toggle to the HomePage and apply the selected theme attribute to its root element in `frontend/src/pages/HomePage.tsx` and `frontend/src/components/common/Navbar.tsx`.

**Checkpoint**: The HomePage uses the exact specified tokens and retains the visitor's selected mode after refresh.

---

## Phase 8: User Story 6 - Use the HomePage Across Devices (Priority: P2)

**Goal**: Make navigation and all HomePage content usable on mobile, tablet, desktop, and by keyboard.

**Independent Test**: Operate the menu and controls with a keyboard, then inspect the page at 320 px, 768 px, and 1280 px for clipping, overlap, and horizontal overflow.

- [x] T029 [P] [US6] Add mobile menu and keyboard-navigation assertions, including accessible expanded state and link activation, in `frontend/src/test/HomePageResponsive.test.tsx`.
- [x] T030 [US6] Implement the responsive mobile menu in `frontend/src/components/common/Navbar.tsx` with accessible expanded/collapsed state, visible focus, and menu closure after navigation.
- [x] T031 [US6] Complete responsive layouts, touch-friendly controls, WCAG AA contrast/focus states, and reduced-motion behavior in `frontend/src/pages/HomePage.css`.

**Checkpoint**: All required HomePage sections and controls remain usable at the specified viewport widths and with keyboard-only navigation.

---

## Phase 9: Polish & Cross-Cutting Validation

**Purpose**: Verify the complete HomePage against its acceptance criteria without changing backend or authentication configuration.

- [x] T032 Review every HomePage link, visible French string, capability claim, and section against `specs/002-public-homepage/spec.md`; confirm no external or out-of-scope page destinations.
- [x] T033 [P] Run the existing frontend test suite with `npm test` from `frontend/package.json` and fix regressions introduced by this feature.
- [x] T034 [P] Run the existing lint command with `npm run lint` from `frontend/package.json` and fix lint errors introduced by this feature.
- [x] T035 [P] Run the production TypeScript/Vite build with `npm run build` from `frontend/package.json` and fix build errors introduced by this feature.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: T001 and T002 have no prerequisites and can run in parallel.
- **Foundational (Phase 2)**: Depends on Setup; T003 establishes the public page route and T004 supplies its shared styles.
- **User Stories (Phases 3-8)**: Depend on the foundational shell. Story-specific tests should be written before their corresponding implementation tasks.
- **Polish (Phase 9)**: Depends on the desired user stories being complete.

### User Story Dependencies

- **US1 (P1)**: Can start after Phase 2; establishes the HomePage shell content and internal anchors.
- **US2 (P1)**: Depends on US1's navbar and hero components; preserve the `/account` route and existing Clerk redirects, but remove `/account` from HomePage navigation to comply with FR-013.
- **US3 (P1)**: Can build its process component after Phase 2; final page integration depends on the HomePage composition from US1.
- **US4 (P2)**: Can build its activity component after Phase 2; final page integration depends on the HomePage composition from US1.
- **US5 (P2)**: Depends on Phase 2 theme tokens and US1's navbar for integration.
- **US6 (P2)**: Depends on US1's navbar and the final navigation actions from US2.

### Parallel Opportunities

- T001 and T002 can run in parallel.
- In US1, T005, T006, and T007 touch separate test/asset/component files and can begin in parallel; component integration remains ordered by its imports.
- In US2, T012 and T013 are separate test files; T014-T017 can be developed in parallel after US1's shared components exist, then integrated by T018.
- In US3-US5, test files can be prepared independently from their section/hook components; changes to the shared `HomePage.tsx` composition must be serialized.
- T033-T035 are independent validation commands and can run in parallel after implementation.

### Parallel Example: User Story 2

```text
After US1 components are present:
Task: T012 route destination tests in frontend/src/test/HomePageNavigation.test.tsx
Task: T013 Clerk/account regression test update in frontend/src/test/AccountFlow.test.tsx
Task: T014 Navbar authentication links in frontend/src/components/common/Navbar.tsx
Task: T016 final CTA in frontend/src/components/home/CTASection.tsx
Task: T017 footer in frontend/src/components/common/Footer.tsx
Then integrate the page composition in T018.
```

## Implementation Strategy

### MVP First (User Story 1)

1. Complete Setup and Foundational phases.
2. Complete US1 and verify public discovery content and internal anchors.
3. Continue with the remaining P1 stories (US2 and US3) before treating the HomePage as complete.

### Incremental Delivery

1. Establish the public page shell and shared visual tokens.
2. Deliver discovery content, then authentication links and the donation process.
3. Add activity cards, theme persistence, and responsive/keyboard behavior.
4. Run all existing frontend tests, lint, and production build; review the final link and content scope.

## Notes

- User-facing HomePage content is French; component names and source identifiers remain English.
- Reuse React, TypeScript, React Router, Clerk, Tailwind CSS, lucide-react, Vitest, and Testing Library already declared in `frontend/package.json`.
- No backend APIs, database entities, custom authentication forms, or new routes are required.
- `specs/002-public-homepage/plan.md` remains the copied template; revisit these tasks if a completed plan makes different technical decisions.
