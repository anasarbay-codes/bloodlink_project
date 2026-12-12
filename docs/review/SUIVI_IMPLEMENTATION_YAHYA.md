# BloodLink — Suivi d’implémentation Yahya

Suivi préparé le 12 décembre 2026 pour la revue technique du P0. Référence sur `work_yahya` à la fusion d’Anas, commit `af3543c7b6e3d110310f561492689f2f2de764d7`. Le lot couvre V3/V4 et le backend BloodRequest. [Suivi Anas](../../SUIVI_BACKEND_COMMUN.md) · [Conception V2](../BloodLink_Conception_V2.md) · [Contrat API P0](../../specs/003-fondation-metier/contracts/api.md) · [Modèle de données](../../specs/003-fondation-metier/data-model.md)

## Migrations V3 et V4

| Table | Implémentation |
|---|---|
| [V3 — blood_requests](../../backend/src/main/resources/db/migration/V3__create_blood_requests.sql) | PK BIGINT générée, FK vers le propriétaire, état initial OPEN, coordonnées facultatives et partage désactivé par défaut. Contraintes sur les enums, champs obligatoires, booléens et consentement. Index propriétaire, groupe/ville/urgence et date/ID. |
| [V4 — interactions](../../backend/src/main/resources/db/migration/V4__create_interactions.sql) | PK générée, FK vers les participants et FK nullable vers l’annonce. Participants distincts et annonce obligatoire pour OFFER. Index expéditeur, destinataire et annonce/statut. La clé unique des PENDING normalise l’annonce absente à zéro. Le marqueur NULL des états finaux permet de conserver plusieurs lignes historiques et de renvoyer une interaction. |
| [V4 — interaction_contact_shares](../../backend/src/main/resources/db/migration/V4__create_interactions.sql) | PK composée interaction/utilisateur, deux FK, au moins une coordonnée non vide et index par utilisateur. La ligne matérialise le partage explicite. Sa suppression le révoque. Les droits de partage seront contrôlés par le service Interaction. |

Les FK sont sans cascade. Les dates techniques utilisent `DATETIME(6)` avec des écritures UTC. V3 dépend de V1 et V4 dépend de V1 et V3. V5 vérifie la présence des tables V3/V4 avant de créer les signalements. V1, V2 et V5 gardent les fichiers de la référence.

## Backend BloodRequest

| Fichier | Classes et méthodes principales |
|---|---|
| [BloodRequest.java](../../backend/src/main/java/com/blood/bloodlink/entity/BloodRequest.java) | Entité JPA de V3. Initialise OPEN et les dates. `replace` remplace le contenu et le consentement. `finish` enregistre le statut final et l’horodatage. Le propriétaire est immuable. La modération écrit son propre drapeau. |
| [BloodRequestRepository.java](../../backend/src/main/java/com/blood/bloodlink/repository/BloodRequestRepository.java) | `search` et `searchOwned` filtrent avant pagination. `findReadable` sélectionne le détail accessible. `lockOwned` verrouille la ligne de l’annonce du propriétaire. `cancelPendingInteractions` met à jour les seules interactions liées encore PENDING. |
| [BloodRequestDto.java](../../backend/src/main/java/com/blood/bloodlink/dto/BloodRequestDto.java) | `RequestWrite.parse`, `RequestStatusPatch.parse` et `Search.parse` valident les entrées. `RequestOwn` présente les champs du propriétaire. `RequestView` présente les champs accessibles aux tiers et projette les coordonnées sous condition de consentement. |
| [BloodRequestService.java](../../backend/src/main/java/com/blood/bloodlink/service/BloodRequestService.java) | `create`, `list`, `listOwned`, `detail`, `replace` et `finish` appliquent les règles P0. `lockOpenOwned` contrôle à nouveau le compte et l’état sous verrou avant l’écriture. |
| [BloodRequestController.java](../../backend/src/main/java/com/blood/bloodlink/controller/BloodRequestController.java) | Six routes REST disponibles avec le profil complet, raccord à la garde locale et réponses privées `Cache-Control: no-store`. |

