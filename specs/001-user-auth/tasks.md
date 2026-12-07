# Tasks: BloodLink — Authentification et gestion des utilisateurs

**Input**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contrat](contracts/users-api.md), [quickstart.md](quickstart.md).
**Branch**: work_yahya. **Date**: 2026-12-07.
**Prerequisites**: Implémentation autorisée. La validation finale utilise Clerk Development et une base MySQL de test dédiée.
**Tests**: Demandés explicitement ; écrire les tests de chaque parcours avant son implémentation,
constater leur échec attendu puis les faire passer. Les diagnostics de préparation ne sont pas des tests du lot.
**Organization**: Fondations communes, puis phases US1–US5 vérifiables avec fixtures indépendantes.
Les cases cochées désignent des tâches vérifiées. La recette Clerk/MySQL conserve ses propres jalons.

## Format: `[ID] [P?] [Story] Description`

[P] signifie tâche réalisable simultanément avec une tâche indiquée, après ses prérequis,
sur des fichiers distincts. Ce n'est jamais une permission d'ignorer les dépendances.
Tous les chemins sont relatifs à la racine ; les classes Java gardent com.blood.bloodlink.

## Phase 1: Setup (Shared Infrastructure)

But : lever les blocages de build sans changer les décisions D01–D08.

- [X] T001 Diagnostiquer le lanceur dans backend/mvnw.cmd et backend/.mvn/wrapper/maven-wrapper.properties, restaurer une exécution reproductible ou documenter le recours temporaire au Maven système dans specs/001-user-auth/research.md ; vérifier la résolution en ligne du POM sans downgrade non justifié (FR-020).
- [X] T002 [P] Restaurer frontend/node_modules par npm ci à partir de frontend/package-lock.json, vérifier frontend/package.json puis build/lint ; confirmer la résolution Leaflet/Clerk sans supprimer l'import dans frontend/src/index.css pour masquer le défaut ; noter le résultat dans specs/001-user-auth/quickstart.md (FR-020 ; parallèle T001).
- [X] T003 Après T001, adapter backend/pom.xml : Resource Server/JOSE, Flyway core/module MySQL et outils de test JWT/MySQL compatibles avec le BOM ; conserver versions résolubles, retirer seulement JJWT/driver PostgreSQL réellement inutilisés et vérifier compile/test-compile (D01, D08, FR-011).
- [X] T004 [P] Après T002, configurer Vitest/RTL et scripts dans frontend/package.json, frontend/package-lock.json, frontend/src/test/AccountFlow.test.tsx, préserver le rendu public existant ; parallèle T003 (FR-016, FR-020).

## Phase 2: Foundational (Blocking Prerequisites)

But : persistance, contrats et garde communs. Dépend de T001–T004.

- [X] T005 Configurer backend/src/main/resources/application.properties, backend/src/main/resources/application-dev.properties, backend/.env.example et frontend/.env.example selon quickstart.md ; variables sans secrets, ddl-auto=validate, suppression JWT local inutilisé, pas de root par défaut, pas de logs SQL privés, VITE_API_URL conservé ; ne pas toucher frontend/env (FR-018).
- [X] T006 Préparer backend/src/main/resources/db/migration/V1__create_users.sql sans écraser une table existante ; implémenter les contraintes canoniques data-model.md User.id, data-model.md User.clerkId, data-model.md User.displayName, data-model.md User.role, data-model.md User.activeMode, data-model.md User.accountStatus, data-model.md User.createdAt ; vérifier la migration sur MySQL 8 dédié (FR-004–005).
- [X] T007 Implémenter backend/src/main/java/com/blood/bloodlink/entity/User.java, repository/UserRepository.java et enums/Role.java, enums/UserMode.java, enums/AccountStatus.java ; appliquer explicitement data-model.md User.id, data-model.md User.clerkId, data-model.md User.displayName, data-model.md User.role, data-model.md User.activeMode, data-model.md User.accountStatus, data-model.md User.createdAt avec leurs contraintes, defaults et champs immuables ; aucun mot de passe/JWT (FR-004, FR-007, FR-018).
- [X] T008 Définir les DTO dans backend/src/main/java/com/blood/bloodlink/dto/OnboardingRequest.java, dto/ModeRequest.java et dto/UserResponse.java selon data-model.md User.activeMode et data-model.md User.displayName ; refuser corps/query inconnus, rôles/identités/statuts clients ; implémenter les erreurs du contrat dans exception/GlobalExceptionHandler.java et types frontend/src/types/user.ts (FR-013, FR-017).
- [X] T009 Implémenter backend/src/main/java/com/blood/bloodlink/security/LocalAccountGuard.java et l'accès repository nécessaire : rôle/statut relus par opération, exceptions compte absent bornées à /me et /onboarding, suspension et propriété depuis sub, aucun cache de permission ni rôle Clerk ; préparer les politiques USER/ADMIN sans mode de sécurité (FR-002, FR-006–007, FR-012, FR-015).
- [X] T010 Configurer backend/src/test/resources/application-test.properties et backend/src/test/java/com/blood/bloodlink/BloodlinkApplicationTests.java : base MySQL 8 locale dédiée, garde contre la base de développement, fixtures A/B/ADMIN/suspendu, aucune donnée réelle ; vérifier un démarrage de contexte avec migration (FR-020, socle SC-002/004).

