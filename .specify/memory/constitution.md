# BloodLink Constitution

## Core Principles

### I. MVP simple et borné

Le projet DOIT privilégier un monolithe existant React/Spring Boot, le développement en binôme
et les fonctionnalités essentielles à la démonstration du 11 décembre 2026 inclus.
Aucune fonctionnalité optionnelle ne DOIT retarder les parcours de sécurité obligatoires.
Les décisions D01–D08 validées DOIVENT être respectées ; un changement exige un blocage réel
et une décision explicite documentée.

### II. Identité et autorisations contrôlées

Clerk DOIT fournir l'identité ; le backend DOIT valider les JWT avec OAuth2 Resource Server.
Le sub validé DOIT être la source d'identité. MySQL DOIT faire autorité pour USER/ADMIN
et le statut du compte. Le mode DONOR/REQUESTER ne DOIT pas être une permission.
Autorisations, propriété et suspension DOIVENT être contrôlées côté serveur.
Aucun utilisateur ne DOIT pouvoir s'attribuer ADMIN.

### III. Unicité et intégrité

Un compte local unique DOIT correspondre à chaque identité Clerk. L'onboarding DOIT rester
idempotent, y compris en concurrence, sans écrasement d'un compte existant.
Le switch DOIT conserver identité, session, rôle et données métier ; le mode DOIT être durable.
Les migrations futures DOIVENT être versionnées et ne pas supprimer les données existantes.

### IV. Confidentialité et secrets

Les mots de passe et JWT ne DOIVENT pas être stockés dans MySQL ; les JWT ne DOIVENT pas
être stockés manuellement dans localStorage. Aucun secret ne DOIT être publié dans le client,
Git ou les logs. CORS DOIT être limité aux origines autorisées. Déconnexion et changement
d'identité DOIVENT nettoyer les données privées et fermer les connexions liées au compte.

### V. Validation essentielle et preuves

Les parcours d'identité, l'unicité concurrente, les refus d'accès, la suspension, le switch
et l'isolation entre comptes DOIVENT avoir des tests pertinents. La concurrence DOIT être
vérifiée avec MySQL 8. Une recette avec Clerk de développement DOIT compléter les doubles
de test. Aucun build ou test non exécuté ne DOIT être présenté comme réussi.

## Contraintes de livraison

La spécification du lot et D01–D08 constituent la référence de l'authentification.
La conception V2 borne les fonctionnalités métier futures ; les anciennes réservations
et confirmations médicales ne DOIVENT pas être ajoutées au lot identité.
Google, MFA, téléphone, webhooks, messagerie et console complète sont différés sauf décision explicite.

## Workflow et contrôles

Le workflow accéléré DOIT produire plan, recherche, modèle, contrats, guide de validation,
tâches ordonnées et analyse de cohérence. Les incohérences documentaires mineures peuvent
être corrigées dans le périmètre autorisé. Le travail local DOIT être préservé et main ne DOIT
pas être modifiée. L'implémentation attend une validation explicite ; aucun push ni merge sans autorisation.

## Governance

Cette première constitution formalise les règles déjà validées et la demande du 2026-12-07.
Les contrôles avant et après conception DOIVENT vérifier chaque principe. Les exceptions
DOIVENT être motivées et approuvées avant implémentation. Les amendements sont documentés
avec version sémantique : MAJOR pour retrait ou redéfinition incompatible, MINOR pour ajout,
PATCH pour clarification. Les templates restent inchangés et lisent ces règles à l'exécution.

**Version**: 1.0.0 | **Ratified**: 2026-12-07 | **Last Amended**: 2026-12-07
