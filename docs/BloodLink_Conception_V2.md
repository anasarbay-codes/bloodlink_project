# BloodLink — Cahier de conception fonctionnelle et technique, V2

> Section 1 validée par un membre du binôme. Validation finale en équipe en attente.

## 1. Contexte et périmètre

### 1.1 Contexte et problématique

Une personne qui recherche des donneurs de sang doit pouvoir faire connaître son besoin et trouver des volontaires dans la zone concernée. De leur côté, les donneurs doivent pouvoir choisir s’ils souhaitent être visibles, indiquer leur disponibilité et décider quelles coordonnées ils partagent. Ce besoin de mise en relation concerne aussi bien les demandes urgentes que les demandes non urgentes.

### 1.2 Présentation de BloodLink

BloodLink est une plateforme de mise en relation entre donneurs volontaires et demandeurs de sang. Le MVP prévoit deux moyens de se trouver : un annuaire de donneurs dont la publication du profil est volontaire et des annonces de demandes de sang que les utilisateurs peuvent publier et consulter. Un même compte, authentifié avec Clerk, permet de basculer entre les modes `DONOR` et `REQUESTER`.

La plateforme facilite le contact et la coordination. Le processus médical et la réalisation du don se déroulent entièrement en dehors de BloodLink.

### 1.3 État initial du projet

L’état ci-dessous a été constaté dans le dépôt sur la branche `chore/setup-speckit`, au commit `c283782`, par inspection des sources et des dépendances déclarées.

| Élément | État constaté dans le dépôt |
| --- | --- |
| Frontend | Squelette React, TypeScript et Vite avec un écran de démonstration et un client Axios. |
| Authentification | La dépendance `@clerk/react` est déclarée. Le point d’entrée frontend ne monte pas de fournisseur Clerk et les classes de sécurité et de JWT inspectées côté serveur sont des squelettes. Aucun parcours d’authentification Clerk opérationnel n’a été constaté. |
| Backend | Squelette Java et Spring Boot, avec des dépendances déclarées pour la persistance, la sécurité et les API web. Aucun contrôleur REST, service métier, dépôt de persistance ou entité métier n’a été trouvé dans les sources Java. |
| Fonctionnalités métier | Aucun parcours BloodLink implémenté n’a été constaté pour les modes du compte, l’annuaire, les annonces, les interactions, la recherche, les notifications ou la modération. Ces fonctionnalités relèvent du périmètre cible décrit ci-dessous. |

Cette inspection a été réalisée sans compilation ni exécution. Les dépendances déclarées indiquent la structure du projet. Leur fonctionnement et leur compatibilité restent à vérifier.

### 1.4 Objectifs principaux

- Faciliter la recherche de donneurs volontaires ou d’annonces dans la zone concernée, que la demande soit urgente ou non.
- Permettre à chacun de donner ou de demander du sang avec le même compte.
- Donner aux donneurs la maîtrise de leur visibilité, de leur disponibilité et du partage de leurs coordonnées.
- Faciliter les échanges par le contact direct, les sollicitations et les propositions d’aide, tout en protégeant les données personnelles et de santé.

### 1.5 Périmètre du MVP

Les fonctionnalités suivantes sont prévues pour le MVP.

| Domaine | Fonctionnalités prévues |
| --- | --- |
| Compte | Authentification avec Clerk et bascule entre les modes `DONOR` et `REQUESTER` depuis un compte unique. |
| Annuaire | Publication volontaire du profil donneur et gestion de sa visibilité et de sa disponibilité. Prise en compte de la date du dernier don déclarée par le donneur, selon des règles restant à vérifier. |
| Annonces | Publication et consultation de demandes de sang urgentes ou non urgentes. |
| Recherche | Recherche par groupe sanguin, ville et rayon kilométrique, sans suivi GPS permanent. |
| Contact et interactions | Contact direct via les coordonnées volontairement partagées, sans acceptation préalable obligatoire. En parallèle, possibilité d’envoyer, d’accepter ou de refuser des sollicitations et des propositions d’aide. |
| Notifications | Notifications géographiquement ciblées et notifications liées aux interactions. |
| Administration | Administration simple pour la modération. Aucun compte hospitalier dans le MVP. |

