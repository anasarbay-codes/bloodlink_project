# Contrat utilisateurs — API MVP

Date : 2026-12-07. Préfixe /api ; JSON ; Authorization: Bearer jeton de session Clerk.
Aucune nouvelle route de production. Les DTO suivent [data-model.md](../data-model.md).

## Politique commune

JWT invalide/absent => 401 UNAUTHENTICATED ; email_verified non booléen true =>
403 EMAIL_NOT_VERIFIED. Compte suspendu => 403 ACCOUNT_SUSPENDED, sans profil retourné.
Compte absent => 404 PROFILE_NOT_FOUND pour /me, création permise pour onboarding,
403 ONBOARDING_REQUIRED sur toute autre API métier protégée.
USER ne peut appeler /api/admin/** ; ADMIN ne peut appeler les opérations réservées USER.
Ni rôle, ni sub, ni identité locale ne sont acceptés comme autorité depuis le corps ou la query.
Les paramètres d'identité inconnus en query sont refusés ; les trois routes ne prennent pas de query.
Corps inconnu/mal formé/enum invalide => 400 VALIDATION_ERROR sans effet.
Base indisponible => 503 SERVICE_UNAVAILABLE, jamais PROFILE_NOT_FOUND.
Erreur inattendue => 500 INTERNAL_ERROR sans stack, secret ou token.

Erreur : {status, code, message, traceId?}, pas de détail privé. Les codes ci-dessus sont stables.
OPTIONS CORS autorisé seulement aux origines/méthodes/headers configurés, sans divulgation.

## GET /api/users/me — US2, US4

JWT avec email vérifié requis. USER ou ADMIN actif existant : 200 UserResponse.
Absent : 404 PROFILE_NOT_FOUND ; suspendu : 403 ACCOUNT_SUSPENDED, même pour ADMIN.
Lecture sans création ni modification. Aucun id de cible envoyé par le client.

## POST /api/users/onboarding — US2

Corps : {"activeMode":"DONOR","displayName":"Utilisateur test"}.
displayName facultatif, activeMode requis ; aucun autre champ admis.
Compte absent : 201 UserResponse, rôle USER et statut ACTIVE imposés serveur.
Compte déjà actif (USER ou ADMIN) : 200 UserResponse existant, sans écrasement même si mode différent.
Concurrence : un seul 201 créateur ; perdant récupère le même compte par relecture et renvoie 200.
Compte suspendu : 403 ACCOUNT_SUSPENDED, aucune réactivation.
Un corps invalide reste 400 même pour un compte existant ; aucune valeur privilégiée ignorée silencieusement.

## PATCH /api/users/me/mode — US3

Corps : {"activeMode":"REQUESTER"}. USER actif configuré uniquement.
Succès : 200 UserResponse avec mode effectivement enregistré. Même mode : 200, pas d'autre effet.
ADMIN : 403 FORBIDDEN ; absent : 403 ONBOARDING_REQUIRED ; suspendu : 403 ACCOUNT_SUSPENDED.
Dernière écriture valide réussie gagnante ; réponse perdue/timeout : client relit GET /me,
aucune navigation optimiste. Aucune modification du rôle/statut/identité ou des données liées.

## Déconnexion et administration

Déconnexion via Clerk, pas d'endpoint logout backend ni stockage local de révocation JWT.
Le nettoyage client est immédiat et la limite de révocation hors ligne reste documentée.
Premier ADMIN via commande opérateur hors HTTP ; aucune route de promotion ajoutée.
La modération complète reste hors lot. Les tests /api/admin/** utilisent un contrôleur de test
non embarqué dans la production pour prouver la frontière de sécurité.

## Écart explicité avec l'exemple d'architecture

Les routes et la signification restent inchangées. Réponse /me précise createdAt ;
hasDonorProfile n'est pas exposé tant que le profil donneur n'est pas implémenté.
Prénom/nom/email restent dans Clerk ; displayName est une copie de présentation facultative
à création, sans synchronisation automatique ni influence sur les droits.