Checkpoint : fondations terminées et contexte MySQL de test démarrable avant les parcours.

## Phase 3: User Story 1 - S'inscrire et se connecter (Priority: P1)

**Goal**: Identité Clerk réelle et refus des preuves invalides avant tout accès privé.
**Independent Test**: JWT signés de test + composants frontend simulés ; ensuite inscription,
vérification, connexion et récupération avec une instance Clerk de développement (SC-001).

- [X] T011 [P] [US1] Écrire backend/src/test/java/com/blood/bloodlink/security/ClerkJwtValidationTest.java avec JWT réellement signés et JWKS simulé : signature/algorithme, iss, aud, azp, exp/nbf absents ou invalides, sub/sid, sts pending, email booléen vrai/faux/absent/mal typé ; 401/403 selon contrat, aucune simple substitution jwt() pour la preuve cryptographique (FR-001, FR-011 ; parallèle T012).
- [X] T012 [P] [US1] Écrire frontend/src/test/AccountFlow.test.tsx et frontend/src/test/AccountApi.test.ts : chargement sans appel privé, composants Clerk, token récupéré par appel, refus de stockage manuel, retrait des interceptors StrictMode ; parallèle T011 (FR-001–002, FR-018).
- [X] T013 [US1] Implémenter backend/src/main/java/com/blood/bloodlink/security/ClerkJwtValidators.java, config/SecurityConfig.java et config/CorsConfig.java selon plan.md ; valider claims et JWT, REST Bearer stateless, CORS strict/OPTIONS, intégration LocalAccountGuard ; supprimer security/JwtService.java et security/JwtAuthenticationFilter.java seulement si sans référence ; faire passer T011 (FR-001–002, FR-011, FR-018).
- [X] T014 [US1] Intégrer ClerkProvider dans frontend/src/main.tsx et routes publiques dans frontend/src/App.tsx avec les composants Clerk déclarés dans frontend/src/App.tsx et frontend/src/auth/AuthBoundary.tsx ; inclure SignIn/SignUp/UserButton, chargement et écran de refus sans casser l'accueil (FR-001–002, FR-020).
- [X] T015 [US1] Relier frontend/src/api/axios.ts à frontend/src/auth/ApiAuthBridge.tsx : getToken par requête après chargement, interceptor désinscrit, aucun Bearer figé ni log ; préparer annulation/identité pour US5 et faire passer T012 (FR-011, FR-018).

Checkpoint : tester US1 avec endpoints de test privés si les routes US2 ne sont pas encore disponibles.

## Phase 4: User Story 2 - Configurer un compte unique (Priority: P1)

**Goal**: /me et onboarding idempotent avec choix initial et retour dans le bon espace.
**Independent Test**: Identité sans ligne puis fixtures existantes, 10 répétitions et 2 appels
simultanés MySQL ; vérifier un seul compte, y compris modes concurrents distincts (SC-002).

