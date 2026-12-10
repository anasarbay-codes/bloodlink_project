# Spécification métier — Fondation commune BloodLink

**Date** 2026-12-08 · **Statut** fondation validée, y compris le partage après acceptation et la consultation administrative minimale.

Cette spécification précise les sections 1 et 2 de la [conception V2](../../docs/BloodLink_Conception_V2.md) pour ce lot. Le lot [authentification](../001-user-auth/spec.md) reste la référence pour l’identité et l’onboarding. Les parcours de l’ancienne spécification de coordination concernant les centres vérifiés, la préapprobation et les engagements ne s’appliquent plus à ce lot.

## Scénarios utilisateurs et tests

### US1 — Gérer un profil donneur et consulter l’annuaire · P0

Un donneur publie volontairement un profil unique, déclare sa disponibilité et choisit de partager ses coordonnées. Un utilisateur autorisé trouve les profils disponibles par groupe et ville.

1. Un compte sans profil sélectionne le mode donneur. Aucun profil n’apparaît dans l’annuaire avant la création volontaire. Si le profil créé est disponible et satisfait les règles de visibilité, il apparaît immédiatement.
2. Si le donneur masque son profil, devient indisponible, fait l’objet d’un masquage administratif ou est suspendu, le profil sort de l’annuaire. Les mêmes règles protègent l’accès à son détail.
3. Un lecteur autorisé peut contacter un donneur sans interaction préalable lorsque le donneur a autorisé explicitement le partage. Après retrait du consentement, les réponses suivantes omettent les coordonnées.
4. Une bascule dans chaque sens conserve l’identité et les données. Un utilisateur ne peut modifier le profil d’un tiers.

### US2 — Publier et gérer des annonces · P0

Un demandeur possède plusieurs annonces et les gère depuis son espace. Les utilisateurs autorisés recherchent les annonces par groupe, ville et urgence.

1. Une annonce valide apparaît immédiatement, y compris sans centre de transfusion ni coordonnées. Une saisie invalide ne crée aucune annonce.
2. Le propriétaire peut modifier son annonce et la clore ou l’annuler. La consultation des annonces d’un tiers respecte leur statut, leur modération et le statut du compte propriétaire. Seul le propriétaire peut éditer le contenu.
3. Un lecteur autorisé peut contacter le propriétaire via les coordonnées explicitement partagées sur cette annonce, sans réponse préalable à une interaction.

### US3 — Solliciter et proposer de l’aide · P0

Un demandeur sollicite un donneur, éventuellement à propos d’une annonce. Un donneur propose son aide au propriétaire d’une annonce identifiée.

1. Le participant retrouve les interactions qu’il a envoyées et reçues. Un tiers ne peut accéder à leur contenu ni en modifier l’état.
2. Le destinataire accepte ou refuse une interaction en attente. L’expéditeur peut l’annuler tant qu’elle est en attente. Les états finaux sont immuables. Après acceptation, chaque participant autorisé peut partager puis retirer ses propres coordonnées. L’acceptation seule ne les divulgue jamais.
3. Clore ou annuler une annonce annule ses interactions liées encore en attente. Les interactions finales et celles sans lien sont préservées.
4. S’auto-solliciter ou s’offrir de l’aide sur sa propre annonce est refusé. Deux envois concurrents identiques ne créent pas deux interactions en attente. En cas de concurrence entre deux transitions, une seule décision finale est enregistrée.

### US4 — Signaler et modérer après publication · P0

Un utilisateur autorisé signale un profil, une annonce ou un utilisateur. Un administrateur consulte une vue minimale de la cible signalée, traite le signalement, masque ou réaffiche une ressource, suspend ou réactive un compte.

1. Un signalement est créé en attente. Seul un administrateur actif accède à la file et aux actions de modération.
2. Un masquage est indépendant des choix du propriétaire. Une ressource n’est visible après levée du masquage que si elle satisfait encore les critères de consultation.
3. Une suspension bloque l’accès métier du compte et l’exclut des résultats concernés. La réactivation restitue l’accès selon les critères courants et conserve les données.

### US5 — Recherche par rayon et notifications internes · P1

Un utilisateur autorisé peut filtrer par rayon et recevoir des notifications internes liées aux interactions ou ciblées par zone. Un destinataire peut consulter ses propres notifications et leur état de lecture. L’interface et les réponses API protègent la position précise. Les modalités P1 restent à valider avant la conception de leur contrat.

### Cas limites transversaux

- Session absente ou invalide, email non vérifié, onboarding incomplet et compte suspendu.
- Partage sans coordonnées, retrait de consentement, coordonnées privées saisies dans un champ libre et retrait de visibilité entre liste et détail.
- Profil donneur déjà créé, numéro d’annonce inconnu ou appartenant à un tiers, cible inaccessible ou suspendue, page valide sans résultat.
- Publication et consultation en concurrence avec un masquage, création d’une interaction en concurrence avec une clôture, deux transitions simultanées.
- Date du dernier don déclarative, filtrage par groupe déclaré et acceptation d’une interaction. Ces actions n’établissent aucune éligibilité, compatibilité clinique, réservation ou réalisation de don.

