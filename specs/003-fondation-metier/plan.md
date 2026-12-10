# Plan technique — Fondation commune BloodLink

**Date** 2026-12-08 · **Branche Git inspectée** work_yahya à b265808.  
[Spécification](spec.md) · [Diagnostic et décisions](research.md) · [Modèle](data-model.md) · [Contrat](contracts/api.md) · [Recette](quickstart.md) · [Tâches](tasks.md)

## Synthèse et contexte technique

Le P0 ajoute quatre modules au monolithe. Donneurs et modération sont sous responsabilité d’Anas. Annonces et interactions sont sous responsabilité de Yahya. Ils partagent le modèle utilisateur, les enums, le contrat, le client authentifié et le cadre UI. Yahya possède le dashboard REQUESTER, l’annuaire, la création, Mes annonces et Mes interactions REQUESTER. Anas possède le dashboard DONOR, la consultation des demandes, Mon profil donneur et Mes interactions DONOR. Les équipes partent des fixtures du contrat avant les raccords API et navigation. Yahya conduit le lot notifications P1. Anas adapte l’annuaire au rayon en P1, en coordination avec Yahya pour les annonces et le ciblage.

Backend Spring Boot, Java cible 17, Spring Security OAuth2 Resource Server, Spring Data JPA, MySQL 8 et Flyway. Frontend React/TypeScript/Vite, React Router, Clerk, TanStack Query et Axios. Configuration P0 conforme au dépôt. Les nouveaux parcours sont contrôlés côté serveur. La démonstration cible le 11 décembre 2026.

## Contrôle de la constitution

| Principe | Avant conception | Après conception |
| --- | --- | --- |
| I — MVP borné | Modules identité et site public existent. Le périmètre métier a été validé dans le cadrage. | P0 en REST. Rayon et notifications différés en P1. Carte et statistiques en P2. |
| II — Identité et droits | SecurityConfig, LocalAccountGuard et UserService existent. Rôle et statut sont lus côté base. | Les routes réutilisent les politiques existantes. Propriété, accessibilité et transitions contrôlées par les services. Clause de test indépendante du mode actif. |
| III — Unicité et intégrité | V1 porte l’unicité Clerk. Le switch modifie le mode. | PK partagée donneur, FK, modifications ciblées et verrouillage des interactions. V1 préservée. |
| IV — Confidentialité | Cache et client liés à la session. CORS et validation Clerk en place. | Projections dédiées, no-store et invalidation après changement de visibilité ou de consentement. Pas de nouvelle gestion de secrets ou de JWT côté client. |
| V — Validation | Tests existants sur compte, routes, auth et page publique. | Recettes Clerk, MySQL 8, concurrence, confidentialité, isolation et tests croisés prévus dans les tâches. Résultats à constater après implémentation. |

Les décisions D01–D08 du [lot identité](../001-user-auth/spec.md) restent applicables. Aucun écart de conception imposant un amendement n’a été identifié.

## Structure technique

- Backend sous `backend/src/main/java/com/blood/bloodlink/`. Réutiliser les conventions controller, dto, entity, repository, service, enums et exception. Les nouveaux contrôleurs appellent les guards existants pour les droits et les services pour les opérations. Mapper explicitement les DTO. La visibilité, les filtres et les totaux sont appliqués dans les requêtes, jamais en filtrant seulement une page déjà lue.
- Frontend sous `frontend/src/`. Yahya expose un client métier à partir de `api/axios.ts` à travers `auth/ApiAuthBridge.tsx`. Moment de récupération du jeton, signal d’annulation, nettoyage du QueryClient, gestion de refus et comportement des trois routes de compte restent ceux de l’identité. Les requêtes privées sont annulées et le cache purgé après déconnexion ou changement d’identité. Les événements métier invalident les vues concernées. Traiter les refus de détail en effaçant les données privées correspondantes. Le mode actif change la navigation et non les permissions serveur.
- Anas prépare le shell privé autour des vues métier, à l’intérieur de la frontière `AuthBoundary` déjà utilisée par `/account`. Conserver les entrées publiques `/`, `/sign-in/*`, `/sign-up/*` ainsi que le parcours onboarding de `/account`. Réutiliser composants et thème existants. Définir le manifeste de routes avec Yahya avant de brancher les écrans. Prévoir états chargement, absence de résultats, erreur et refus, libellés de contrôle et navigation clavier.
- Référence Lovable dans `../bloodlink-ui-reference/`. Examiner compositions annuaire, formulaires, interactions et tableau de bord. Traduire vers React Router et styles existants. Les wrappers TanStack, le contexte simulé, les données statiques et les règles des mocks restent dans la référence. Les tests futurs utilisent les fixtures du contrat BloodLink.

### Propriétaires des fichiers communs envisagés

| Surface commune | Responsable unique de l’écriture | Interface avec l’autre développeur |
| --- | --- | --- |
| `docs/BloodLink_Conception_V2.md`, `specs/003-fondation-metier/` | Yahya | Anas valide les contrats et les choix de ses lots. |
| `backend/…/enums/` pour les sept enums métier, `frontend/src/types/bloodlink.ts` prévu | Yahya | Anas consomme les valeurs communes. Les enums d’identité existants sont préservés. |
| `frontend/src/api/axios.ts`, `frontend/src/auth/ApiAuthBridge.tsx` et raccord session `AuthBoundary.tsx` | Yahya | Se coordonner avec Anas pour transmettre le client et les vues privées au shell. |
| `frontend/src/routes/AppRoute.tsx`, `frontend/src/pages/AccountSpace.tsx`, layouts, navigation, `components/common/`, `styles/theme.css` et `hooks/useTheme.ts` | Anas | Yahya fournit les écrans et les entrées de parcours requester. |
| Gestion de la modération, mise à jour ciblée dans `UserRepository.java` si nécessaire | Anas | Yahya vérifie l’absence de régression identité et les courses avec les écritures annonces/interactions. |
| Sécurité et gestion d’erreur partagées, si un raccord est nécessaire | Yahya | Anas fournit les besoins ADMIN et vérifie les codes. Les gardes et politiques d’identité restent en vigueur. |

