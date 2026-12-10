# Recette à exécuter après l’implémentation

## Préparer l’environnement de test

- Deux bases locales distinctes, une par développeur, et des schémas de test jetables sur MySQL 8. Reprendre les variables et l’instance Clerk de développement du [guide identité](../001-user-auth/quickstart.md). Préparer deux USER actifs, un USER suspendu et un ADMIN de test via le mécanisme opérateur existant.
- Préparer des fixtures synthétiques alignées sur le [contrat API](contracts/api.md), avec et sans consentement. Garder les données et jetons de test hors Git. Ordre de lancement, depuis le dépôt, avec l’environnement local déjà configuré.

```powershell
Set-Location backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Dans un autre terminal.

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run test -- --run
npm.cmd run lint
npm.cmd run build
npm.cmd run dev
```

## Scénarios et preuves attendues

Sur les deux dashboards, vérifier que chaque raccourci ouvre l’écran du bon espace et que les résumés éventuels réutilisent les listes existantes. Vérifier aussi que les noms d’affichage sont issus de User et figurent uniquement dans les projections autorisées.

| Recette | Action | Résultat à vérifier |
| --- | --- | --- |
| R01 — Compte | En Clerk de développement, ouvrir une session, terminer l’onboarding, créer du contenu métier, basculer dans les deux sens, se déconnecter puis ouvrir un second compte. Rejouer jeton invalide, email non vérifié, onboarding incomplet et suspension avec fixtures. | Codes du contrat identité. Même User et données après bascule. Requêtes annulées et aucune vue du premier compte affichée au second. Contrôler également accueil, navigation publique et formulaires Clerk. |
| R02 — Donneurs | Deux PUT initiaux concurrents, puis modifier groupe et ville, retirer le partage, masquer, rendre indisponible, masquer en admin et suspendre. Lire liste et détail avec un second compte après chaque changement, puis rétablir les drapeaux. | Un unique profil. Contact direct avec consentement, aucun contact privé tiers après retrait. Les filtres et totaux excluent les cibles non visibles. Les masquages et l’indisponibilité restent indépendants. |
| R03 — Annonces | Créer plusieurs annonces valides, une sans centre, une avec partage explicite. Tester filtres, page vide, PUT propriétaire, GET tiers, PUT tiers et données invalides. | Publication immédiate et propriété vérifiée. Coordonnées privées omises dans les réponses tierces. DTO, erreurs et filtres cohérents. |
| R04 — Interactions | Rejouer les deux formes avec différents modes, les deux directions, les trois transitions, l’auto-ciblage, un tiers, une cible suspendue et les essais sur états finaux. Clore une annonce avec une interaction PENDING, une finale et une interaction sans annonce. | Identité issue du serveur, contrôles et états conformes. Aucune réservation créée. Seule l’interaction liée PENDING est annulée. |
| R05 — Concurrence MySQL | Déclencher en transactions concurrentes doublons avec et sans annonce, acceptation contre annulation, proposition contre clôture, modification contre masquage et suspension contre mutation. Simuler un échec pendant la clôture. | Une seule ligne PENDING par clé, au plus une décision finale et aucun état intermédiaire après rollback. Vérifier les lignes et les réponses des deux appels. |
| R06 — Modération | Signaler chaque type, vérifier que USER ne lit pas la file ADMIN. Traiter, masquer et réafficher, suspendre et réactiver. Tester une cible inaccessible. | Contrôles de rôle, état du rapport indépendant de la cible, choix propriétaire préservés, compte exclu immédiatement des réponses suivantes selon les prédicats. |
| R07 — Contrats | Alimenter les écrans avec les exemples validés, comparer à des réponses Spring sur les mêmes fixtures, tester codes et variantes owner/tiers, et vérifier chaque enum dans Java, SQL, TypeScript et JSON. | Aucun champ obligatoire manquant. Coordonnées privées ou identifiants Clerk absents des projections tierces et de modération. Pagination, filtrage et codes d’erreur identiques côté frontend et backend. |
| R08 — Flyway | Appliquer V1–V5 sur base vierge. Sur une autre base de test arrêtée à V1, créer des comptes témoins, poursuivre jusqu’à V5 puis valider Flyway et Hibernate. | Ordre V1–V5, checksum V1 stable, redémarrage sans migration répétée, comptes intacts et contraintes MySQL actives. |
| R09 — P1 | Après C07, vérifier cas à l’intérieur, à la limite et à l’extérieur du rayon puis notification ciblée, lecture et accès tiers. | Absence de position précise en sortie. Ciblage et états de lecture conformes au futur contrat et isolés par destinataire. |

Compléments R04 et R06. Tester avec deux participants et un tiers l’acceptation sans divulgation, le consentement séparé, le retrait, la suspension et la réactivation. Pour la modération, ouvrir la cible via le rapport avec ADMIN, y compris une cible masquée, puis vérifier l’absence de coordonnées et d’identifiant Clerk et le refus pour USER.

Anas exécute les parcours de Yahya et Yahya ceux d’Anas. Consigner commit testé, commandes, jeux de données synthétiques, résultat et anomalies. Aucun résultat d’exécution applicative ne fait partie de la phase documentaire.
