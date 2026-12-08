# Data Model — Authentification et utilisateurs

Date : 2026-12-07. Source canonique des contraintes pour ce lot, conforme au schéma users
proposé par l'architecture. Schéma documentaire uniquement ; aucune migration exécutée.

## User

| Champ canonique | Colonne et type cible | Contraintes |
| --- | --- | --- |
| User.id | id BIGINT | PK auto-incrémentée, non null, positive, immuable ; jamais choisie par le navigateur |
| User.clerkId | clerk_id VARCHAR(191) | Non null, non vide, unique, comparaison binaire utf8mb4_bin, issu uniquement du sub validé, immuable |
| User.displayName | display_name VARCHAR(120) | Non null, 1–120 caractères après trim ; présentation sans autorité de sécurité ; si omis ou vide à création, valeur serveur Utilisateur |
| User.role | role VARCHAR(10) | Non null, USER ou ADMIN ; défaut USER serveur et base ; seul opérateur peut promouvoir |
| User.activeMode | active_mode VARCHAR(12) | Non null, DONOR ou REQUESTER ; obligatoire à création, seul champ modifié par switch |
| User.accountStatus | account_status VARCHAR(12) | Non null, ACTIVE ou SUSPENDED ; défaut ACTIVE serveur et base ; jamais choisi par le navigateur |
| User.createdAt | created_at DATETIME(6) | Non null, UTC, initialisé à création, immuable |

Utiliser InnoDB et CHECK pour les trois enums sur MySQL 8.0.16+ afin que les CHECK soient
appliqués, plus validation Java. Pas de colonne mot de passe, token, email ou données médicales.
Les migrations ne doivent pas baseliner ni écraser silencieusement une base existante non vide ;
si users existe déjà, comparer le schéma et préparer une migration non destructive avant exécution.

## DTO et validations

OnboardingRequest référence User.activeMode et User.displayName : {activeMode, displayName?}.
ModeRequest référence seulement User.activeMode : {activeMode}.
Champs inconnus (notamment role, accountStatus, clerkId, id) refusés avec 400 avant mutation.
Valeur displayName trop longue ou de type incorrect => 400 ; nom vide/omis => repli serveur.
Le frontend peut proposer le nom Clerk disponible ; il n'est pas une preuve d'identité.
UserResponse expose id, displayName, role, activeMode, accountStatus, createdAt ; jamais clerkId
ni claims de session. Le marqueur hasDonorProfile de l'ancien exemple est omis de ce lot car
aucun stockage donneur n'existe ; futur DTO métier à enrichir sans inventer un profil existant.

## Relations et transitions

Une identité Clerk a 0 ou 1 User, un User a exactement une identité Clerk. Zéro signifie
onboarding incomplet, pas une ligne avec mode null. Les futures données métier référencent
User.id ; aucun switch ne supprime le User ni ses associations.

- Absent → USER/ACTIVE avec mode initial : onboarding exclusivement.
- Compte existant → même compte : répétition d'onboarding sans mise à jour, y compris ADMIN.
- USER/ACTIVE mode A → USER/ACTIVE mode B : switch ; répétition même mode sans autre effet.
- USER → ADMIN : commande opérateur sur compte actif existant ; conserve tous les autres champs.
- ACTIVE → SUSPENDED : action opérateur/administration contrôlée ; suspendu conserve données et mode.
- SUSPENDED → ACTIVE : hors formulaire personnel ; procédure opérateur explicite, pas d'auto-réactivation.

Les modifications concurrentes de mode n'écrivent jamais role/account_status. La lecture du statut
et les conditions d'écriture empêchent d'utiliser un mode ou une répétition pour lever une suspension.
