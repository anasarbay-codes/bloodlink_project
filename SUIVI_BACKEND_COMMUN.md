# BloodLink — Travail réalisé sur le backend commun

Branche de travail `work_Anas` · 10 décembre 2026

## Types métier

| Fichier | Travail réalisé |
| --- | --- |
| [BloodType.java](backend/src/main/java/com/blood/bloodlink/enums/BloodType.java) | Défini les huit groupes sanguins avec les valeurs du contrat. |
| [UrgencyLevel.java](backend/src/main/java/com/blood/bloodlink/enums/UrgencyLevel.java) | Défini les niveaux `NORMAL` et `URGENT`. |
| [RequestStatus.java](backend/src/main/java/com/blood/bloodlink/enums/RequestStatus.java) | Défini les statuts d’annonce `OPEN`, `CLOSED` et `CANCELLED`. |
| [InteractionType.java](backend/src/main/java/com/blood/bloodlink/enums/InteractionType.java) | Ajouté les types `SOLICITATION` et `OFFER`. |
| [InteractionStatus.java](backend/src/main/java/com/blood/bloodlink/enums/InteractionStatus.java) | Ajouté les statuts `PENDING`, `ACCEPTED`, `REJECTED` et `CANCELLED`. |
| [ReportTargetType.java](backend/src/main/java/com/blood/bloodlink/enums/ReportTargetType.java) | Ajouté les cibles `DONOR_PROFILE`, `BLOOD_REQUEST` et `USER`. |
| [ReportStatus.java](backend/src/main/java/com/blood/bloodlink/enums/ReportStatus.java) | Ajouté les statuts `PENDING`, `RESOLVED` et `DISMISSED`. |

## Pagination commune des listes

- [PageQuery.java](backend/src/main/java/com/blood/bloodlink/dto/PageQuery.java) valide les paramètres d’entrée et prépare la pagination Spring. La première page est `0`, la taille par défaut est `20` et la taille autorisée va de `1` à `100`. La classe rejette les paramètres inconnus ou répétés. Le tri décroissant utilise la date de création, puis l’identifiant pour départager les éléments créés à la même date.
- [PageResponse.java](backend/src/main/java/com/blood/bloodlink/dto/PageResponse.java) convertit une page Spring en réponse JSON commune avec `items`, `page`, `size`, `totalElements` et `totalPages`.

Ces DTO seront branchés aux endpoints de liste lors de leur implémentation.

## Vérifications effectuées

- La compilation du backend et des tests a réussi.
- [PageQueryTest.java](backend/src/test/java/com/blood/bloodlink/dto/PageQueryTest.java) couvre les valeurs par défaut, le tri, le rejet des paramètres invalides et le format d’une page vide. Les quatre tests passent.
- Le dernier lancement a compté **21 tests réussis sur 22**. MySQL a refusé la connexion du compte `bloodlink_test`, ce qui a bloqué le démarrage du test d’intégration avec la base de données.