- [X] T016 [P] [US2] Écrire backend/src/test/java/com/blood/bloodlink/BloodlinkApplicationTests.java : 404 /me distinct d'une panne, 201 puis 200, 10 répétitions, deux transactions réellement concurrentes, mode du créateur conservé, ADMIN/suspendu/champs privilégiés/modes invalides sans effet ; parallèle T017 (FR-003–006, FR-013, SC-002).
- [X] T017 [P] [US2] Écrire frontend/src/test/AccountFlow.test.tsx : seul 404 PROFILE_NOT_FOUND ouvre le choix, 401/403/503/réseau distincts, double clic, navigation après confirmation, compte existant direct ; parallèle T016 (FR-003, FR-006, FR-017).
- [X] T018 [US2] Implémenter /me et onboarding dans backend/src/main/java/com/blood/bloodlink/service/UserService.java et controller/UserController.java ; insertion puis relecture hors transaction perdante sur unique clerkId, aucun upsert d'état existant ; appliquer data-model.md User.clerkId, data-model.md User.displayName, data-model.md User.role, data-model.md User.activeMode, data-model.md User.accountStatus, data-model.md User.createdAt ; vérifier T016 (FR-003–006).
- [X] T019 [US2] Implémenter frontend/src/auth/AuthBoundary.tsx, frontend/src/pages/AccountSpace.tsx (composants OnboardingPage et AccountSpace) ; intégrer frontend/src/App.tsx et le cache Query par identité, préremplissage nom Clerk facultatif, routage USER/ADMIN, absence profil donneur non bloquante pour l'espace ; faire passer T017 (FR-003–006, FR-017, SC-006).

## Phase 5: User Story 3 - Switch sans perte (Priority: P1)

**Goal**: Mode durable, navigation confirmée et conservation du compte.
**Independent Test**: USER préconfiguré en base ; 10 allers-retours, nouvelle lecture/session,
mode invalide, suspension concurrente, perte de réponse et aucun autre champ modifié (SC-003).

- [X] T020 [P] [US3] Écrire backend/src/test/java/com/blood/bloodlink/BloodlinkApplicationTests.java : 10 allers-retours, persistance, même mode, refus absent/ADMIN/suspendu, écritures concurrentes sans écrasement rôle/statut/createdAt, mise à jour du seul mode ; parallèle T021 (FR-007–010, SC-003).
- [X] T021 [P] [US3] Écrire frontend/src/test/AccountFlow.test.tsx : navigation après succès, maintien sur refus, timeout suivi relecture, refresh/reconnexion et invitation profil donneur ; parallèle T020 (FR-008–010, FR-017).
- [X] T022 [US3] Implémenter PATCH mode dans backend/src/main/java/com/blood/bloodlink/service/UserService.java, repository/UserRepository.java et controller/UserController.java ; appliquer data-model.md User.activeMode avec écriture atomique conditionnée USER/ACTIVE, préserver tous les autres champs ; faire passer T020 (FR-007–010, FR-015).
- [X] T023 [US3] Ajouter le switch dans frontend/src/pages/AccountSpace.tsx et frontend/src/auth/AuthBoundary.tsx, réconcilier frontend/src/App.tsx après succès ou relecture ; faire passer T021, sans nouvelle connexion/session ni suppression d'état métier (FR-008–010, SC-006).

## Phase 6: User Story 4 - Protéger comptes et privilèges (Priority: P1)

**Goal**: Frontières USER/ADMIN, propriété, suspension et premier ADMIN contrôlé.
**Independent Test**: A/B/ADMIN/suspendu et probes uniquement de test ; commande opérateur
sur compte actif existant, répétée puis exécutée sur cible absente/suspendue (SC-004, SC-007).

