# Tâches — Fondation commune BloodLink

Tâches futures, soumises à validation explicite. Chaque ligne donne le responsable et les prérequis. [P] indique une tâche parallélisable après satisfaction de ses prérequis. Les chemins sont relatifs au dépôt.

## Phase 1 — Validation et base applicative · P0

- [ ] T001 — **Yahya**, revue par Anas · Prérequis aucun. Consigner C01 à C07, T01 et G01 déjà validées dans `specs/003-fondation-metier/research.md`. Vérifier le contrat et le modèle révisés puis partager les documents communs avec Anas.
- [ ] T002 — **Anas**, revue par Yahya · Prérequis T001 et autorisation Git. Vérifier les têtes distantes et confirmer la base (G01). Préparer le delta ciblé UI selon `plan.md` et conserver les fichiers personnels dans work_yahya. Rejouer accueil, thème, connexion et onboarding (R01).

## Phase 2 — Fondation commune · P0

- [ ] T003 [P] — **Yahya** · Prérequis T001, T002. Définir les sept enums métier dans `backend/src/main/java/com/blood/bloodlink/enums/`, les DTO partagés pagination/erreur côté backend et les types et fixtures dans `frontend/src/types/` et `frontend/src/test/`. Raccord transversal des erreurs en préservant le lot identité. Vérifier les noms et exemples du contrat (R07).
- [ ] T004 [P] — **Yahya** · Prérequis T001, T002. Étendre `frontend/src/api/axios.ts` et le raccord `frontend/src/auth/` avec méthodes métier, jeton par appel, annulation et refus homogènes. Tester non-régression comptes, isolation et réponses tardives (R01).
- [ ] T005 [P] — **Anas** · Prérequis T002. Préparer le shell, la navigation et le thème sous `frontend/src/layouts/`, `frontend/src/routes/` et `frontend/src/pages/AccountSpace.tsx`. Revoir avec Yahya le manifeste de routes, intégrer le raccord session après T004 et tester accès direct, responsive et clavier.
- [ ] T006 [P] [US1] — **Anas** · Prérequis T003. Préparer V2 sous `backend/src/main/resources/db/migration/` avec PK partagée, FK, drapeaux et index.
- [X] T007 [P] [US2] — **Yahya** · Prérequis T003. Préparer V3 sous `backend/src/main/resources/db/migration/` avec FK, statut, consentement et index.
- [X] T008 [US3] — **Yahya** · Prérequis T007. Préparer V4 sous `backend/src/main/resources/db/migration/` avec liens, CHECK et clé de déduplication validée. Inclure tests MySQL d’intégrité avec et sans annonce.
- [ ] T009 [P] [US4] — **Anas** · Prérequis T003. Préparer V5 sous `backend/src/main/resources/db/migration/` avec relation auteur, type et statut.
- [ ] T010 — **Yahya**, vérification par Anas · Prérequis T004 à T009. Assembler la PR de fondation selon `plan.md` et vérifier dans l’environnement de recette la séquence V1–V5 sur base vierge et une mise à niveau depuis V1, y compris les comptes existants (R08).

## Phase 3 — US1 · Profil et annuaire · P0

- [ ] T011 [P] [US1] — **Anas** · Prérequis T003, T006 pour développement, T010 pour intégration. Ajouter modèle, dépôt, service, contrôleur et DTO donneur sous `backend/src/main/java/com/blood/bloodlink/`. Implémenter unicité, publication volontaire, propriété, drapeaux indépendants, vues filtrées et protection des contacts.
- [ ] T012 [P] [US1] — **Anas** · Prérequis T003. Développer Mon profil donneur sur fixtures. Raccorder la navigation après T005, le client après T004 et l’API après T011.
- [ ] T031 [P] [US1] — **Yahya** · Prérequis T003. Développer l’annuaire REQUESTER sur fixtures du contrat donneur. Raccorder la navigation après T005, le client après T004 et l’API après T011.
- [ ] T013 [US1] — **Yahya** · Prérequis T010 à T012 et T031. Revue croisée R02, dont créations concurrentes, détail masqué, modification contre masquage et conservation après switch.

## Phase 4 — US2 · Annonces · P0

- [ ] T014 [P] [US2] — **Yahya** · Prérequis T003, T007 pour développement, T010 pour intégration. Ajouter modèle, dépôt, service, contrôleur et DTO annonce sous `backend/src/main/java/com/blood/bloodlink/`. Garantir publication immédiate, centre facultatif, visibilité, propriété, consentement et transitions. Lier la clôture à T017 avant livraison.
- [ ] T015 [P] [US2] — **Yahya** · Prérequis T003. Développer création et Mes annonces REQUESTER avec fixtures, formulaires complets, édition et historique. Raccorder le client après T004, la navigation après T005 et l’API après T014.
- [ ] T032 [P] [US2] — **Anas** · Prérequis T003. Développer consultation, filtres et détail des demandes DONOR à partir du contrat, avec fixtures. Raccorder client, navigation et API après T004, T005 et T014.
- [ ] T016 [US2] — **Anas** · Prérequis T010, T014, T015 et T032. Revue croisée R03, accès tiers et affichage des projections avec et sans consentement.

## Phase 5 — US3 · Interactions · P0