### 1.6 Perspectives d’évolution

Une éventuelle intégration hospitalière pourra être examinée après le MVP. Elle reste une perspective à évaluer en équipe, sans engagement de réalisation.

Les prochaines sections devront préciser les parcours de bascule entre les modes, les règles de visibilité des profils, des annonces et des coordonnées, ainsi que les transitions possibles pour les sollicitations et les propositions d’aide. Elles devront également définir les critères de recherche par zone, les conditions de ciblage et de déclenchement des notifications, les actions de modération et les règles de confidentialité, d’accès et de conservation des données. Les règles liées à la date du dernier don et les éventuelles références aux procédures externes restent à vérifier auprès des acteurs compétents.

### 1.7 Limites fonctionnelles et médicales

La disponibilité indique que le donneur se déclare disposé à être sollicité. Elle ne constitue pas une évaluation de son éligibilité médicale. La date du dernier don est déclarative et un rapprochement par groupe sanguin ne constitue pas une confirmation de compatibilité clinique. L’évaluation médicale, la collecte et la réalisation du don relèvent entièrement des acteurs de santé compétents. Les procédures médicales externes restent à vérifier. En cas d’urgence, BloodLink ne remplace pas les services d’urgence ni les professionnels de santé.

La confidentialité s’applique aux coordonnées, aux informations de localisation et aux données de santé éventuellement renseignées. La publication d’un profil et le partage de coordonnées reposent sur un choix volontaire. Les règles d’accès et d’affichage devront tenir compte de la sensibilité des données.

Sont hors périmètre du MVP :

- les réservations de dons, leur confirmation médicale et la gestion des reçus et justificatifs ;
- les comptes hospitaliers, l’intégration hospitalière et la gestion des stocks de sang ;
- les dossiers médicaux, les paiements et le transport du sang ;
- le GPS en temps réel et la messagerie instantanée interne.

## 2. Acteurs et besoins

Cette section décrit les acteurs et les fonctionnalités prévus pour le MVP.

### 2.1 Acteurs

| Acteur ou mode | Besoins et responsabilités |
| --- | --- |
| Visiteur | Découvrir BloodLink, s’inscrire ou se connecter. |
| `USER` | Utiliser un compte authentifié unique, effectuer l’onboarding et basculer entre les modes `DONOR` et `REQUESTER`. |
| Mode `DONOR` | Publier volontairement son profil, gérer sa visibilité et sa disponibilité, consulter les annonces, proposer son aide et accepter ou refuser les sollicitations reçues. |
| Mode `REQUESTER` | Consulter l’annuaire, contacter directement un donneur via ses coordonnées partagées, publier et gérer ses annonces, envoyer des sollicitations et accepter ou refuser les propositions d’aide reçues. |
| `ADMIN` | Modérer les profils, les annonces et les comptes, et traiter les signalements. |
| Clerk | Fournir le service d’identité externe utilisé pour l’inscription et la connexion. |

`USER` et `ADMIN` sont les deux rôles de sécurité. `DONOR` et `REQUESTER` sont les deux modes d’utilisation du compte `USER`. Aucun acteur hospitalier ou médical n’intervient directement dans l’application.

### 2.2 Cas d’utilisation

