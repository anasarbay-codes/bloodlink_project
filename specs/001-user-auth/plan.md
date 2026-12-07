# Implementation Plan: BloodLink — Authentification et gestion des utilisateurs

**Branch**: `work_yahya` | **Date**: 2026-12-07 | **Spec**: [spec.md](spec.md)

**Input**: `specs/001-user-auth/spec.md`, décisions D01–D08 validées.
Statut : conception technique prête à revue ; implémentation non autorisée à ce stade.

## Summary

Conserver le monolithe React/Spring Boot et les trois routes utilisateurs de l'architecture.
Clerk gère inscription, email, mot de passe, session et récupération ; Spring Resource Server
vérifie le jeton et rattache son sub à un unique compte MySQL. La base contrôle USER/ADMIN,
ACTIVE/SUSPENDED et le mode persistant. L'onboarding ne crée le compte qu'au choix initial.
Un switch ne met à jour que active_mode. ADMIN reste séparé des opérations métier USER.

## Technical Context

**Language/Version**: Java 17 cible du POM, JDK local 21 ; TypeScript 6 / React 19 existants.
**Primary Dependencies**: Spring Boot 4.2.0 déclaré ; Security Resource Server + JOSE à ajouter,
JPA, validation, MySQL Connector/J ; @clerk/react, React Router, Axios, TanStack Query existants.
Flyway core + module MySQL à ajouter sous gestion de versions du BOM compatible.
Conserver les versions tant qu'aucune incompatibilité réelle n'est établie ; voir [research.md](research.md).
**Storage**: MySQL 8, InnoDB, users uniquement dans ce lot ; migration Flyway versionnée,
`ddl-auto=validate` à la future implémentation, aucune migration créée pendant cette planification.
**Testing**: JUnit/Spring Security, vrais JWT de test avec JWKS simulé, MySQL 8 dédié via
Testcontainers si Docker est disponible ou base d'intégration explicitement dédiée sinon ;
Vitest/React Testing Library pour les états sensibles, recette Clerk réelle documentée.
**Target Platform**: Windows en développement ; navigateur moderne, API HTTP locale puis HTTPS.
**Project Type**: Application web frontend + backend, aucun service supplémentaire.
**Performance Goals**: Pas de benchmark ajouté ; respecter SC-002 (répétitions/concurrence),
SC-003 (10 allers-retours), SC-006 (une validation par choix) avant optimisation.
**Constraints**: Binôme, livraison 2026-12-11 inclus, pas de secrets Git/logs/client,
pas de JWT manuel localStorage, pas de mot de passe/JWT MySQL, rôles locaux, suspension immédiate
à l'opération suivante, pas de webhook ni Clerk Backend API obligatoire.
**Scale/Scope**: 5 parcours, 3 routes applicatives, 1 table, 2 rôles, 2 modes ; aucun domaine médical.

## Constitution Check

| Principe | Avant recherche | Après conception | Preuve |
| --- | --- | --- | --- |
| I. MVP simple | PASS | PASS | Trois routes, un monolithe, options différées |
| II. Identité/droits | PASS | PASS | JWT strict + rôle/statut base, contrôle propriété |
| III. Intégrité | PASS | PASS | Unique clerk_id, création seule, switch ciblé |
| IV. Confidentialité | PASS | PASS | Aucun secret frontend ; nettoyage et CORS borné |
| V. Preuves essentielles | PASS | PASS | Matrice de tests et diagnostics honnêtement limités |

Constitution initialisée en v1.0.0 avec les règles déjà autorisées, sans politique supplémentaire.
Ces PASS concernent le design, pas un résultat d'exécution applicative.

## Project Structure

### Documentation (this feature)

```text
specs/001-user-auth/
  spec.md
  plan.md
  research.md
  data-model.md
  contracts/users-api.md
  quickstart.md
  tasks.md
```

### Source Code (repository root)

Chemins cibles pour l'implémentation future, non créés ici :