| Endpoint | Résultat et contrôle |
|---|---|
| POST `/api/requests` | `201 RequestOwn`. Publication immédiate OPEN. Le compte authentifié devient propriétaire et le centre est facultatif. |
| GET `/api/requests` | `200 Page<RequestView>`. Groupe, ville et urgence, tri date de création puis ID décroissants. Le flux et ses totaux incluent uniquement les annonces ouvertes, non masquées et d’un compte actif. Ce filtre s’applique aussi à l’auteur dans le flux. |
| GET `/api/requests/me` | `200 Page<RequestOwn>`. Mêmes filtres et historique des annonces propres, tous statuts et visibilités. |
| GET `/api/requests/{id}` | `200 RequestOwn` pour l’auteur, `200 RequestView` pour un tiers autorisé, sinon `404 NOT_FOUND`. |
| PUT `/api/requests/{id}` | `200 RequestOwn`. Remplacement par le propriétaire d’une annonce ouverte. L’omission efface les valeurs facultatives et remet le consentement à false s’il est omis. Le drapeau administratif est conservé. |
| PATCH `/api/requests/{id}/status` | `200 RequestOwn`. OPEN peut devenir CLOSED ou CANCELLED. Une annonce finale donne `409 INVALID_TRANSITION`. Les mutations sur les ressources absentes ou tierces donnent le même `404 NOT_FOUND`. |

Spring Security valide le JWT Clerk. `LocalAccountGuard` contrôle l’email vérifié, l’onboarding, le statut et le rôle USER. DONOR et REQUESTER pilotent l’interface. Le serveur déduit l’identité de l’auteur et refuse les champs privilégiés. Les réponses tierces omettent les coordonnées absentes ou non consenties. Les projections ne contiennent ni identifiant Clerk ni position précise. Les annonces restent en historique après clôture ou annulation.

## Transactions et raccord Interaction

Une écriture verrouille le compte local, puis l’annonce lorsque celle-ci existe, dans le même ordre que la modération. La clôture contrôle OPEN sous verrou, écrit le statut final et annule les interactions liées encore PENDING dans la même transaction. Les deux écritures partagent le même horodatage UTC. Les interactions finales ou sans lien avec l’annonce sont conservées.