```mermaid
flowchart LR
    V["Visiteur"] --> DISC["Découvrir BloodLink"]
    V --> AUTH["S’inscrire ou se connecter"]
    CLERK["Clerk"] --- AUTH
    U["USER"] --> ON["Effectuer l’onboarding"]
    U --> SWITCH["Basculer entre les modes"]
    SWITCH --> D["Mode DONOR"]
    SWITCH --> R["Mode REQUESTER"]

    D --> PROFIL["Publier son profil et gérer sa visibilité"]
    D --> DISPO["Gérer sa disponibilité"]
    R --> ANNUAIRE["Consulter l’annuaire des donneurs"]
    ANNUAIRE --> CONTACT["Contacter via les coordonnées partagées"]
    R --> SOL["Envoyer une sollicitation"]
    D --> REP_SOL["Accepter ou refuser une sollicitation"]

    R --> GEST_ANN["Publier et gérer ses annonces"]
    D --> ANN["Consulter les annonces de demandes de sang"]
    D --> PROP["Envoyer une proposition d’aide"]
    R --> REP_PROP["Accepter ou refuser une proposition d’aide"]

    U --> ANNUL["Annulation dans le cadre des interactions"]
    U --> SIG["Signaler un abus"]
    U --> NOTIF["Recevoir les notifications prévues"]
    A["ADMIN"] --> MOD["Modérer les profils, les annonces et les comptes"]
    A --> TRAIT["Traiter les signalements"]
```

| Cas d’utilisation | Description |
| --- | --- |
| Accéder à un compte et changer de mode | Le visiteur découvre BloodLink puis peut s’inscrire ou se connecter via Clerk. L’utilisateur authentifié effectue l’onboarding et peut passer d’un mode à l’autre avec le même compte. |
| Trouver un donneur dans l’annuaire | Le donneur choisit de publier son profil et gère sa visibilité et sa disponibilité. Le demandeur authentifié consulte l’annuaire et peut rechercher des profils par groupe sanguin et ville, puis par rayon kilométrique au titre des compléments du MVP. Il peut contacter directement un donneur via les coordonnées volontairement partagées ou lui envoyer une sollicitation. |
| Trouver une demande dans les annonces | Le demandeur publie et gère ses annonces urgentes ou non urgentes. Une annonce est publiée immédiatement après validation de ses champs. Le donneur authentifié peut consulter les annonces et proposer son aide. |
| Répondre à une interaction | Le donneur accepte ou refuse une sollicitation reçue. Le demandeur accepte ou refuse une proposition d’aide reçue. L’annulation fait partie des actions prévues pour les interactions. Ses conditions restent à préciser. |
| Signaler et modérer | Un utilisateur peut signaler un abus. L’administrateur traite les signalements et intervient sur les profils, les annonces et les comptes après signalement ou détection d’un abus. |
| Recevoir les notifications prévues | Les compléments du MVP prévoient des notifications géographiquement ciblées et des notifications liées aux interactions. |

La consultation des profils et des annonces est réservée aux utilisateurs authentifiés. Les coordonnées volontairement partagées sont accessibles sans acceptation préalable d’une sollicitation ou d’une proposition d’aide.

### 2.3 Exigences fonctionnelles

| ID | Priorité | Exigence | Comportement attendu |
| --- | --- | --- | --- |
| F01 | P0 | Authentification Clerk | Permettre l’inscription et la connexion via Clerk. |
| F02 | P0 | Onboarding et changement de mode | Permettre le parcours de prise en main et la bascule entre `DONOR` et `REQUESTER` avec un compte unique. |
| F03 | P0 | Gestion du profil donneur | Permettre la gestion du profil et de sa visibilité, avec publication volontaire. |
| F04 | P0 | Annuaire des donneurs | Permettre la consultation des profils visibles par les utilisateurs authentifiés. |
| F05 | P0 | Gestion des annonces | Permettre la publication et la gestion des annonces urgentes ou non urgentes. La publication est immédiate après validation des champs et la consultation est réservée aux utilisateurs authentifiés. |
| F06 | P0 | Contact direct | Donner accès aux coordonnées volontairement partagées sans acceptation préalable d’une interaction. |
| F07 | P0 | Sollicitations et propositions d’aide | Permettre au demandeur de solliciter un donneur et au donneur de proposer son aide en réponse à une annonce. |
| F08 | P0 | Acceptation, refus et annulation | Permettre au destinataire d’accepter ou de refuser l’interaction reçue et prévoir l’annulation selon des conditions à préciser. |
| F09 | P0 | Disponibilité du donneur | Permettre au donneur de gérer sa disponibilité déclarée conformément aux limites de la section 1.7. |
| F10 | P0 | Recherche par groupe sanguin et ville | Permettre la recherche par groupe sanguin et ville. |
| F11 | P0 | Administration simple et signalements | Permettre les signalements et la modération des profils, annonces et comptes après signalement ou détection d’un abus. |
| F12 | P1 | Recherche par rayon kilométrique | Ajouter le filtrage par rayon kilométrique. |
| F13 | P1 | Notifications géographiquement ciblées | Informer les utilisateurs concernés selon des critères géographiques à préciser. |
| F14 | P1 | Notifications des interactions | Informer les utilisateurs concernés des interactions selon des conditions à préciser. |
| F15 | P2 | Carte interactive | Fonctionnalité facultative dont la décision d’intégration est reportée. |
| F16 | P2 | Indicateurs statistiques | Fonctionnalité facultative dont les indicateurs restent à définir. |