```text
backend/pom.xml
backend/.env.example
backend/src/main/resources/application*.properties
backend/src/main/resources/db/migration/V1__create_users.sql
backend/src/main/java/com/blood/bloodlink/
  config/{SecurityConfig,CorsConfig}.java
  security/{ClerkJwtValidators,LocalAccountGuard}.java
  enums/{Role,UserMode,AccountStatus}.java
  entity/User.java
  repository/UserRepository.java
  service/UserService.java
  controller/UserController.java
  dto/{UserResponse,OnboardingRequest,ModeRequest}.java
  exception/GlobalExceptionHandler.java
  ops/AdminProvisioningCommand.java
backend/src/test/java/com/blood/bloodlink/{security,service,integration,ops}/
backend/src/test/resources/application-test.properties
frontend/{package.json,package-lock.json,.env.example}
frontend/src/{main.tsx,App.tsx,api/axios.ts}
frontend/src/auth/{AuthBoundary,ApiAuthBridge,SessionCleanup}.tsx
frontend/src/hooks/useMe.ts
frontend/src/pages/{SignInPage,SignUpPage,OnboardingPage,AccountSpace}.tsx
frontend/src/types/user.ts
frontend/src/test/
```

**Structure Decision**: Réutiliser com.blood.bloodlink et les dossiers actuels. Ne pas ajouter
microservices, CQRS, stores redondants ou client HTTP concurrent d'Axios. Les classes JWT vides
ne seront pas transformées en générateurs locaux ; les supprimer si aucune référence réelle.

## Phase 0 — décisions issues de la recherche

Voir [research.md](research.md) : conserver le BOM 4.2.0 sous réserve de résolution réelle,
configurer aud et email_verified dans le jeton de session standard, azp strict pour la SPA,
prénom/nom gérés par Clerk et displayName purement de présentation. Le diagnostic Maven
est bloqué par la résolution/cache réseau, pas par une incompatibilité Java démontrée.

## Phase 1 — conception détaillée

### Identité et sécurité

