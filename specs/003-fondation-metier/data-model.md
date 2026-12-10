# Modèle de données — Fondation commune BloodLink

Noms Java et JSON en camelCase, colonnes SQL en snake_case. Identifiants Java Long, SQL BIGINT. Dates techniques générées côté serveur, en UTC (Instant, DATETIME(6), JSON ISO 8601). lastDonationDate est une date civile (LocalDate, DATE). Les tailles et validations validées figurent dans le [contrat](contracts/api.md#validation) (C01).

## Entités et relations

| Entité / table | Clé et relations | Champs obligatoires | Champs facultatifs et intégrité |
| --- | --- | --- | --- |
| User / users (V1) | id PK générée, clerkId unique | clerkId, displayName, role, activeMode, accountStatus, createdAt | Entité existante. Mise à jour ciblée du statut pour la modération. Voir le [modèle identité](../001-user-auth/data-model.md). |
| DonorProfile / donor_profiles (V2) | userId PK et FK vers users.id, 0..1 profil par utilisateur | bloodType, city, shareContact (false), available (déclarée), published (true à la création volontaire), moderatedHidden (false), createdAt, updatedAt | phone, contactEmail, lastDonationDate. latitude et longitude facultatives et différées en P1. |
| BloodRequest / blood_requests (V3) | id PK générée, requesterId FK vers users.id, 0..n annonces par utilisateur | title, bloodType, city, urgencyLevel, shareContact (false), status (OPEN), moderatedHidden (false), createdAt, updatedAt | description, collectionCenter, phone, contactEmail. latitude et longitude facultatives et différées en P1. |
| Interaction / interactions (V4) | id PK générée, senderId et receiverId FK vers users.id. bloodRequestId FK nullable vers blood_requests.id | type, status (PENDING), createdAt, updatedAt | message facultatif. Une OFFER exige une annonce. Participants distincts. Association et participants immuables après création. |
| Report / reports (V5) | id PK générée, reporterId FK vers users.id | targetType, targetId, reason, status (PENDING, C06), createdAt | Cible polymorphe validée par le service. DONOR_PROFILE désigne la PK userId, BLOOD_REQUEST l’ID de l’annonce, USER l’ID utilisateur. |
| Notification / notifications (V6, P1) | id PK générée, recipientId FK vers users.id | type, message, createdAt | readAt nullable. Types, déclencheurs et lecture à définir (C07). |

Clés étrangères sans suppression en cascade. Aucune suppression physique via les routes P0. Le mode change via le service existant sans écriture dans les nouvelles tables. Masquage volontaire (published), disponibilité et modération sont indépendants.

## Valeurs canoniques

| Enum | Valeurs Java, TypeScript, SQL et JSON |
| --- | --- |
| Role (V1) | USER, ADMIN |
| UserMode (V1) | DONOR, REQUESTER |
| AccountStatus (V1) | ACTIVE, SUSPENDED |
| BloodType | A_POS, A_NEG, B_POS, B_NEG, AB_POS, AB_NEG, O_POS, O_NEG |
| UrgencyLevel | NORMAL, URGENT |
| RequestStatus | OPEN, CLOSED, CANCELLED |
| InteractionType | SOLICITATION, OFFER |
| InteractionStatus | PENDING, ACCEPTED, REJECTED, CANCELLED |
| ReportStatus | PENDING, RESOLVED, DISMISSED |
| ReportTargetType | DONOR_PROFILE, BLOOD_REQUEST, USER |

Stockage textuel, comparaison exacte et CHECK SQL, mapping JPA par chaîne et unions TypeScript. Contraintes locales sur les champs obligatoires, les enums, les participants distincts et l’annonce requise pour OFFER. Les invariants entre ressources relèvent du service transactionnel.

## État, visibilité et confidentialité

- **Donneurs.** published AND available AND NOT moderatedHidden AND User.accountStatus = ACTIVE. Appliquer le prédicat à la liste et au détail tiers. Le propriétaire lit son profil via /me.
- **Annonces (C03).** Côté tiers, status = OPEN AND NOT moderatedHidden AND User.accountStatus = ACTIVE. Le propriétaire a une vue distincte. OPEN → CLOSED ou CANCELLED. Un masquage préserve le statut.
- **Interactions.** PENDING → ACCEPTED ou REJECTED par le destinataire. PENDING → CANCELLED par l’expéditeur ou par le traitement de clôture ou annulation de l’annonce liée. États finaux immuables. L’acceptation formalise une intention d’aide.
- **Signalements (C06).** PENDING → RESOLVED ou DISMISSED par ADMIN actif, indépendamment des décisions sur la cible.
- **Projections.** Avec consentement explicite et accès à la ressource, les réponses tierces peuvent porter les coordonnées renseignées. Le propriétaire peut récupérer ses propres coordonnées privées. Interactions et signalements ne reprennent aucune coordonnée des ressources associées. clerkId et positions précises restent internes. Les champs libres ne servent pas de canal de partage des coordonnées.

## Partage après acceptation

Ajouter dans V4 une table interaction_contact_shares liée à Interaction et User, de clé (interactionId, userId). Stocker phone et contactEmail facultatifs et updatedAt UTC. La ligne vaut consentement explicite. La révocation supprime la ligne et ses valeurs. Aucune coordonnée de profil ou d’annonce n’est copiée automatiquement. Contrôler sous transaction la participation et ACCEPTED. Le partage et la lecture exigent deux comptes actifs. Le retrait exige que l’auteur du partage soit actif. Le mécanisme prévoit la suppression des partages impliquant un compte lors de sa suspension, dans la même transaction, pour éviter leur réactivation automatique. Les noms d’affichage des DTO métier proviennent de User.displayName, sans duplication dans les tables.

## Concurrence et index

- Premier PUT donneur sérialisé sur la ligne users et protégé par la PK partagée. Les écritures propriétaire et modération ciblent leurs colonnes respectives.
- Ordre d’acquisition commun pour les mutations concernées. Prélire les IDs utiles, verrouiller les users nécessaires par ID croissant, puis l’annonce, le profil et l’interaction selon les ressources touchées. Revalider l’état et les droits après verrouillage. La clôture acquiert les lignes d’interaction après l’annonce et ne reprend pas de verrous de compte ensuite.
- Création, transition d’interaction liée et fermeture s’ordonnent sur la même annonce. Mettre à jour à partir de l’état attendu et contrôler le nombre de lignes affectées. Clôture et annulation des PENDING liées ont lieu dans la même transaction. Un échec annule l’ensemble des écritures.
- Déduplication validée C05 par clé unique avec type, expéditeur, destinataire, ID d’annonce normalisé (NULL représenté par 0, hors domaine des IDs) et marqueur valant 1 pour PENDING et NULL pour les états finaux. Colonnes générées indexées dans MySQL. Traduire uniquement la violation de cette contrainte vers le code de doublon.
- Indexer les filtrages groupe/ville et urgence selon les plans de requêtes, les annonces par propriétaire, les interactions par expéditeur, destinataire et annonce/statut, les signalements par statut. Vérifier les tris stables et appliquer les mêmes prédicats au contenu de page et à son total.
