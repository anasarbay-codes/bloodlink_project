# Recherche et décisions à valider

**Revue locale** 2026-12-08. Les décisions métier de la V2 proviennent du cadrage du binôme. C01 à C07, T01 et G01 sont validées. Le partage volontaire après acceptation et la consultation administrative minimale des cibles signalées sont également validés.

## Constats d’intégration

| Domaine | Décision et raison | Alternative examinée |
| --- | --- | --- |
| Identité | Réutiliser LocalAccountGuard, le User existant et les projections DTO. La chaîne de sécurité distingue déjà les espaces USER et ADMIN. | Un second compte ou une permission fondée sur le mode dupliquerait la décision d’accès. |
| Persistance | MySQL/InnoDB, contraintes relationnelles et transactions au niveau des services. Le verrou de l’annonce sérialise sa clôture et ses interactions. | Une lecture seule avant création laisse passer deux insertions simultanées. |
| Client | Réutiliser React Router, le thème et le cycle de session d’ApiAuthBridge et AuthBoundary. Lovable sert de référence visuelle. | Les mocks Lovable appliquent des règles divergentes, notamment sur la visibilité et le centre obligatoire. |
| Git | Préparer une base applicative ciblée depuis la référence commune confirmée. Anas est déjà intégré dans l’historique local de Yahya. | Une fusion intégrale vers la branche de livraison importe aussi les fichiers de travail. |

## Registre des décisions validées

| ID | Décision validée |
| --- | --- |
| C01 | Contrat strict et IDs numériques sûrs. Ajouter les noms d’affichage issus de User aux vues donneur, annonce et interaction. |
| C02 | Disponibilité explicite au premier PUT puis conservée si omise. Le frontend soumet le formulaire complet. Coordonnée omise effacée, consentement omis à false et partage conditionné à une coordonnée valide. |
| C03 | Édition des annonces OPEN uniquement, historique propriétaire, vues tierces filtrées, états finaux définitifs et annulation atomique des interactions liées en attente. |
| C04 | Sollicitation d’un donneur visible, annonce associée accessible et appartenant à l’expéditeur. Offre possible malgré l’indisponibilité ou le masquage volontaire, interdite après masquage administratif. Destinataire calculé, auto-ciblage interdit. Après acceptation, partage facultatif, explicite et révocable. |
| C05 | Une PENDING par clé, doublon en 409, renvoi après état final, historique privé. La suspension bloque création et acceptation. Le participant actif conserve ses droits de refus ou d’annulation. |
| C06 | Vue minimale des cibles signalées pour ADMIN. Rapports finaux, modération séparée du traitement du rapport et suspension limitée aux comptes USER. |
| C07 | Notifications, rayon et localisation après réalisation et recette du P0. Carte facultative et reportée. |
| T01 | Yahya porte tous les écrans REQUESTER, dont l’annuaire. Anas porte tous les écrans DONOR, dont la consultation des demandes. Voir les [tâches](tasks.md). |
| G01 | Base applicative commune vérifiée, UI Anas ciblée, fondation et PR de modules séparées. Vérifier le distant avant synchronisation. V2, documents personnels et Spec Kit restent dans work_yahya. Partager les documents communs avec Anas sans imposer leur intégration dans main. |

Le [mécanisme de partage après acceptation](contracts/api.md#partage-après-acceptation) et la vue administrative minimale font partie du contrat P0 validé.