Les exigences **P0** sont essentielles. Les exigences **P1** complètent le MVP. Les exigences **P2** sont facultatives. Le canal et la technologie des notifications restent à définir.

### 2.4 Exigences non fonctionnelles

| Domaine | Exigence |
| --- | --- |
| Sécurité | Authentifier les utilisateurs, vérifier les autorisations côté serveur, valider les entrées et protéger les secrets. |
| Confidentialité | Respecter le consentement, limiter les données collectées au nécessaire et protéger les coordonnées et les données de santé. |
| Performance | Paginer les listes et assurer une recherche efficace. |
| Accessibilité | Proposer une interface claire, accessible et adaptée aux différentes tailles d’écran. |
| Maintenabilité | Organiser le projet de façon cohérente et produire une documentation et un code compréhensibles. |
| Fiabilité | Couvrir les parcours essentiels par des tests et gérer les erreurs. |
| Intégrité | Prévenir les doublons et les modifications non autorisées. |

## 3. Fondation commune et ordre de livraison

La fondation P0 relie l’annuaire et les profils donneurs, les annonces, le contact direct, les interactions et la modération. La recherche P0 porte sur le groupe sanguin et la ville. Le rayon et les notifications internes, y compris le ciblage géographique, sont P1. La carte et les statistiques sont reportées en P2. Les parcours de vérification de centre, de préapprobation et de réservation documentés dans l’ancienne spécification de coordination sont remplacés pour ce lot par les règles ci-dessous.

Le dépôt de travail au 8 décembre 2026 contient déjà le compte et les routes d’identité Clerk, ainsi que l’accueil, les écrans Clerk et les composants communs d’Anas. Ce constat complète l’état initial historique de la section 1.3. L’état des branches, les preuves locales et les conditions de livraison sont consignés dans le [plan technique](../specs/003-fondation-metier/plan.md).

## 4. Compte, profils et annonces

Le compte Clerk s’appuie sur le User existant. USER et ADMIN sont les rôles de sécurité. DONOR et REQUESTER pilotent l’espace de travail. Le switch conserve les données et ne confère aucun droit sur les ressources d’un autre compte.

Un utilisateur peut créer volontairement un seul profil donneur. Cette création le publie immédiatement. Le propriétaire peut ensuite le masquer ou modifier sa disponibilité. L’annuaire inclut les profils publiés, disponibles, sans masquage administratif et dont le compte est actif. La date du dernier don est déclarative. La consultation et le contact sont réservés aux utilisateurs authentifiés et autorisés. Les coordonnées sont facultatives et accessibles aux tiers uniquement lorsque la ressource est accessible et que le partage a été explicitement autorisé.

Un utilisateur peut publier plusieurs annonces. Chaque annonce valide est publiée immédiatement. Le centre de transfusion et les coordonnées sont facultatifs. Le contact direct via les coordonnées partagées ne nécessite aucune acceptation préalable. Les états et champs, y compris les critères de visibilité, sont détaillés dans le [modèle de données](../specs/003-fondation-metier/data-model.md). Seules les annonces ouvertes sont éditables. Le propriétaire conserve son historique. Les tiers consultent les annonces ouvertes, non masquées et d’auteur actif.

## 5. Interactions et modération