Le futur service Interaction devra verrouiller les comptes concernés par ID croissant, puis l’annonce et les autres ressources suivant l’ordre du modèle. Il devra revérifier l’état et la visibilité de l’annonce après acquisition du verrou et traduire la violation de la clé unique en `409 DUPLICATE_INTERACTION`. Le service devra aussi vérifier la participation, l’état ACCEPTED et le statut des comptes pour le partage, puis purger les partages concernés lors d’une suspension. [Règles de concurrence](../../specs/003-fondation-metier/data-model.md#concurrence-et-index)

## Composants communs et adaptation temporaire

- [ApiInput.java](../../backend/src/main/java/com/blood/bloodlink/dto/ApiInput.java) centralise les contrôles du téléphone, de l’email et du consentement, repris par [DonorDto.java](../../backend/src/main/java/com/blood/bloodlink/dto/DonorDto.java). BloodRequest utilise aussi les composants existants `PageQuery`, `PageResponse` et `ApiException`.
- [GlobalExceptionHandler.java](../../backend/src/main/java/com/blood/bloodlink/exception/GlobalExceptionHandler.java) ajoute les enveloppes `415 UNSUPPORTED_MEDIA_TYPE` et `500 INTERNAL_ERROR` pour `/api/requests`.
- [DonorOnlySchemaFilterProvider.java](../../backend/src/main/java/com/blood/bloodlink/config/DonorOnlySchemaFilterProvider.java) et [application-donor-only.properties](../../backend/src/main/resources/application-donor-only.properties) maintiennent le profil local à V2 avec validation Hibernate. Le filtre exclut seulement la table V3 et le contrôleur BloodRequest est hors de ce profil. Retirer l’adaptation après application autorisée de V1 à V5 dans l’environnement cible, démarrage validé par Hibernate et recette avec le profil complet.
- [BloodlinkApplicationTests.java](../../backend/src/test/java/com/blood/bloodlink/BloodlinkApplicationTests.java) inclut le test de déduplication V4 avec et sans annonce. [BloodRequestDtoTest.java](../../backend/src/test/java/com/blood/bloodlink/dto/BloodRequestDtoTest.java) et [BloodRequestIntegrationTests.java](../../backend/src/test/java/com/blood/bloodlink/BloodRequestIntegrationTests.java) couvrent les nouvelles entrées, routes, transactions et autorisations. Le [fichier de tâches](../../specs/003-fondation-metier/tasks.md) enregistre l’achèvement des migrations.

## Résultats observés et état Flyway

| Lot ou environnement | Résultat observé |
|---|---|
| V3/V4 sur MySQL 8.0.44 isolé | 37 contrôles SQL et 30 tests backend réussis. Flyway a validé V1 à V5 sur base vierge et après mises à niveau depuis V1 et V2. Les comptes et le profil témoin ont été conservés. Contrôles de concurrence, historique, FK, partage et requêtes de modération. |
| BloodRequest sur MySQL 8.0.44 isolé | 39 tests JUnit réussis, dont 9 nouveaux. Flyway et Hibernate ont validé V1 à V5 en profil complet. Le démarrage `donor-only` a également été vérifié sur un schéma arrêté à V2. Les tests utilisent des fixtures et des JWT simulés. |
| Maven | `mvn -B -nsu -q test` a échoué à résoudre le POM parent Spring Boot 4.2.0 à cause d’un refus réseau `Permission denied: getsockopt`. La validation a utilisé `javac` avec les dépendances locales et JUnit Platform en exécution directe. |
| Base locale de développement | Lors de la dernière lecture du lot BloodRequest, V1/V2 réussies et aucune entrée V3/V4/V5. |
| Ancien schéma local de test | Lors de la dernière lecture, V1/V2 réussies et V5 en échec antérieur sur une table V3 absente. Ce schéma n’a pas servi à la recette de ces lots. |

Les instances temporaires ont été arrêtées. Aucun test n’a été relancé pour ce suivi. Le processus Maven standard, la recette avec Clerk réel et la revue indépendante restent à vérifier.

## Statut Spec Kit et points de revue

- **T007 et T008** sont cochées. **T010** reste ouverte pour l’intégration formelle et la vérification par le binôme.
- **T014** est réalisé et testé côté BloodRequest. La case attend le raccord avec **T017**, notamment la course création d’interaction contre clôture. **T015** concerne le frontend REQUESTER. [Tâches](../../specs/003-fondation-metier/tasks.md)
- Le contrat indique `page ≥ 0` sans borne supérieure explicite. Le composant existant `PageQuery` utilise un entier Java signé et renvoie `400` au-delà de cette borne. Dans le domaine pris en charge, une page hors résultat retourne une liste vide.
- Le client DONOR appelle déjà `GET /api/requests`. Son type TypeScript `BloodRequest` couvre un sous-ensemble de `RequestView` et sa déclaration omet `status` et `updatedAt`. [Client métier frontend](../../frontend/src/api/bloodlink.ts)
- Le contrat P0 de cible signalée définit `{targetType,targetId,detail}`. La vue ADMIN antérieure reste plate et incomplète. La compatibilité SQL de la modération avec V3/V4 est vérifiée séparément. [Contrat de consultation administrative](../../specs/003-fondation-metier/contracts/api.md#consultation-de-la-cible-signalée)

## Notions pour la soutenance

1. Distinguer identité Clerk, rôle local et mode d’interface. Illustrer le `404` sur une tentative de modification d’une annonce tierce.
2. Comparer les projections propriétaire et tiers avec et sans consentement. Expliquer `no-store` sur les lectures privées.
3. Suivre la requête du contrôleur à la table MySQL. Expliquer les filtres en base, les totaux autorisés et le départage par ID quand deux dates de création coïncident.
4. Décrire l’ordre des verrous, la clôture atomique, le rollback vérifié et la course restant à couvrir avec le futur service Interaction.
5. Expliquer la clé unique des PENDING en présence d’une annonce nullable, le rôle de NULL pour préserver l’historique et la séparation entre intégrité SQL et autorisation métier.
6. Distinguer le démarrage V2, la validation Flyway/Hibernate à V5 et l’exécution JUnit sur une instance MySQL isolée.