- [X] T024 [P] [US4] Écrire backend/src/test/java/com/bloodlinktest/security/AuthorizationIntegrationTest.java avec contrôleurs intégrés au test : USER refusé admin, ADMIN refusé opérations USER, A refusé ressource B, identité/rôle forgés, accès avant onboarding, suspension USER/ADMIN et panne base ; aucune probe dans src/main ; parallèle T025 (FR-002, FR-007, FR-012–013, FR-015, SC-004).
- [X] T025 [P] [US4] Écrire backend/src/test/java/com/blood/bloodlink/ops/AdminProvisioningCommandTest.java : désactivé par défaut, non web, cible active existante unique, répétition sans création ni modification mode, échec absent/suspendu et trace sans secret ; parallèle T024 (FR-014, SC-007).
- [X] T026 [US4] Finaliser les contrôles et refus dans backend/src/main/java/com/blood/bloodlink/security/LocalAccountGuard.java, config/SecurityConfig.java et exception/GlobalExceptionHandler.java à partir de T024 ; contrôle local à chaque opération, réponse minimale suspension et aucune confiance dans metadata Clerk/client (FR-002, FR-006–007, FR-012–013, FR-015, FR-017).
- [X] T027 [US4] Implémenter backend/src/main/java/com/blood/bloodlink/ops/AdminProvisioningCommand.java et son activation non web explicite/désactivée par défaut ; conditionner config/SecurityConfig.java au contexte servlet, refuser bootstrap activé en contexte web et tester les deux modes ; modifier uniquement le champ User.role selon sa définition dans data-model.md et préserver les autres champs ; faire passer T025, aucune promotion HTTP (FR-014, SC-007).
- [X] T028 [US4] Compléter l'espace ADMIN minimal et le blocage dans frontend/src/pages/AccountSpace.tsx et frontend/src/auth/AuthBoundary.tsx ; aucun switch ADMIN ni formulaire de promotion, aucun CRUD de modération ajouté ; tester avec frontend/src/test/AccountFlow.test.tsx (FR-006–007, FR-012, FR-015).
- [X] T029 [US4] Vérifier et préciser dans specs/001-user-auth/quickstart.md la procédure opérateur, suspension locale, rapprochement Clerk et conservation des historiques ; expliciter expiration hors ligne sans promettre révocation instantanée, sans webhook obligatoire (FR-014, FR-019).

## Phase 7: User Story 5 - Déconnexion et isolation (Priority: P2)

**Goal**: Aucune donnée du compte précédent dans la prochaine session.
**Independent Test**: Scénario A→déconnexion→B, réponse A retardée, retour arrière et expiration,
y compris UserButton et démontage StrictMode (SC-005).

- [X] T030 [US5] Écrire frontend/src/test/AccountFlow.test.tsx : cache/requêtes/état privés, réponse tardive A, signOut, expiration et userId changé, fermeture des connexions existantes simulées et retour arrière sans données A (FR-016, SC-005).
- [X] T031 [US5] Implémenter frontend/src/auth/AuthBoundary.tsx et lier frontend/src/auth/ApiAuthBridge.tsx et frontend/src/auth/AuthBoundary.tsx : masquage immédiat, annulation, purge par identité, rejet réponses obsolètes, aucune nouvelle connexion temps réel ; faire passer T030 (FR-016).
- [X] T032 [US5] Intégrer le nettoyage UserButton/signOut et expiration dans frontend/src/main.tsx, frontend/src/App.tsx et frontend/src/auth/AuthBoundary.tsx ; vérifier navigation publique et refus d'accès privé après déconnexion sans casser l'accueil (FR-016, FR-020, SC-005).

## Phase 8: Polish & Cross-Cutting Concerns

But : preuves de recette complètes, après US1–US5.

- [X] T033 Compléter backend/src/test/java/com/blood/bloodlink/security/ClerkJwtValidationTest.java avec rotation de clé JWKS et refus de changement d'algorithme, puis vérifier l'ensemble des cas de token signés ; résultat consigné dans specs/001-user-auth/quickstart.md (FR-011, SC-004).
- [X] T034 Exécuter backend/mvnw.cmd clean verify avec les fixtures MySQL dédiées, migrations et tests de sécurité/concurrence, plus backend/src/test/java/com/blood/bloodlink/BloodlinkApplicationTests.java adapté au profil test ; consigner versions/résultats et absence de base réelle dans specs/001-user-auth/quickstart.md (FR-020, SC-002–004, SC-007).
- [X] T035 [P] Exécuter build/lint/tests frontend via frontend/package.json, corriger les régressions de chargement/cache/navigation et consigner dans specs/001-user-auth/quickstart.md après les travaux backend de documentation pour éviter collision ; exécution parallèle T034, écriture du compte rendu ensuite (FR-016, FR-020, SC-005).
- [X] T036 Réaliser en binôme la recette Clerk/MySQL complète de specs/001-user-auth/quickstart.md : inscription/email/récupération, deux comptes, onboarding, switch/reconnexion, suspension, ADMIN et déconnexion ; démontrer SC-001 à SC-007, consigner les limites et résultats réels (FR-001, FR-019–020).
- [X] T037 Mettre à jour README.md et docs/guides/README.md avec installation et procédure validées ; vérifier backend/.env.example, frontend/.env.example et diff Git pour absence de secrets/JWT, tracer les écarts corrigés dans specs/001-user-auth/research.md ; aucune modification main/push/merge (FR-018–020).