- [ ] T017 [US3] — **Yahya** · Prérequis T008, T010, T011, T014. Ajouter services, dépôt, contrôleur et projections d’interaction sous `backend/src/main/java/com/blood/bloodlink/`. Implémenter les deux types, les listes, l’autorité sur chaque transition, les tests de doublon et l’annulation atomique des PENDING à la fermeture. Vérifier R04 et R05 avec MySQL.
- [ ] T018 [P] [US3] — **Yahya** · Prérequis T003. Ajouter les listes reçues/envoyées et actions privées dans `frontend/src/pages/` et composants requester. Tester SOLICITATION et transitions sur mocks, raccorder après T004, T005 et T017.
- [ ] T019 [P] [US3] — **Anas** · Prérequis T003. Développer Mes interactions DONOR et l’action OFFER sur fixtures du contrat. Raccorder l’action à sa consultation des demandes T032 et intégrer client, navigation et API après T004, T005 et T017.
- [ ] T020 [US3] — **Anas**, avec Yahya · Prérequis T017 à T019. Rejouer R04 et R05, vérifier absence de réservation, règles lors de suspension/masquage et transition concurrente.

## Phase 6 — US4 · Signalements et modération · P0

- [ ] T021 [US4] — **Anas** · Prérequis T009 à T011, T014. Créer les composants serveur report/admin sous `backend/src/main/java/com/blood/bloodlink/`. Réutiliser la garde ADMIN. Ajouter la vue minimale des cibles signalées. Vérifier cible polymorphe, statuts des rapports et écritures ciblées de visibilité et accountStatus.
- [ ] T022 [P] [US4] — **Anas** · Prérequis T003. Préparer le signalement et la file ADMIN sous `frontend/src/pages/` et leurs composants. Raccorder client, navigation et réponses de modération après T004, T005 et T021.
- [ ] T023 [US4] — **Yahya** · Prérequis T020 à T022. Revue croisée R06, dont absence de privilège ADMIN pour USER, suspension en cours de session et réactivation sans réécriture des données des modules.

## Phase 7 — Dashboards, partage et recette · P0

- [x] T028 [P] — **Yahya** · Prérequis T003. Dashboard REQUESTER sur fixtures, raccourcis vers annuaire, création, annonces et interactions. Réutiliser les API de listes, raccorder client et navigation après T004 et T005.
- [ ] T029 [P] — **Anas** · Prérequis T003. Dashboard DONOR sur fixtures, raccourcis vers demandes, profil et interactions. Réutiliser les API existantes, raccorder client et navigation après T004 et T005.
- [ ] T030 — **Yahya**, interface DONOR et revue par Anas · Prérequis T008 pour le stockage et T017 pour l’intégration API. Inclure le stockage validé dans T008 avant application de V4. Tester absence de divulgation automatique, consentement, retrait, isolation et suspension. Après application de V4, toute évolution de schéma passe par une migration additive.

- [ ] T024 — **Yahya**, avec Anas · Prérequis T013, T016, T020, T023 et T028 à T030. Exécuter R01 et R07 sur les deux modules et rôles, vérifier règles de non-divulgation, DTO/TypeScript/mocks/enums, commandes et tests croisés de `quickstart.md`. Vérifier R08 sur les PR finales et consigner les résultats. Revue des diffs ciblés avant intégration.

## Phase 8 — US5 · Compléments · P1

- [ ] T025 [US5] — **Yahya**, revue par Anas · Prérequis T024. Mettre en œuvre le report acté par C07 et préparer modèle, contrats et recette P1 sous `specs/` avant les extensions.
- [ ] T026 [P] [US5] — **Anas**, interface annonces revue par Yahya · Prérequis T025. Ajouter le filtrage par rayon en annuaire et coordonner sa réutilisation dans les annonces, la migration additive de positions et les tests confidentialité/bornes.
- [ ] T027 [P] [US5] — **Yahya** · Prérequis T025 et lot V6 autorisé. Préparer V6 et notifications internes et d’interaction. Raccorder le ciblage après T026. Vérifier isolation et lecture. Les deux développeurs exécutent R09.

## Dépendances et ordre d’intégration

T001 puis T002 conditionnent la base commune. Les migrations V2, V3 et V5 peuvent être préparées en parallèle. La PR fondation applique V2–V5 dans leur ordre numérique avant les PR de modules livrées. Dès T003, les mocks communs débloquent les deux espaces et dashboards sans attendre les écrans de l’autre développeur. Les IDs de tâches sont stables. Les prérequis indiqués déterminent l’ordre. La clôture d’annonce attend l’intégration atomique de T017 pour la recette finale commune. P1 attend la recette P0.

## Couverture

| Exigence | Tâches |
| --- | --- |
| FR-01, SC-01 | T002, T004, T005, T013, T024 |
| FR-02, FR-03 | T006, T011, T012, T013 |
| FR-04, FR-05 | T007, T014, T015, T016, T032 |
| FR-06, SC-02 | T011, T013, T014, T016, T024, T030, T031 |
| FR-07, FR-08 | T017, T018, T019, T020 |
| FR-09, SC-03 | T008, T014, T017, T020, T023 |
| FR-10 | T009, T021, T022, T023 |
| FR-11 | T014, T015, T016, T020 |
| FR-12, SC-04 | T003, T004, T010, T013, T016, T024 |
| FR-13, FR-14, SC-05 | T025, T026, T027 |