Configurer issuer exact + JWKS public de l'instance via NimbusJwtDecoder ; pas de secret Clerk.
Fixer l'algorithme asymétrique attendu à partir de l'instance (RS256 pour la configuration prévue),
refuser tout autre algorithme. Valider signature, iss, exp/nbf présents et temporellement valides
(tolérance d'horloge maximale 60 s documentée), sub/sid non vides, aud contenant bloodlink-api,
azp présent appartenant à la liste exacte d'origines autorisées. Refuser sts=pending si présent.
Le claim signé email_verified doit être le booléen true ; absence/false/type incorrect => 403.
Aucun claim de rôle Clerk ou champ navigateur ne donne ADMIN.

Chaîne REST stateless Bearer ; CORS OPTIONS traité avant sécurité, origines explicites,
méthodes GET/POST/PATCH/OPTIONS et headers Authorization/Content-Type ; pas de wildcard,
pas d'authentification par cookie API et pas de credentials CORS. CSRF désactivé uniquement
pour cette API stateless ; aucune généralisation à un futur endpoint cookie/webhook.
Routes publiques limitées à celles explicitement utiles ; /api/** protégé par défaut.

Un garde local charge le compte à chaque opération protégée, sans cache de droits :
email vérifié d'abord ; compte absent autorisé seulement sur /me et /onboarding ; suspendu => 403 ;
ADMIN requis sur /api/admin/** ; USER actif requis sur switch et futures opérations USER.
GET /me reste commun USER/ADMIN. Propriété des ressources dérivée du compte lié au sub,
aucun lookup d'identité par un id reçu pour les routes propres. Les tests de contrôle d'accès
utilisent des probes uniquement dans les sources de test, sans nouvelle route de production.

### Persistance et concurrence

Le [modèle](data-model.md) et le [contrat](contracts/users-api.md) font autorité.
Onboarding : lire par clerk_id ; si absent, tenter une insertion transactionnelle USER/ACTIVE.
En conflit d'unicité concurrent, terminer/annuler la transaction perdante puis relire dans
une nouvelle transaction ; ne pas intercepter dans une transaction JPA déjà rollback-only.
Si aucune ligne n'existe après un conflit sans rapport, propager l'erreur appropriée, pas un faux succès.
La première création gagne ; aucun upsert mettant à jour rôle, mode ou statut.

Switch : mise à jour atomique active_mode seulement, WHERE identité + rôle USER + statut ACTIVE,
puis relire dans la même transaction. Cela évite l'écrasement de droits concurrents.
Dernière écriture réussie gagnante, aucun verrou applicatif global. Une suspension commise
avant l'opération suivante doit bloquer celle-ci ; une opération déjà en cours n'est pas annulée rétroactivement.

### React, navigation et déconnexion

ClerkProvider au point d'entrée ; routes SignUp/SignIn avec composants Clerk, UserButton commun.
Attendre isLoaded/isSignedIn et installation du pont Axios avant tout appel protégé.
Un interceptor récupère getToken() à chaque requête ; retirer l'interceptor au démontage
(StrictMode inclus). Ne pas fixer un Bearer au lancement et ne pas journaliser sa valeur.
TanStack Query indexe /me par identité ; seul 404 PROFILE_NOT_FOUND mène à l'onboarding,
401 à la connexion, 403 à un écran explicite, 5xx/réseau à une erreur réessayable.
Après mutation réussie, mettre à jour/invalider /me puis naviguer. Après timeout de switch,
relire /me avant navigation. Les champs inconnus sont rejetés côté backend.

À toute transition d'identité ou déconnexion : masquer immédiatement l'ancien espace,
annuler les requêtes, purger caches/état, nettoyer l'interceptor et fermer les connexions privées
existantes. Ignorer une réponse tardive si son identité ne correspond plus. UserButton et
expiration doivent déclencher le même nettoyage ; aucune nouvelle connexion temps réel à créer.
L'accueil public existant reste accessible ; espaces métier et admin minimaux, sans implémenter
annuaire, annonces ou modération complète. Le mode DONOR peut inviter à compléter le profil futur.

### Premier ADMIN et cycle de vie

Commande Spring dédiée, désactivée par défaut, exécutable seulement avec profil/propriété
opérateur explicite et web-application-type=none. L'opérateur vérifie le Clerk ID dans Dashboard,
onboarde le compte normalement puis cible ce compte actif existant. Commande transactionnelle,
répétable, sans création, sans changement du mode, avec trace minimale acteur opérateur/action/
identifiant local/résultat, jamais de jeton ou secret. Aucun endpoint public de promotion.
La commande quitte après exécution et n'active pas un serveur API. Les beans de sécurité HTTP
doivent être conditionnés à une application servlet pour ne pas empêcher ce démarrage non web.
Si l'activation opérateur est demandée dans un démarrage web normal, refuser cette combinaison
avant toute promotion. Test d'échec si cible absente/suspendue.

Suspension lue en base à chaque opération ; révocation externe hors ligne potentiellement différée
jusqu'à expiration du jeton. Guide opérateur : vérifier l'identité Clerk, suspendre localement sans
effacer l'historique, vérifier le refus, puis traiter la session Clerk. Webhooks différés.

### Validation et périmètre différé

Les tests doivent couvrir tous les FR/SC, pas seulement le happy path. Voir quickstart et tasks.
Aucun modèle métier artificiel n'est créé pour simuler les anciens engagements : les tests
vérifient que le switch ne modifie que le mode et préserve la ligne/identité/rôle/statut ; les lots
métier ajouteront leurs fixtures de conservation quand leurs tables existeront. La V2 écarte
réservations et confirmations médicales ; cela ne change pas l'obligation générique de non-perte.
Google/MFA/téléphone, webhook, carte, matching, notifications, console de modération et métriques avancées différés.

## Complexity Tracking

Aucune violation constitutionnelle ni exception nécessaire. L'audience et le claim email sont
une configuration du jeton Clerk existant ; aucun nouveau fournisseur ou service n'est requis.

## État local et portes d'entrée

HEAD `94ccd9677bac342184bb2c8d5851e05e4b416e92`, branche work_yahya ; main reste au commit
c2837821c2f02490c0aa2e594659556d78c25777. frontend/env non suivi préservé, non lu.
Le script Spec Kit rapporte BRANCH=001-user-auth car son helper renvoie le contexte feature,
non la branche Git : cette métadonnée n'entraîne aucun checkout. Les mentions anciennes de
branche/constitution dans spec.md décrivent la création du 6 décembre et ne sont pas l'état présent.
Implémentation, installation/réparation des dépendances et migrations attendent validation explicite.

## Adaptation validée pendant l’implémentation

Le [guide local](quickstart.md) décrit la configuration persistante approuvée. Vite lit frontend/.env.
Spring Boot lit backend/.env avec son import de propriétés natif depuis backend ou la racine.
Les variables système restent utilisables. L’intégration MySQL utilise la base locale dédiée
bloodlink_auth_test et le compte bloodlink_test. Aucun conteneur n’est requis.
L’espace de compte utilise une route /account et affiche le mode confirmé par le serveur.
La requête Axios et le cache Query appartiennent à l’instance React de la session Clerk.