## Dependencies & Execution Order

- T001 || T002, puis T003 || T004 après leurs prérequis respectifs ; phase 2 après les quatre.
- Fondations : T005 → T006 → T007 → T008 → T009 → T010 ; le schéma et les DTO sont stabilisés avant UI/API.
- US1 : T011 || T012, puis T013 → T014 → T015. Contrôle local déjà fourni par T009.
- US2 : T016 || T017, puis T018 → T019 ; dépend fondations et US1 pour l'intégration réelle.
- US3 : T020 || T021, puis T022 → T023 ; dépend US2. Tests indépendants avec compte préconfiguré.
- US4 : T024 || T025, puis T026 → T027 → T028 → T029 ; dépend fondations/US1,
  intégration après US2 et US3. Ne pas éditer LocalAccountGuard/Config en même temps que US1.
- US5 : T030 → T031 → T032 ; dépend US1/US2. Intégrer après US3/US4 pour éviter conflits App/AuthBoundary.
- T033 après US1 ; validation finale T034 || T035 après toutes les histoires puis T036 → T037.

## Parallel Examples (binôme)

| Parcours | Travail A | Travail B | Précondition |
| --- | --- | --- | --- |
| Setup | T001 puis T003 backend | T002 puis T004 frontend | Validation d'implémentation |
| US1 | T011 tests JWT | T012 tests Auth/API | Fondations |
| US2 | T016 concurrence MySQL | T017 erreurs onboarding UI | US1 |
| US3 | T020 mode persistant | T021 switch UI | US2 |
| US4 | T024 autorisations | T025 commande opérateur | Contrats/fondations stables |
| US5 | T030 puis T031 nettoyage | Préparer comptes et déroulé T036 sans éditer fichiers communs | US1/US2 ; intégration après US3/US4 |
| Recette | T034 backend | T035 frontend | Tous parcours terminés |

Les implémentations backend/UI peuvent se répartir ensuite entre les deux membres, mais seuls
les créneaux sans dépendance ni fichier partagé sont marqués [P]. Pas de parallélisme fictif App.tsx/UserService.java.

## Implementation Strategy

1. Lever les blocages de build et préparer Clerk/MySQL avant d'ajouter le parcours.
2. Livrer US1 puis US2 comme premier incrément démontrable, sans ouvrir de métier non protégé.
3. Ajouter US3, vérifier US4, puis US5 ; US4/US5 sont obligatoires avant recette, malgré le jalon intermédiaire.
4. Cible indicative : 7 décembre préparation/contrats ; 8 fondations et identité ; 9 onboarding/switch ;
   10 droits/isolation ; 11 recette/corrections. Il s'agit d'un ordre de travail, pas d'une garantie.
5. Ne pas ajouter Google/MFA/téléphone/webhooks, modération complète ou fonctionnalités métier V2 à ce lot.
6. Les cases ouvertes signalent les preuves restantes ou les vérifications partielles.

## Traçabilité de couverture (revue des documents)

Chaque ligne signifie travail planifié, jamais test réussi. Les SC de ce lot sont tous des
critères de recette testables, sans indicateur commercial après lancement.