## Exigences fonctionnelles

| ID | Priorité | Exigence vérifiable |
| --- | --- | --- |
| FR-01 | P0 | Utiliser un compte Clerk unique avec onboarding. Autoriser les opérations par rôle, statut et propriété. Le mode actif sélectionne l’espace et la bascule conserve les données métier. |
| FR-02 | P0 | Créer volontairement au plus un profil par compte, publié dès sa création. Permettre au propriétaire de gérer son profil, sa disponibilité et son masquage. |
| FR-03 | P0 | Afficher aux utilisateurs autorisés les profils publiés, disponibles, non masqués par la modération et appartenant à un compte actif. Appliquer les mêmes critères au détail tiers et filtrer par groupe et ville. |
| FR-04 | P0 | Permettre plusieurs annonces par compte, publiées dès validation. Permettre au propriétaire de les consulter, les modifier et les clore ou annuler. Le centre est facultatif. |
| FR-05 | P0 | Réserver la consultation des annonces aux utilisateurs autorisés. Filtrer par groupe, ville et urgence, avec exclusion des comptes suspendus. |
| FR-06 | P0 | Limiter la divulgation des coordonnées aux ressources accessibles et aux champs dont le partage explicite a été autorisé. Le partage est désactivé par défaut. Le contact direct est possible sans interaction préalable. Après acceptation, permettre un partage distinct, explicite et révocable entre participants, sans divulgation automatique. |
| FR-07 | P0 | Permettre une sollicitation vers un donneur visible avec annonce facultative accessible appartenant à l’expéditeur. Permettre une offre vers le propriétaire de l’annonce obligatoire depuis un profil donneur existant, y compris indisponible ou masqué volontairement. Le masquage administratif interdit l’offre. Identifier l’auteur via la session et refuser toute interaction avec soi-même. |
| FR-08 | P0 | Donner accès aux listes d’interactions envoyées et reçues selon le compte connecté. Réserver l’acceptation et le refus au destinataire et l’annulation à l’expéditeur quand l’interaction est en attente. Rendre les états finaux immuables. |
| FR-09 | P0 | Annuler les interactions liées encore en attente à la clôture ou à l’annulation d’une annonce. Prévenir les doublons et les transitions concurrentes invalides. |
| FR-10 | P0 | Permettre le signalement des profils, annonces et utilisateurs. Réserver à l’administrateur actif la consultation minimale des cibles signalées, le traitement des signalements, le masquage des ressources et la gestion de la suspension. |
| FR-11 | P0 | Garder le centre et la date de dernier don déclaratifs. Exclure les processus médicaux, réservations, justificatifs et confirmations médicales. |
| FR-12 | P0 | Protéger les données privées, les identifiants Clerk et les positions précises. Paginer les listes et garantir l’isolation après déconnexion ou changement de compte. |
| FR-13 | P1 | Prévoir la recherche par rayon et des coordonnées facultatives. Préserver la confidentialité des positions précises. |
| FR-14 | P1 | Prévoir les notifications internes liées aux interactions et le ciblage géographique. Réserver la lecture à leur destinataire. |

### Entités principales

Compte existant, profil donneur, annonce de demande de sang, interaction, signalement et notification interne (P1). Le [modèle de données](data-model.md) détaille les relations et invariants.

## Critères de réussite

- **SC-01** — Une recette à deux comptes démontre l’inscription, l’onboarding, la bascule dans les deux sens et la déconnexion. L’identité et les données persistent et aucune donnée du compte précédent ne s’affiche au second.
- **SC-02** — Les scénarios de découverte vérifient dans chaque liste et détail la concordance visibilité, filtres, statut du compte et consentement, y compris après retrait. Une annonce valide sans centre apparaît dans les résultats.
- **SC-03** — Tous les scénarios d’actions interdites échouent sans mutation ni divulgation. Les cas concurrents produisent au plus une interaction en attente par clé convenue et aucune transition interdite.
- **SC-04** — Les deux développeurs vérifient les parcours de l’autre sur le même contrat, avec réussite des vérifications DTO/mocks et application ordonnée de V1 à V5 sur base de test.
- **SC-05** — Pour la recette P1, une recherche par rayon classe correctement les cas de part et d’autre de la limite retenue, les résultats n’exposent pas les positions précises et un tiers ne peut consulter les notifications du destinataire.

## Hypothèses et périmètre

- Le P0 est le socle de la démonstration du 11 décembre 2026. Rayon et notifications sont P1. Carte et statistiques P2 sont reportées.
- Les décisions communes sont consignées dans le [registre](research.md).
