# Contrat API P0 — Fondation commune BloodLink

**Statut** Contrat de base C01 à C06 validé. Voir le [registre](../research.md) et les dispositions validées de partage et de consultation administrative ci-dessous. Les [valeurs canoniques](../data-model.md#valeurs-canoniques) font partie du contrat. Les routes de compte sont décrites dans le [contrat identité](../../001-user-auth/contracts/users-api.md).

## Transport et accès

- Préfixe /api. Authorization: Bearer avec jeton de session Clerk. Les mutations avec corps acceptent application/json. JSON camelCase, enums textuels exacts. Réponses privées avec Cache-Control: no-store.
- USER actif et onboardé pour /donors, /requests, /interactions et /reports. ADMIN actif pour /admin/**. Email vérifié selon l’authentification existante. Le mode du compte pilote l’interface. L’auteur des mutations provient du compte résolu côté serveur.
- Sur les routes propriétaires, seul le propriétaire modifie la ressource. Une ressource tierce inaccessible et une ressource inexistante donnent la même réponse 404, y compris pour les mutations et les références d’interaction. Les décisions réservées à l’autre participant d’une interaction accessible donnent 403. Les réponses restent identiques quel que soit le mode actif.
- Pour les profils et annonces, vérifier la visibilité et le consentement à chaque lecture, liste et détail. Distinguer les DTO dédiés aux propriétaires de ceux destinés aux tiers. Les champs de consentement et de disponibilité possèdent la sémantique détaillée ci-dessous.
- Les noms d’affichage proviennent de User.displayName, avec les mêmes autorisations que le DTO qui les contient. Les exemples représentent des requêtes indépendantes. Le tiret signifie aucun corps. Les exemples de liste utilisent une page d’un élément pour illustrer le format. Les champs techniques d’identité et les positions précises sont absents de tous les DTO.

## Validation

Décision C01. Les DTO d’entrée rejettent champs supplémentaires, types invalides, valeurs hors domaine, query inconnue ou répétée et corps invalide par 400. Trim des chaînes, champ facultatif vide traité comme absent, champ requis vide rejeté. Longueurs en caractères Unicode après trim. Booléens JSON stricts. Les règles de format des entrées déclaratives constituent des contrôles de saisie.

| Champ | Validation proposée |
| --- | --- |
| ID dans path, body et réponses | Entier positif, maximum 9 007 199 254 740 991. En JSON, nombre. Dans le chemin, entier décimal. |
| bloodType, urgencyLevel, status, type, targetType | Chaîne appartenant à l’enum de l’entité. Un PATCH de statut accepte uniquement les valeurs listées par sa route. |
| city | Chaîne 1–100. Filtre par égalité insensible à la casse après trim (diacritiques significatifs), même règle pour profils et annonces. |
| title | Chaîne 1–120. |
| description, reason | description facultative, 1–2 000 si fournie. reason obligatoire, 1–500. |
| collectionCenter | Chaîne facultative 1–150, déclarative. |
| phone | Facultatif, 7–30 caractères, 7 à 15 chiffres avec espaces, tirets, points ou parenthèses de présentation et un + facultatif en tête. |
| contactEmail | Chaîne facultative 1–254, adresse unique au format email, sans nom affiché. |
| lastDonationDate | Facultative, YYYY-MM-DD, date civile valide au plus égale au jour UTC courant. Aucun calcul d’éligibilité. |
| message | Facultatif, 1–500 caractères. |
| shareContact, available, published, moderatedHidden | Booléens. shareContact absent vaut false sur création et remplacement. true exige au moins phone ou contactEmail. Le consentement peut être retiré par false. |
| Dates techniques | Sorties createdAt et updatedAt ISO 8601 UTC avec suffixe Z. |
| page, size | Entiers décimaux. page ≥ 0, défaut 0. size de 1 à 100, défaut 20. Une page au-delà de la dernière contient un tableau vide. |

Les textes et la date facultatifs acceptent null. Les booléens et enums transmis ne peuvent pas valoir null. PUT remplace les champs de contenu et consentement. L’omission ou null efface texte et date facultatifs. Pour le donneur, available est requis à la création, facultatif en édition où son omission conserve sa valeur. Le PUT préserve published et moderatedHidden sur édition. Un PUT d’annonce conserve le statut et les contrôles administratifs. Lors d’une édition, le formulaire frontend transmet toutes ses valeurs, y compris les coordonnées à conserver et le consentement courant. L’auteur, l’état initial et les dates sont établis par le serveur.

### Pagination et projection

Toutes les listes utilisent **Page<T>** avec `items: T[]`, `page: number`, `size: number`, `totalElements: number`, `totalPages: number`. Les totaux s’appliquent au résultat filtré et autorisé. Tri createdAt décroissant, suivi de la PK décroissante, dans chaque liste. Aucune option de tri en P0.

Les DTO propriétaires **DonorOwn** et **RequestOwn** contiennent les coordonnées propres même sans consentement, avec null en l’absence de valeur. Les **DonorView** et **RequestView** omettent phone et contactEmail séparément lorsque leur divulgation n’est pas autorisée ou que la valeur manque. Ils omettent shareContact et moderatedHidden. Les réponses de modération et d’interaction ne reprennent aucune coordonnée des ressources liées. Les champs libres sont affichés comme texte, sans champ de données médicales ni collecte dédiée d’identité de patient.

### Erreurs communes

Format unique. Exemple 409 lors d’une création d’interaction.

```json
{"status":409,"code":"DUPLICATE_INTERACTION","message":"Une interaction identique est déjà en attente."}
```

| HTTP | Codes et cas |
| --- | --- |
| 400 | VALIDATION_ERROR pour JSON inattendu ou mal formé, type/filtre/enum/champ invalide. SELF_INTERACTION lorsque les participants déduits sont identiques. |
| 401 | UNAUTHENTICATED pour jeton absent ou invalide. Reprendre WWW-Authenticate: Bearer de la sécurité existante. |
| 403 | EMAIL_NOT_VERIFIED, ONBOARDING_REQUIRED, ACCOUNT_SUSPENDED pour l’auteur. FORBIDDEN pour rôle, action réservée à l’autre participant ou compte cible exclu d’une action administrative. |
| 404 | NOT_FOUND si ressource, relation ou cible non accessible ou absente. DONOR_PROFILE_NOT_FOUND pour la propre ressource donneur absente. Les erreurs de l’identité gardent leur contrat existant. |
| 409 | DUPLICATE_INTERACTION pour doublon PENDING, INVALID_TRANSITION pour état incompatible, INTERACTION_NOT_ALLOWED si l’acteur est identifié et que sa situation interdit cette création ou acceptation (C04/C05). Priorité à 404 pour les cibles inaccessibles. |
| 415 | UNSUPPORTED_MEDIA_TYPE pour un corps dans un autre format que JSON. |
| 500 | INTERNAL_ERROR pour échec inattendu. |
| 503 | SERVICE_UNAVAILABLE pour base indisponible, sans transformer une panne en 404. |

Les messages ne divulguent ni coordonnées, ni données privées, ni stack. Les codes 415 et 500 sont à harmoniser pour les nouvelles routes dans les tests de contrat. Les codes 401, 403, 500 et 503 sont transversaux. Les lignes suivantes précisent les erreurs propres aux parcours, en plus des erreurs transversales et du 400 pour une requête invalide.

## Donneurs — Anas

**DonorWrite.** bloodType et city requis. available requis à la création. phone, contactEmail, shareContact et lastDonationDate facultatifs selon les règles ci-dessus. **AvailabilityPatch** contient available seul et obligatoire. **VisibilityPatch** contient published seul et obligatoire. **DonorOwn** contient userId, bloodType, city, available, published, moderatedHidden, shareContact, phone, contactEmail, lastDonationDate, createdAt, updatedAt. **DonorView** contient userId, displayName, bloodType, city, available, lastDonationDate, createdAt, updatedAt, puis coordonnées conditionnelles. Annuaire et détail utilisent le même prédicat. Le profil appartient au compte authentifié sur /me. La création volontaire publie, même si la disponibilité choisie exclut immédiatement le profil de l’annuaire.

| Méthode et route | Succès et DTO | Cas propres |
| --- | --- | --- |
| GET /api/donors/me | 200 DonorOwn | 404 DONOR_PROFILE_NOT_FOUND |
| PUT /api/donors/me | 201 à la création, 200 ensuite, DonorOwn | Créations concurrentes sérialisées sur le compte. |
| PATCH /api/donors/me/availability | 200 DonorOwn | 404 DONOR_PROFILE_NOT_FOUND |
| PATCH /api/donors/me/visibility | 200 DonorOwn | 404 DONOR_PROFILE_NOT_FOUND |
| GET /api/donors | 200 Page<DonorView> | Filtres facultatifs bloodType, city, page, size. |
| GET /api/donors/{userId} | 200 DonorView | 404 NOT_FOUND si profil absent ou hors annuaire. |

| Requête | Corps JSON | Réponse JSON |
| --- | --- | --- |
| GET /api/donors/me | — | `{"userId":7,"bloodType":"O_POS","city":"Rabat","available":true,"published":true,"moderatedHidden":false,"shareContact":false,"phone":null,"contactEmail":"contact@example.test","lastDonationDate":null,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z"}` |
| PUT /api/donors/me | `{"bloodType":"O_POS","city":"Rabat","available":true}` | `{"userId":7,"bloodType":"O_POS","city":"Rabat","available":true,"published":true,"moderatedHidden":false,"shareContact":false,"phone":null,"contactEmail":null,"lastDonationDate":null,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z"}` |
| PATCH /api/donors/me/availability | `{"available":false}` | `{"userId":7,"bloodType":"O_POS","city":"Rabat","available":false,"published":true,"moderatedHidden":false,"shareContact":false,"phone":null,"contactEmail":null,"lastDonationDate":null,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:10:00Z"}` |
| PATCH /api/donors/me/visibility | `{"published":false}` | `{"userId":7,"bloodType":"O_POS","city":"Rabat","available":true,"published":false,"moderatedHidden":false,"shareContact":false,"phone":null,"contactEmail":null,"lastDonationDate":null,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:15:00Z"}` |
| GET /api/donors?bloodType=O_POS&city=Rabat&page=0&size=1 | — | `{"items":[{"userId":7,"displayName":"Nora","bloodType":"O_POS","city":"Rabat","available":true,"lastDonationDate":null,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z"}],"page":0,"size":1,"totalElements":1,"totalPages":1}` |
| GET /api/donors/7 | — | `{"userId":7,"displayName":"Nora","bloodType":"O_POS","city":"Rabat","available":true,"lastDonationDate":null,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z","contactEmail":"contact@example.test"}` |

## Annonces — Yahya

**RequestWrite.** title, bloodType, city, urgencyLevel requis. description, collectionCenter, phone, contactEmail et shareContact facultatifs. **RequestStatusPatch** contient status requis valant CLOSED ou CANCELLED. **RequestOwn** contient id, requesterId, title, bloodType, city, urgencyLevel, description, collectionCenter, phone, contactEmail, shareContact, status, moderatedHidden, createdAt et updatedAt. **RequestView** contient id, requesterId, requesterDisplayName, title, bloodType, city, urgencyLevel, description, collectionCenter, status, createdAt et updatedAt, puis coordonnées conditionnelles. Les champs descriptifs facultatifs sont null en sortie lorsqu’ils manquent.

| Méthode et route | Succès et DTO | Cas propres |
| --- | --- | --- |
| POST /api/requests | 201 RequestOwn, OPEN immédiatement | Centre facultatif. |
| GET /api/requests | 200 Page<RequestView> | Filtrer bloodType, city, urgencyLevel, page, size. Prédicat tiers, même pour l’auteur naviguant dans le flux. |
| GET /api/requests/me | 200 Page<RequestOwn> | Mêmes filtres, tous statuts et visibilités, propriété obligatoire. |
| GET /api/requests/{id} | 200 RequestOwn pour le propriétaire, RequestView pour un tiers autorisé | 404 NOT_FOUND |
| PUT /api/requests/{id} | 200 RequestOwn | 404 NOT_FOUND pour absence ou tiers. 409 INVALID_TRANSITION pour annonce finale. |
| PATCH /api/requests/{id}/status | 200 RequestOwn | 404 NOT_FOUND pour absence ou tiers. 409 INVALID_TRANSITION si déjà finale. Annule atomiquement les interactions liées encore en attente. |

| Requête | Corps JSON | Réponse JSON |
| --- | --- | --- |
| POST /api/requests | `{"title":"Recherche de donneurs","bloodType":"O_POS","city":"Rabat","urgencyLevel":"URGENT"}` | `{"id":41,"requesterId":12,"title":"Recherche de donneurs","bloodType":"O_POS","city":"Rabat","urgencyLevel":"URGENT","description":null,"collectionCenter":null,"phone":null,"contactEmail":null,"shareContact":false,"status":"OPEN","moderatedHidden":false,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z"}` |
| GET /api/requests?bloodType=O_POS&city=Rabat&urgencyLevel=URGENT&size=1 | — | `{"items":[{"id":41,"requesterId":12,"requesterDisplayName":"Samir","title":"Recherche de donneurs","bloodType":"O_POS","city":"Rabat","urgencyLevel":"URGENT","description":null,"collectionCenter":null,"status":"OPEN","createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z"}],"page":0,"size":1,"totalElements":1,"totalPages":1}` |
| GET /api/requests/me?size=1 | — | `{"items":[{"id":41,"requesterId":12,"title":"Recherche de donneurs","bloodType":"O_POS","city":"Rabat","urgencyLevel":"URGENT","description":null,"collectionCenter":null,"phone":null,"contactEmail":null,"shareContact":false,"status":"OPEN","moderatedHidden":false,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z"}],"page":0,"size":1,"totalElements":1,"totalPages":1}` |
| GET /api/requests/41 | — | `{"id":41,"requesterId":12,"requesterDisplayName":"Samir","title":"Recherche de donneurs","bloodType":"O_POS","city":"Rabat","urgencyLevel":"URGENT","description":null,"collectionCenter":null,"status":"OPEN","createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z","contactEmail":"contact@example.test"}` |
| PUT /api/requests/41 | `{"title":"Recherche de donneurs","bloodType":"O_POS","city":"Rabat","urgencyLevel":"NORMAL","collectionCenter":"Centre indiqué","shareContact":false}` | `{"id":41,"requesterId":12,"title":"Recherche de donneurs","bloodType":"O_POS","city":"Rabat","urgencyLevel":"NORMAL","description":null,"collectionCenter":"Centre indiqué","phone":null,"contactEmail":null,"shareContact":false,"status":"OPEN","moderatedHidden":false,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:10:00Z"}` |
| PATCH /api/requests/41/status | `{"status":"CLOSED"}` | `{"id":41,"requesterId":12,"title":"Recherche de donneurs","bloodType":"O_POS","city":"Rabat","urgencyLevel":"URGENT","description":null,"collectionCenter":null,"phone":null,"contactEmail":null,"shareContact":false,"status":"CLOSED","moderatedHidden":false,"createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T10:00:00Z"}` |

## Interactions — Yahya

**InteractionWrite.** type obligatoire, message facultatif. Pour SOLICITATION, receiverId obligatoire et bloodRequestId facultatif (null accepté). Pour OFFER, bloodRequestId obligatoire et receiverId absent, calculé par le serveur. senderId suit le compte authentifié. Vérifier propriété et accessibilité de l’annonce selon le type. SOLICITATION vise un donneur visible, avec une éventuelle annonce accessible appartenant à l’expéditeur. OFFER exige un profil donneur existant. L’indisponibilité et le masquage volontaire sont permis, le masquage administratif est interdit. Vérifier distinctivité et doublon selon C04–C05. La suspension bloque les nouvelles interactions et les acceptations, le participant actif garde le droit de refuser ou d’annuler selon sa position. **InteractionStatusPatch** contient status requis, ACCEPTED, REJECTED ou CANCELLED. **InteractionView** contient id, senderId, senderDisplayName, receiverId, receiverDisplayName, bloodRequestId (nullable), type, status, message (nullable), createdAt et updatedAt. Ce DTO est limité aux participants et ne projette ni le profil ni l’annonce.

| Méthode et route | Succès et DTO | Cas propres |
| --- | --- | --- |
| POST /api/interactions | 201 InteractionView, PENDING | 400 SELF_INTERACTION, 404 NOT_FOUND (cible ou annonce inaccessible), 409 DUPLICATE_INTERACTION ou INTERACTION_NOT_ALLOWED. |
| GET /api/interactions?direction=received | 200 Page<InteractionView> | direction obligatoire, page et size facultatifs, receiverId issu du compte. |
| GET /api/interactions?direction=sent | 200 Page<InteractionView> | direction obligatoire, page et size facultatifs, senderId issu du compte. |
| PATCH /api/interactions/{id}/status | 200 InteractionView | 404 NOT_FOUND pour tiers, 403 FORBIDDEN pour action réservée à l’autre participant, 409 INVALID_TRANSITION ou INTERACTION_NOT_ALLOWED (C05). |

| Requête | Corps JSON | Réponse JSON |
| --- | --- | --- |
| POST /api/interactions (sollicitation) | `{"type":"SOLICITATION","receiverId":7,"message":"Pouvez-vous m’aider ?"}` | `{"id":80,"senderId":12,"senderDisplayName":"Samir","receiverId":7,"receiverDisplayName":"Nora","bloodRequestId":null,"type":"SOLICITATION","status":"PENDING","message":"Pouvez-vous m’aider ?","createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z"}` |
| POST /api/interactions (offre) | `{"type":"OFFER","bloodRequestId":41}` | `{"id":81,"senderId":7,"senderDisplayName":"Nora","receiverId":12,"receiverDisplayName":"Samir","bloodRequestId":41,"type":"OFFER","status":"PENDING","message":null,"createdAt":"2026-12-08T09:10:00Z","updatedAt":"2026-12-08T09:10:00Z"}` |
| GET /api/interactions?direction=received&size=1 | — | `{"items":[{"id":81,"senderId":7,"senderDisplayName":"Nora","receiverId":12,"receiverDisplayName":"Samir","bloodRequestId":41,"type":"OFFER","status":"PENDING","message":null,"createdAt":"2026-12-08T09:10:00Z","updatedAt":"2026-12-08T09:10:00Z"}],"page":0,"size":1,"totalElements":1,"totalPages":1}` |
| GET /api/interactions?direction=sent&size=1 | — | `{"items":[{"id":80,"senderId":12,"senderDisplayName":"Samir","receiverId":7,"receiverDisplayName":"Nora","bloodRequestId":null,"type":"SOLICITATION","status":"PENDING","message":"Pouvez-vous m’aider ?","createdAt":"2026-12-08T09:00:00Z","updatedAt":"2026-12-08T09:00:00Z"}],"page":0,"size":1,"totalElements":1,"totalPages":1}` |
| PATCH /api/interactions/81/status | `{"status":"ACCEPTED"}` | `{"id":81,"senderId":7,"senderDisplayName":"Nora","receiverId":12,"receiverDisplayName":"Samir","bloodRequestId":41,"type":"OFFER","status":"ACCEPTED","message":null,"createdAt":"2026-12-08T09:10:00Z","updatedAt":"2026-12-08T09:20:00Z"}` |

## Modération — Anas

**ReportWrite.** targetType, targetId, reason obligatoires. **ReportView** contient id, reporterId, targetType, targetId, reason, status et createdAt. **ReportStatusPatch** contient status requis, RESOLVED ou DISMISSED. **ModerationVisibilityPatch** contient moderatedHidden requis. **AccountStatusPatch** contient accountStatus requis, ACTIVE ou SUSPENDED. **DonorModerationView** contient userId et moderatedHidden. **RequestModerationView** contient id et moderatedHidden. **AccountModerationView** contient id et accountStatus. Les vues retournent l’état résultant. Masquage et suspension sont réversibles et répéter la même demande est sans effet sur les autres données.

| Méthode et route | Succès et DTO | Cas propres |
| --- | --- | --- |
| POST /api/reports | 201 ReportView, PENDING | USER actif, cible accessible selon C06, sinon 404 NOT_FOUND. |
| GET /api/admin/reports | 200 Page<ReportView> | Filtres facultatifs status, page, size. |
| PATCH /api/admin/reports/{id}/status | 200 ReportView | 404 NOT_FOUND, 409 INVALID_TRANSITION si déjà final. |
| PATCH /api/admin/donors/{userId}/visibility | 200 DonorModerationView | 404 NOT_FOUND si absent, cible accessible à ADMIN même lorsqu’elle est déjà masquée. |
| PATCH /api/admin/requests/{id}/visibility | 200 RequestModerationView | 404 NOT_FOUND si absente, cible accessible à ADMIN indépendamment du statut et de la visibilité. |
| PATCH /api/admin/users/{id}/status | 200 AccountModerationView | 404 NOT_FOUND si absent, 403 FORBIDDEN pour une cible ADMIN (C06). |

| Requête | Corps JSON | Réponse JSON |
| --- | --- | --- |
| POST /api/reports | `{"targetType":"BLOOD_REQUEST","targetId":41,"reason":"Annonce trompeuse"}` | `{"id":20,"reporterId":7,"targetType":"BLOOD_REQUEST","targetId":41,"reason":"Annonce trompeuse","status":"PENDING","createdAt":"2026-12-08T09:30:00Z"}` |
| GET /api/admin/reports?status=PENDING&size=1 | — | `{"items":[{"id":20,"reporterId":7,"targetType":"BLOOD_REQUEST","targetId":41,"reason":"Annonce trompeuse","status":"PENDING","createdAt":"2026-12-08T09:30:00Z"}],"page":0,"size":1,"totalElements":1,"totalPages":1}` |
| PATCH /api/admin/reports/20/status | `{"status":"RESOLVED"}` | `{"id":20,"reporterId":7,"targetType":"BLOOD_REQUEST","targetId":41,"reason":"Annonce trompeuse","status":"RESOLVED","createdAt":"2026-12-08T09:30:00Z"}` |
| PATCH /api/admin/donors/7/visibility | `{"moderatedHidden":true}` | `{"userId":7,"moderatedHidden":true}` |
| PATCH /api/admin/requests/41/visibility | `{"moderatedHidden":true}` | `{"id":41,"moderatedHidden":true}` |
| PATCH /api/admin/users/12/status | `{"accountStatus":"SUSPENDED"}` | `{"id":12,"accountStatus":"SUSPENDED"}` |

### Consultation de la cible signalée

Route minimale validée dans C06. **GET /api/admin/reports/{id}/target** → 200 AdminReportTarget, 404 NOT_FOUND si le rapport ou la cible manque. ADMIN actif uniquement. Résolution via le rapport et son type. Consultation permise pour les rapports de tout statut et les cibles masquées ou suspendues. Aucun paramètre d’identité de cible accepté.

AdminReportTarget contient targetType, targetId et detail. Pour DONOR_PROFILE, detail contient displayName, bloodType, city, published, available, moderatedHidden et accountStatus. Pour BLOOD_REQUEST, detail contient requesterId, requesterDisplayName, title, bloodType, city, urgencyLevel, status, moderatedHidden et accountStatus de l’auteur. Pour USER, detail contient displayName, role et accountStatus. Lire les valeurs courantes. Omettre les coordonnées, identifiants Clerk, positions et champs libres de la cible. Impact structurel limité à un DTO et une lecture, sans migration ni effet de bord.

Exemple pour GET /api/admin/reports/20/target.

```json
{"targetType":"BLOOD_REQUEST","targetId":41,"detail":{"requesterId":12,"requesterDisplayName":"Samir","title":"Recherche de donneurs","bloodType":"O_POS","city":"Rabat","urgencyLevel":"URGENT","status":"OPEN","moderatedHidden":false,"accountStatus":"ACTIVE"}}
```

## Partage après acceptation

Sur une interaction ACCEPTED, chaque participant peut choisir de partager ses propres coordonnées saisies explicitement. Le consentement est propre à cette interaction. La lecture n’est possible qu’entre les deux participants actifs. Aucun partage automatique à l’acceptation ni copie des contacts du profil ou de l’annonce. Aucun contact partagé dans les listes d’interactions ou les vues ADMIN. Les trois routes répondent avec Cache-Control: no-store. L’interface efface les coordonnées affichées au retrait, à la sortie du détail ou au changement de session, puis relit le serveur lors d’une réouverture. Le retrait coupe l’accès futur et ne peut effacer une copie déjà prise par le destinataire.

| Route | Corps et succès | Autorisation et erreurs |
| --- | --- | --- |
| PUT /api/interactions/{id}/contact-share | ContactShareWrite avec consent **true** obligatoire et phone ou contactEmail valide. Remplace le partage propre. 204 sans corps. | Participant actif avec autre participant actif et interaction ACCEPTED. 404 NOT_FOUND pour tiers ou absence. 409 INVALID_TRANSITION avant acceptation, INTERACTION_NOT_ALLOWED si l’autre compte est suspendu. |
| GET /api/interactions/{id}/contact-share | 200 ContactShareView avec fromUserId et phone et/ou contactEmail. Retourne uniquement le partage de l’autre participant. | Deux participants actifs, interaction ACCEPTED. 404 NOT_FOUND pour tiers, absence de partage actif ou suspension de l’autre compte. 409 INVALID_TRANSITION avant acceptation. |
| DELETE /api/interactions/{id}/contact-share | 204 sans corps, même si le partage propre est absent. | Participant actif, y compris si son interlocuteur est suspendu. 404 NOT_FOUND pour tiers ou absence et 409 INVALID_TRANSITION avant acceptation. |

Exemples sur l’interaction acceptée 81. Le donneur 7 envoie le PUT, le demandeur 12 effectue le GET, le donneur 7 retire ensuite son partage avec DELETE.

| Requête | Corps JSON | Réponse |
| --- | --- | --- |
| PUT /api/interactions/81/contact-share | `{"consent":true,"contactEmail":"contact@example.test"}` | 204 |
| GET /api/interactions/81/contact-share | — | `{"fromUserId":7,"contactEmail":"contact@example.test"}` |
| DELETE /api/interactions/81/contact-share | — | 204 |

Le contrôle et l’écriture utilisent les transactions du modèle, avec verrous de compte puis interaction. Les mises à jour et retraits sont sérialisés par interaction. Prévenir une réémission automatique d’un PUT après retrait. Une suspension rend le partage inaccessible. Purger les partages impliquant le compte au moment de sa suspension, dans la même transaction. Après réactivation, tout nouveau partage exige un nouveau consentement. Aucune permission de messagerie n’est ajoutée.

P1 n’ajoute aucune route à ce contrat. La recherche par rayon et les notifications auront leurs propres décisions et exemples après C07.
