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