| Requirement Key | Has Task? | Task IDs | Notes |
| --- | --- | --- | --- |
| FR-001 | Oui | T011, T013, T014, T036 | Email, connexion, récupération |
| FR-002 | Oui | T009, T012, T013, T024, T026 | Accès privé et propriété |
| FR-003 | Oui | T016, T017, T018, T019 | Absence distincte d'une panne |
| FR-004 | Oui | T006, T007, T016, T018 | Compte initial unique |
| FR-005 | Oui | T006, T016, T018 | Idempotence concurrente |
| FR-006 | Oui | T009, T018, T019, T026, T028 | Retour USER/ADMIN/blocage |
| FR-007 | Oui | T007, T009, T020, T022, T024, T026, T028 | Rôle distinct du mode |
| FR-008 | Oui | T020, T021, T022, T023 | Switch sans reconnexion |
| FR-009 | Oui | T020, T021, T022, T023 | Persistance et erreur réseau |
| FR-010 | Oui | T020, T021, T022, T023 | Mise à jour du seul mode |
| FR-011 | Oui | T003, T011, T013, T015, T033 | Preuves réellement signées |
| FR-012 | Oui | T009, T024, T026, T028 | Droits locaux par opération |
| FR-013 | Oui | T008, T016, T024, T026 | Champs privilégiés refusés |
| FR-014 | Oui | T025, T027, T029 | Premier ADMIN opérateur |
| FR-015 | Oui | T009, T020, T022, T024, T026, T028 | Suspension USER et ADMIN |
| FR-016 | Oui | T004, T030, T031, T032, T035 | Nettoyage et réponse tardive |
| FR-017 | Oui | T008, T017, T019, T021, T026 | Erreurs distinctes |
| FR-018 | Oui | T005, T007, T012, T013, T015, T037 | Secrets et stockage |
| FR-019 | Oui | T029, T036, T037 | Limites cycle de vie |
| FR-020 | Oui | T001, T002, T004, T010, T014, T032, T034, T035, T036, T037 | Non-régression et preuves |
| SC-001 | Oui | T011, T014, T036 | Parcours Clerk réel |
| SC-002 | Oui | T010, T016, T018, T034, T036 | 10 répétitions + concurrence |
| SC-003 | Oui | T020, T022, T023, T034, T036 | 10 allers-retours |
| SC-004 | Oui | T011, T024, T026, T033, T034, T036 | Refus de sécurité |
| SC-005 | Oui | T030, T031, T032, T035, T036 | Isolation A/B |
| SC-006 | Oui | T019, T023, T036 | Recette des deux membres |
| SC-007 | Oui | T025, T027, T034, T036 | Promotion répétable |

| Field | Canonical Location | Implementing Tasks | Coverage / Consistency |
| --- | --- | --- | --- |
| User.id | data-model.md, section User | T006, T007 | Citations explicites ; aucune contrainte contradictoire |
| User.clerkId | data-model.md, section User | T006, T007, T018 | Identité unique et immuable |
| User.displayName | data-model.md, section User | T006, T007, T008, T018 | Présentation et repli définis |
| User.role | data-model.md, section User | T006, T007, T018, T027 | Promotion opérateur seule |
| User.activeMode | data-model.md, section User | T006, T007, T008, T018, T022 | Seule modification switch |
| User.accountStatus | data-model.md, section User | T006, T007, T018 | Aucune auto-réactivation |
| User.createdAt | data-model.md, section User | T006, T007, T018 | UTC et immuable |

## Validation finale du 7 décembre 2026 sur work_yahya

- T016 et T020 : MySQL 8.0.44, exclusivement bloodlink_auth_test. Flyway V1 validée.
  Contrat HTTP réel via MockMvc et service réel : 404 avant onboarding, 201 à la création,
  200 à la répétition, 400 pour les champs et modes invalides. Course d’onboarding, dix
  répétitions, changements de mode simultanés, rôle, statut et date de création conservés.
- T021 : attente de la confirmation, relecture après réponse perdue, maintien de l’espace
  en cas de panne et masquage en cas de suspension. Persistance après reconnexion confirmée
  lors de la recette du mainteneur.
- T024 : frontières USER/ADMIN, propriété, suspensions et 503 sur panne de connexion ou de
  transaction simulée. Le service MySQL local est resté disponible pour les tests réels.
- T030 et T032 : retour arrière dans le routeur, expiration, annulation du client précédent
  et absence de données de A dans la session B.
- T036 : le mainteneur confirme la récupération du mot de passe Clerk, la conservation
  du compte local et du mode, le retour arrière après déconnexion, l’isolation des comptes
  et la démonstration de l’onboarding et du switch. L’inscription, la connexion et la
  promotion ADMIN avaient déjà été confirmées. Voir [la recette manuelle](quickstart.md#recette-manuelle-confirmée).
- Clôture : 37 tâches terminées sur 37.