Chaque développeur ajoute ses composants d’écran et ses contrôleurs dans son module. Yahya prend le service d’interactions et les écrans REQUESTER. Anas développe les écrans DONOR et les CTA OFFER à partir du contrat partagé. Les dashboards utilisent les routes existantes. Les deux relisent les tests transversaux.

## Stratégie des migrations

| Ordre | Fichier réservé | Responsable | Dépendance |
| --- | --- | --- | --- |
| 1 | V1__create_users.sql | Historique identité | Déjà présent. Garder le fichier et son checksum. |
| 2 | V2__create_donor_profiles.sql | Anas | V1, enums et modèle commun. |
| 3 | V3__create_blood_requests.sql | Yahya | V1. Réserver l’ordre du lot malgré l’indépendance logique vis-à-vis de V2. |
| 4 | V4__create_interactions.sql | Yahya | V1, V3. L’éligibilité donneur en service dépend aussi de V2. Inclure le stockage validé du partage après acceptation dans V4 avant son application. |
| 5 | V5__create_reports.sql | Anas | V1. Les cibles sont validées dans les services une fois V2 et V3 disponibles. |
| 6 | V6__create_notifications.sql | Yahya · P1 | V1, P0 validé et décision C07. |

Prévoir V2 à V5 sur la fondation intégrée, dans une séquence testée complète. Quand une branche locale dispose d’un sous-ensemble, utiliser une base de développement jetable dédiée. Recréer une base de test propre pour l’ordre complet, sans introduire de politique out-of-order. Les développeurs utilisent des bases locales séparées. Valider une installation vierge et la mise à niveau d’une base de test arrêtée à V1 avec comptes témoins. Contrôler Flyway, la validation Hibernate et le maintien des données et protections. Une correction après application revient dans une nouvelle migration. Les colonnes de rayon feront l’objet d’une migration additive P1 distincte, numéro à réserver à ce moment-là. Voir la [recette](quickstart.md).

## Stratégie Git

### État constaté

| Référence locale | Commit | Constat |
| --- | --- | --- |
| HEAD de work_yahya | b265808 | Arbre initial propre. 7 commits d’avance sur origin/work_yahya. |
| origin/work_yahya | 1a7edd38 | Référence annoncée. |
| origin/work_Anas | f510f693 | Ancêtre de HEAD. Les arbres frontend et backend de ce commit et de HEAD sont identiques. |
| origin/main | f163d476 | Référence annoncée. Base locale commune avec origin/work_Anas. |
| main locale | e792d53 | 2 commits derrière origin/main, d’après les références locales. |

Le contrôle réseau par git ls-remote a échoué sur la connexion à GitHub. Les constats portent sur les références déjà présentes. Aucun AGENTS.md applicable ni hook .specify/extensions.yml trouvé. Les scripts Spec Kit PowerShell sont disponibles. Le lot a été sélectionné par SPECIFY_FEATURE_DIRECTORY avec SPECIFY_FEATURE_NO_PERSIST pour conserver la sélection personnelle du lot identité.

### Séquence proposée après validation et autorisation Git

1. Vérifier GitHub et les écarts avec les références locales avant toute synchronisation. Confirmer le commit de la base applicative commune. Partager avec Anas les documents communs nécessaires. La V2, les documents personnels et Spec Kit restent dans work_yahya, sans intégration documentaire obligatoire dans main.
2. Depuis cette base de livraison, préparer une PR UI commune qui transfère uniquement le delta applicatif et les tests d’Anas. Inspecter le diff frontend de l’accueil et de Clerk, y compris config et lockfile, et écarter du transfert les fichiers personnels. Sur work_yahya, le delta est déjà présent. Vérifier accueil, thème, navigation, Clerk et onboarding dans la base candidate.
3. Préparer la PR de fondation métier sur la base UI revue. Rassembler les contributions V2–V5 des propriétaires dans cette PR et vérifier leur application ensemble. Les écrans de modules peuvent avancer avec les mocks compatibles pendant cette préparation. Les deux développeurs relisent le contrat, les types, le client et les migrations.
4. Dériver les branches de développement de la fondation approuvée. Préparer des PR séparées profils et modération (Anas), annonces et interactions (Yahya), et écrans selon T01. Cibler la base qui contient leurs dépendances, puis la branche de livraison lorsque ces dépendances sont intégrées. Confirmer les écarts via tests croisés et diff de PR avant fusion.
5. Conserver la documentation personnelle, la configuration de travail et les spécifications existantes dans work_yahya. Comparer le contenu de chaque PR à sa cible. Après P0, reprendre rayon et notifications sur une base validée.

### Maîtrise de la complexité

Les contraintes de concurrence et de confidentialité s’appliquent dans les services, DTO et migrations du monolithe. Les interactions gardent une synchronisation transactionnelle en P0. Le canal temps réel et le ciblage P1 attendent leur décision de conception.