La sollicitation relie un demandeur à un donneur, avec une annonce facultative. Une proposition d’aide vise le propriétaire d’une annonce identifiée. Une personne ne peut pas s’adresser une interaction. Le destinataire peut accepter ou refuser une interaction en attente. L’expéditeur peut l’annuler. Les états finaux sont immuables. La clôture ou l’annulation d’une annonce annule dans la même opération les interactions liées encore en attente. L’acceptation formalise une intention d’aide sans réservation ni confirmation de don. Elle ne révèle aucune coordonnée. Le partage explicite et révocable entre participants est prévu dans un [mécanisme validé](../specs/003-fondation-metier/contracts/api.md#partage-après-acceptation).

La modération intervient après publication. Un utilisateur peut signaler un profil donneur, une annonce ou un utilisateur. Un administrateur traite les signalements, gère le masquage administratif des ressources et le statut des comptes. Le masquage administratif est indépendant des choix du propriétaire. Un compte suspendu est exclu des opérations et recherches concernées. L’administrateur dispose d’une vue minimale de la cible signalée. Le traitement définitif d’un rapport ne déclenche aucune sanction automatique. Seuls les comptes USER sont suspendus ou réactivés via cette administration.

## 6. Conception technique et répartition

Le [contrat API P0](../specs/003-fondation-metier/contracts/api.md) décrit donneurs, annonces, interactions et modération. Il fixe les routes validées et la forme commune des DTO, validation, pagination, erreurs et exemples. Le [modèle de données](../specs/003-fondation-metier/data-model.md) contient les champs, clés, relations et enums canoniques pour Java, TypeScript, SQL et JSON. Identité et droits sont vérifiés côté serveur. Le filtrage et les projections protègent les coordonnées privées, les identifiants Clerk et les positions précises.

Yahya est responsable du dashboard REQUESTER, de l’annuaire, de la création et de la gestion de ses annonces, de Mes interactions REQUESTER, des annonces, des interactions, des notifications P1, des enums et types communs, du client Axios authentifié, des contrats et de cette documentation. Anas est responsable du dashboard DONOR, de la consultation des demandes, de Mon profil donneur, de Mes interactions DONOR, des profils, des signalements, de l’administration et du cadre UI commun. Le plan attribue un responsable unique à chaque surface commune, dont les routes, la navigation et le thème. Les deux développeurs réalisent les tests croisés et l’intégration.

## 7. Migrations et intégration Git

V1 reste celle de l’identité. V2 DonorProfile (Anas), V3 BloodRequest (Yahya), V4 Interaction (Yahya) et V5 Report (Anas) sont réservées au P0. V6 Notification (Yahya) est réservée au P1. L’application Flyway doit préserver les comptes existants et être vérifiée sur base vierge et mise à niveau depuis V1. Chaque développeur utilise sa propre base locale.

La base de développement commune sera validée après vérification des têtes distantes et revue du delta des composants UI d’Anas. Les futures PR de modules viseront la base contenant leurs dépendances. Les documents de travail et la configuration Spec Kit déjà présents restent dans work_yahya. Le [plan technique](../specs/003-fondation-metier/plan.md) décrit le séquencement et la revue des PR.

## 8. Recette et validation

La [spécification](../specs/003-fondation-metier/spec.md) trace les besoins et les scénarios. Les [tâches](../specs/003-fondation-metier/tasks.md) lient besoins, responsables et dépendances. La [recette](../specs/003-fondation-metier/quickstart.md) couvre l’identité, les contrôles de propriété, la confidentialité, les filtres et statuts, l’intégrité concurrente, les permissions administrateur et la compatibilité des DTO et des migrations.

Les décisions C01 à C07, T01 et G01 sont consignées comme validées dans le [registre](../specs/003-fondation-metier/research.md). La vérification distante précède toute synchronisation. Partager avec Anas les documents communs nécessaires. La V2 et Spec Kit restent dans work_yahya. Le partage volontaire des coordonnées après acceptation et la consultation administrative minimale sont validés. La phase pratique attend une autorisation explicite.
