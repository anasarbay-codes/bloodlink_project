# BloodLink — Cahier de conception fonctionnelle et technique

**Version 1.1 — 6 décembre 2026 | Document de référence pour l’équipe**

> Statut : architecture cible proposée, non encore implémentée ni testée. Les diagrammes Mermaid sont intégrés au Markdown et peuvent être affichés sur GitHub. Les décisions médicales, institutionnelles et réglementaires doivent être validées avant un déploiement réel.

## Sommaire

1. [Contexte et périmètre](#1-contexte-et-périmètre)
2. [Acteurs et besoins](#2-acteurs-et-besoins)
3. [Parcours et interfaces](#3-parcours-et-interfaces)
4. [Architecture technique](#4-architecture-technique)
5. [Modèle de données](#5-modèle-de-données)
6. [Schéma SQL](#6-schéma-sql)
7. [Processus métier](#7-processus-métier)
8. [Contrat API](#8-contrat-api)
9. [Sécurité et Clerk](#9-sécurité-et-clerk)
10. [Organisation du code](#10-organisation-du-code)
11. [Installation et déploiement](#11-installation-et-déploiement)
12. [Tests et critères de validation](#12-tests-et-critères-de-validation)
13. [Organisation de l’équipe et roadmap](#13-organisation-de-léquipe-et-roadmap)
14. [Décisions et références](#14-décisions-et-références)

## 1. Contexte et périmètre

BloodLink est une plateforme de mise en relation géolocalisée pour les besoins urgents de sang. Elle facilite la mobilisation de donneurs potentiels, le suivi des demandes et les notifications. Elle ne remplace ni les professionnels de santé, ni les services d'urgence, ni les centres de transfusion.

### 1.1 État initial observé

Sources : `Stack.txt`, archive `bloodlink_project-main.zip` (commit indiqué : `4ec1272715b249dcb88ef941a74968ccbe6f04d5`) et décision de l'équipe d'utiliser Clerk.

| Élément | Observé dans les sources | Cible |
|---|---|---|
| Acteurs | Stack : User (donor/requester), Administrator ; README : Hospital, Donor, Administrator | Retenir le Stack récent pour le MVP ; établissement distinct en extension |
| Frontend | React, TypeScript, Vite ; `@clerk/react`, React Router, Axios, React Query, Zustand, Leaflet, STOMP déclarés | Exploiter ces dépendances |
| Backend | Java 17 déclaré, Spring Boot 4.2.0 déclaré, JPA, Security, WebSocket, validation, JJWT, Artemis | Vérifier la résolution des versions et la compatibilité JDK ; ajouter OAuth2 Resource Server |
| Base | MySQL/MariaDB dans le Stack ; drivers MySQL et PostgreSQL dans le POM | MySQL pour le MVP ; ne garder que le driver choisi |
| Sécurité | Classes de configuration et JWT présentes, configuration `JWT_SECRET` | Remplacer la génération JWT locale par validation Clerk |
| Métier | Aucune entité, repository, service métier ou contrôleur REST dans l'archive | À construire |
| Frontend métier | Squelette Vite et client Axios | Onboarding et dashboards à construire |
| Messaging | Artemis dans le README et le POM, absent du Stack | Option d'évolution, non obligatoire pour le MVP |

Aucune compilation ou exécution n'a été réalisée. Les versions déclarées ne constituent pas une validation de compatibilité.

### 1.2 Objectifs et limites

- Réduire le temps de recherche de donneurs potentiels proches d'un lieu de collecte.
- Permettre à un même utilisateur de donner ou de demander du sang, sans créer deux comptes.
- Donner une visibilité sur les demandes, les engagements et leur progression.
- Empêcher les doubles réservations et les accès à des données appartenant à autrui.
- Protéger les données de santé et les coordonnées de localisation.
- Ne jamais présenter une correspondance algorithmique comme une compatibilité clinique confirmée.

**Hypothèse MVP :** le demandeur est un particulier, éventuellement agissant pour un proche. Le receveur réel n'est pas forcément le titulaire du compte. Le lieu de collecte doit être un établissement autorisé et référencé. Le sang n'est jamais échangé directement entre particuliers. La procédure locale, la vérification des demandes et la confirmation des dons nécessitent un accord avec les acteurs habilités au Maroc ; ce document ne prétend pas établir le protocole légal applicable.

Hors périmètre MVP : stock de poches de sang, dossier médical, prescription, diagnostic, paiement, transport de produits sanguins, intégration hospitalière automatisée.

## 2. Acteurs et besoins

### 2.1 Acteurs

| Acteur | Description |
|---|---|
| Visiteur | Découvre la plateforme, s'inscrit ou se connecte via Clerk |
| Utilisateur / mode DONOR | Complète son profil donneur, consulte les demandes, propose un engagement, suit ses dons |
| Utilisateur / mode REQUESTER | Crée et suit ses demandes, consulte les réponses sans accès libre aux données privées des donneurs |
| ADMIN | Modère les demandes, vérifie les lieux de collecte, traite les signalements et supervise l'activité |
| Personnel habilité (extension) | Vérifie les besoins et confirme les dons selon un partenariat formalisé |
| Clerk | Fournisseur externe d'identité |

### 2.2 Diagramme de cas d'utilisation (représentation Mermaid)

```mermaid
flowchart LR
  V[Visiteur] --> AUTH((Inscription / connexion))
  C[Clerk] --- AUTH
  U[Utilisateur] --> ON((Configurer le profil))
  U --> SW((Changer de mode))
  U --> D[Mode donneur]
  U --> R[Mode demandeur]
  D --> D1((Consulter demandes compatibles))
  D --> D2((Accepter ou annuler engagement))
  D --> D3((Gérer disponibilité et historique))
  R --> R1((Créer et suivre demande))
  R --> R2((Annuler sa demande))
  R --> R3((Consulter réponses et historique))
  U --> N((Consulter notifications))
  A[Administrateur] --> A1((Modérer demandes et comptes))
  A --> A2((Gérer centres de collecte))
  A --> A3((Consulter indicateurs et audit))
```

### 2.3 Exigences fonctionnelles et priorités

| ID | Exigence | Priorité | Critère principal |
|---|---|---|---|
| F01 | Authentification Clerk | P0 | Session valide et identité locale unique |
| F02 | Onboarding et switch | P0 | Deux layouts, mode mémorisé, aucune nouvelle connexion |
| F03 | Profil donneur | P0 | Groupe déclaré, disponibilité, zone et consentement |
| F04 | Demande de sang | P0 | Groupe recherché, urgence, quantité cible, centre, expiration |
| F05 | Modération | P0 | Publication seulement après validation opérationnelle |
| F06 | Matching | P0 | Groupe, distance et disponibilité ; exclusion de soi-même |
| F07 | Engagement atomique | P0 | Une seule acceptation active par donneur ; capacité jamais dépassée |
| F08 | Historique | P0 | Données personnelles séparées par type d'activité |
| F09 | Notifications | P0 | Persistance et diffusion WebSocket aux seuls destinataires |
| F10 | Carte | P1 | Centres et demandes publiques autorisées, sans domicile des donneurs |
| F11 | Administration | P0 | Modération, centres, comptes et audit |
| F12 | Signalements | P1 | Signalement et suivi administratif |
| F13 | Confirmation institutionnelle | P1 / partenariat | Preuve vérifiée avant de déclarer un don confirmé |
| F14 | Indicateurs | P1 | Agrégats anonymisés sur les demandes et engagements |

### 2.4 Exigences non fonctionnelles

- Sécurité : HTTPS, contrôle d'accès serveur par ressource, validation de tous les champs, secrets hors Git.
- Confidentialité : minimisation des données, consentement de localisation, accès limité et traçable, durée de conservation définie avant production.
- Fiabilité : transactions SQL, idempotence, absence de sur-réservation, reprise après déconnexion WebSocket.
- Performance : pagination (20 par défaut, maximum 100), recherche géographique bornée ; cible de démonstration p95 < 1 s sur 1 000 demandes de test, à mesurer et non garantie.
- Accessibilité : navigation clavier, contrastes, labels, messages d'erreur explicites, interface mobile responsive.
- Maintenabilité : modules métier, migrations versionnées, tests automatisés, documentation API.

## 3. Parcours et interfaces

### 3.1 Décision centrale : compte unique, deux modes

`Role = USER | ADMIN` représente un privilège de sécurité. `UserMode = DONOR | REQUESTER` représente une préférence d'interface, **pas une autorisation de sécurité**. Un compte USER peut accéder à ses deux espaces ; les opérations sensibles exigent en plus un profil ou une propriété valide. Le switch ne désactive pas les engagements déjà pris ni la disponibilité du donneur : celle-ci est réglée séparément.

```mermaid
flowchart TD
  A[Accueil] --> B[Clerk SignIn / SignUp]
  B --> C[GET /api/users/me]
  C --> D{Profil local ?}
  D -- Non --> E[Onboarding : choix du mode]
  E --> F[POST /api/users/onboarding]
  F --> G{Mode initial}
  D -- Oui --> H{Rôle ADMIN ?}
  H -- Oui --> I[Dashboard admin]
  H -- Non --> G
  G -- DONOR --> J[Dashboard donneur]
  G -- REQUESTER --> K[Dashboard demandeur]
  J --> L[Switch vers REQUESTER]
  K --> M[Switch vers DONOR]
  L --> K
  M --> J
  J --> N[Compléter profil donneur si nécessaire]
```

### 3.2 Écrans et routes

| Route | Écran | Fonction |
|---|---|---|
| `/` | Accueil | Présentation, urgence et limites du service |
| `/sign-in`, `/sign-up` | Clerk | Authentification |
| `/onboarding` | Choix du mode | Création du profil local |
| `/donor/dashboard` | Donneur | Demandes compatibles, engagements actifs |
| `/donor/profile` | Profil donneur | Groupe déclaré, disponibilité, localisation |
| `/donor/requests` | Recherche | Liste et carte des demandes |
| `/donor/history` | Historique | Engagements et dons confirmés |
| `/requester/dashboard` | Demandeur | Demandes actives et suivi |
| `/requester/create` | Nouvelle demande | Formulaire validé |
| `/requester/requests/:id` | Détail | Progression, engagements anonymisés |
| `/requester/history` | Historique | Toutes ses demandes |
| `/notifications` | Commun | Notifications lues/non lues |
| `/settings` | Commun | Préférences, confidentialité |
| `/admin/dashboard` | Admin | Indicateurs et modération |
| `/admin/requests`, `/admin/users`, `/admin/centers` | Admin | Gestion opérationnelle |

### 3.3 Wireframes textuels

```text
DONNEUR                              DEMANDEUR
BloodLink | Notifications | Switch   BloodLink | Notifications | Switch
---------------------------------    ---------------------------------
Disponibilité [ON/OFF]               [+ Nouvelle demande]
Demandes compatibles : 5             Demandes actives : 1
Carte / Liste                        Progression : 1 engagement sur 2
A+ | Centre X | 3 km | Consulter      Détails | Annuler si autorisé
Mes engagements | Historique         Mes demandes | Historique
```

Données fictives. Ne pas afficher la position exacte, le nom complet ou le téléphone des donneurs aux demandeurs. Un historique appartient au compte authentifié et non au mode actif.

## 4. Architecture technique

### 4.1 Stack retenue

| Couche | Technologie | Responsabilité |
|---|---|---|
| Interface | React + TypeScript + Vite | SPA, layouts et routes |
| Identité | Clerk | Inscription, connexion, session, jeton |
| Appels HTTP | Axios + TanStack Query | Requêtes, cache et invalidation |
| État UI | Zustand (facultatif) | État local non sensible ; pas de duplication du cache serveur |
| Formulaires | React Hook Form + Zod | Validation UX ; serveur reste autoritaire |
| Carte | Leaflet + OpenStreetMap | Affichage des lieux de collecte |
| Backend | Spring Boot + Spring MVC | API REST et logique métier |
| Sécurité | Spring Security OAuth2 Resource Server | Validation JWT Clerk et autorisations |
| Persistance | Spring Data JPA + MySQL | Données métier et transactions |
| Temps réel | WebSocket + STOMP | Notifications privées |
| Migration | Flyway (à ajouter) | Versionnement du schéma |
| Messaging | Artemis (option) | Distribution asynchrone future |

### 4.2 Diagramme de composants

```mermaid
flowchart LR
  B[Navigateur React] <-->|Session| C[Clerk]
  B -->|HTTPS REST + JWT| S[Spring Security]
  B <-->|WSS STOMP| W[WebSocket sécurisé]
  S --> CT[Contrôleurs REST]
  CT --> SV[Services métier]
  SV --> RP[Repositories JPA]
  RP --> DB[(MySQL)]
  S -->|JWKS / issuer| C
  SV --> OB[(Outbox notifications)]
  OB --> NW[Worker notification]
  NW --> W
  B -->|Tuiles publiques| MAP[OpenStreetMap]
```

Architecture monolithe modulaire : plus simple à développer et déployer qu'un ensemble de microservices. Le worker de notifications peut tourner dans le même processus backend au MVP.

### 4.3 Diagramme de déploiement

```mermaid
flowchart TB
  U[PC / Smartphone] -->|HTTPS| P[Reverse proxy / TLS]
  P -->|SPA| F[Frontend statique]
  P -->|REST et WSS| A[Spring Boot]
  A -->|Réseau privé| D[(MySQL)]
  A -->|HTTPS| C[Clerk]
  U -->|HTTPS| C
  U -->|HTTPS| O[OpenStreetMap]
  D --> BK[Sauvegardes protégées]
```

## 5. Modèle de données

### 5.1 MCD / diagramme entité-association

```mermaid
erDiagram
  USERS ||--o| DONOR_PROFILES : possede
  USERS ||--o{ BLOOD_REQUESTS : cree
  COLLECTION_CENTERS ||--o{ BLOOD_REQUESTS : accueille
  DONOR_PROFILES ||--o{ DONATIONS : propose
  BLOOD_REQUESTS ||--o{ DONATIONS : recoit
  USERS ||--o{ NOTIFICATIONS : recoit
  USERS ||--o{ AUDIT_LOGS : effectue
  USERS ||--o{ REPORTS : signale
  BLOOD_REQUESTS ||--o{ REPORTS : concerne
  NOTIFICATIONS ||--|| NOTIFICATION_OUTBOX : diffuse
  USERS {
    bigint id PK
    varchar clerk_id UK
    varchar role
    varchar active_mode
    varchar account_status
  }
  DONOR_PROFILES {
    bigint user_id PK,FK
    varchar blood_type
    boolean available
    decimal latitude
    decimal longitude
    datetime location_updated_at
  }
  COLLECTION_CENTERS {
    bigint id PK
    varchar name
    boolean verified
  }
  BLOOD_REQUESTS {
    bigint id PK
    bigint requester_id FK
    bigint center_id FK
    varchar blood_type
    varchar status
    int target_donors
    datetime expires_at
  }
  DONATIONS {
    bigint id PK
    bigint donor_id FK
    bigint request_id FK
    varchar status
    datetime reserved_until
  }
  NOTIFICATIONS {
    bigint id PK
    bigint user_id FK
    datetime read_at
  }
  NOTIFICATION_OUTBOX {
    bigint notification_id PK,FK
    datetime published_at
  }
  AUDIT_LOGS {
    bigint id PK
    bigint actor_id FK
    varchar action
  }
  REPORTS {
    bigint id PK
    bigint reporter_id FK
    bigint request_id FK
    varchar status
  }
```

Cardinalités : un utilisateur possède au plus un profil donneur, peut créer plusieurs demandes et effectuer plusieurs engagements au cours du temps. Une demande appartient à un demandeur et à un centre. Un engagement relie exactement un profil donneur et une demande. Le receveur réel n'est pas modélisé comme dossier médical.

### 5.2 Diagramme de classes métier

```mermaid
classDiagram
  class User {
    Long id
    String clerkId
    Role role
    UserMode activeMode
    AccountStatus accountStatus
  }
  class DonorProfile {
    Long userId
    BloodType bloodType
    Boolean available
    BigDecimal latitude
    BigDecimal longitude
  }
  class BloodRequest {
    Long id
    BloodType bloodType
    UrgencyLevel urgency
    RequestStatus status
    int targetDonors
    Instant expiresAt
  }
  class Donation {
    Long id
    DonationStatus status
    Instant reservedUntil
  }
  class CollectionCenter {
    Long id
    String name
    Boolean verified
  }
  class Notification {
    Long id
    String type
    Instant readAt
  }
  class BloodRequestService {
    create()
    approve()
    cancel()
    expire()
  }
  class MatchingService {
    findCompatibleRequests()
  }
  class DonationService {
    accept()
    cancel()
    confirm()
  }
  User "1" -- "0..1" DonorProfile
  User "1" -- "0..*" BloodRequest
  CollectionCenter "1" -- "0..*" BloodRequest
  BloodRequest "1" -- "0..*" Donation
  DonorProfile "1" -- "0..*" Donation
  User "1" -- "0..*" Notification
  BloodRequestService ..> BloodRequest
  MatchingService ..> DonorProfile
  MatchingService ..> BloodRequest
  DonationService ..> Donation
```

### 5.3 Dictionnaire et règles

| Entité | Données et règles |
|---|---|
| users | `clerk_id` unique, identifiant opaque extrait du JWT ; aucun mot de passe ; rôle USER par défaut ; mode initial choisi ; suspension locale |
| donor_profiles | PK = FK utilisateur ; groupe ABO/Rh déclaré, disponibilité, consentement de géolocalisation, coordonnées facultatives et datées ; pas de dossier médical |
| collection_centers | Nom, adresse, coordonnées publiques, état de vérification ; un centre non vérifié ne peut recevoir de nouvelles publications |
| blood_requests | Propriétaire, centre, groupe, urgence déclarée, nombre de donneurs recherchés, date limite, état et version optimiste ; aucune identité du patient |
| donations | Engagement, expiration de réservation, état et confirmation contrôlée ; un engagement n'est pas un don réel |
| notifications | Destinataire, type, référence de demande facultative, message minimal, date de lecture |
| notification_outbox | Événement durable avec tentatives et date de diffusion ; évite la perte après commit |
| audit_logs | Actions administratives et transitions sensibles, acteur et identifiant de ressource ; jamais de JWT ni données médicales |
| reports | Signalement structuré, état et date ; accès limité au modérateur et au propriétaire |

Enums proposés : `BloodType` = A_POS, A_NEG, B_POS, B_NEG, AB_POS, AB_NEG, O_POS, O_NEG ; `UrgencyLevel` = NORMAL, HIGH, CRITICAL (urgence déclarée, non diagnostic) ; `AccountStatus` = ACTIVE, SUSPENDED ; `RequestStatus` = PENDING_REVIEW, OPEN, RESERVED, FULFILLED, CANCELLED, EXPIRED, REJECTED ; `DonationStatus` = RESERVED, CANCELLED, EXPIRED, CONFIRMED ; `ReportStatus` = OPEN, RESOLVED, DISMISSED.

## 6. Schéma SQL

Proposition de migration initiale MySQL 8 (CHECK et colonnes générées). À tester avant adoption ; adaptation nécessaire si MariaDB est choisie. Toutes les dates sont UTC. Les contraintes métier multi-tables sont contrôlées en transaction dans les services.

```sql
CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  clerk_id VARCHAR(191) COLLATE utf8mb4_bin NOT NULL UNIQUE,
  display_name VARCHAR(120) NOT NULL,
  role VARCHAR(10) NOT NULL DEFAULT 'USER',
  active_mode VARCHAR(12) NOT NULL,
  account_status VARCHAR(12) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CHECK (role IN ('USER','ADMIN')),
  CHECK (active_mode IN ('DONOR','REQUESTER')),
  CHECK (account_status IN ('ACTIVE','SUSPENDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE donor_profiles (
  user_id BIGINT PRIMARY KEY,
  blood_type VARCHAR(6) NOT NULL,
  available BOOLEAN NOT NULL DEFAULT FALSE,
  location_consent BOOLEAN NOT NULL DEFAULT FALSE,
  latitude DECIMAL(8,5), longitude DECIMAL(8,5),
  location_updated_at DATETIME(6),
  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (user_id) REFERENCES users(id),
  CHECK (blood_type IN ('A_POS','A_NEG','B_POS','B_NEG','AB_POS','AB_NEG','O_POS','O_NEG')),
  CHECK (latitude BETWEEN -90 AND 90),
  CHECK (longitude BETWEEN -180 AND 180),
  CHECK ((latitude IS NULL AND longitude IS NULL) OR
         (latitude IS NOT NULL AND longitude IS NOT NULL AND location_consent = TRUE))
) ENGINE=InnoDB;

CREATE TABLE collection_centers (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(180) NOT NULL, address VARCHAR(255) NOT NULL,
  latitude DECIMAL(8,5) NOT NULL, longitude DECIMAL(8,5) NOT NULL,
  verified BOOLEAN NOT NULL DEFAULT FALSE,
  CHECK (latitude BETWEEN -90 AND 90),
  CHECK (longitude BETWEEN -180 AND 180)
) ENGINE=InnoDB;

CREATE TABLE blood_requests (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  requester_id BIGINT NOT NULL, center_id BIGINT NOT NULL,
  blood_type VARCHAR(6) NOT NULL, urgency VARCHAR(10) NOT NULL,
  target_donors INT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING_REVIEW',
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  expires_at DATETIME(6) NOT NULL,
  version BIGINT NOT NULL DEFAULT 0,
  FOREIGN KEY (requester_id) REFERENCES users(id),
  FOREIGN KEY (center_id) REFERENCES collection_centers(id),
  CHECK (target_donors BETWEEN 1 AND 20),
  CHECK (expires_at > created_at),
  CHECK (blood_type IN ('A_POS','A_NEG','B_POS','B_NEG','AB_POS','AB_NEG','O_POS','O_NEG')),
  CHECK (urgency IN ('NORMAL','HIGH','CRITICAL')),
  CHECK (status IN ('PENDING_REVIEW','OPEN','RESERVED','FULFILLED','CANCELLED','EXPIRED','REJECTED')),
  INDEX idx_request_match (status,blood_type,expires_at),
  INDEX idx_request_owner (requester_id,created_at)
) ENGINE=InnoDB;

CREATE TABLE donations (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  donor_id BIGINT NOT NULL, request_id BIGINT NOT NULL,
  status VARCHAR(12) NOT NULL DEFAULT 'RESERVED',
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  reserved_until DATETIME(6) NOT NULL,
  confirmed_at DATETIME(6), confirmed_by BIGINT,
  active_donor_id BIGINT GENERATED ALWAYS AS
    (CASE WHEN status='RESERVED' THEN donor_id ELSE NULL END) STORED,
  FOREIGN KEY (donor_id) REFERENCES donor_profiles(user_id),
  FOREIGN KEY (request_id) REFERENCES blood_requests(id),
  FOREIGN KEY (confirmed_by) REFERENCES users(id),
  UNIQUE KEY uq_active_donor (active_donor_id),
  CHECK (status IN ('RESERVED','CANCELLED','EXPIRED','CONFIRMED')),
  CHECK (reserved_until > created_at),
  CHECK ((status='CONFIRMED' AND confirmed_at IS NOT NULL AND confirmed_by IS NOT NULL)
      OR (status<>'CONFIRMED' AND confirmed_at IS NULL AND confirmed_by IS NULL)),
  INDEX idx_donation_request (request_id,status),
  INDEX idx_donation_expiry (status,reserved_until),
  INDEX idx_donation_history (donor_id,created_at)
) ENGINE=InnoDB;

CREATE TABLE notifications (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL, request_id BIGINT,
  type VARCHAR(40) NOT NULL, message VARCHAR(250) NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  read_at DATETIME(6),
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (request_id) REFERENCES blood_requests(id),
  INDEX idx_notification_user (user_id,read_at,created_at)
) ENGINE=InnoDB;

CREATE TABLE notification_outbox (
  notification_id BIGINT PRIMARY KEY,
  attempts INT NOT NULL DEFAULT 0,
  next_attempt_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  published_at DATETIME(6),
  FOREIGN KEY (notification_id) REFERENCES notifications(id),
  INDEX idx_outbox_pending (published_at,next_attempt_at)
) ENGINE=InnoDB;

CREATE TABLE audit_logs (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  actor_id BIGINT NULL,
  action VARCHAR(60) NOT NULL,
  resource_type VARCHAR(40) NOT NULL, resource_id BIGINT,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (actor_id) REFERENCES users(id),
  INDEX idx_audit_resource (resource_type,resource_id,created_at)
) ENGINE=InnoDB;

CREATE TABLE reports (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  reporter_id BIGINT NOT NULL, request_id BIGINT NOT NULL,
  reason VARCHAR(40) NOT NULL, status VARCHAR(12) NOT NULL DEFAULT 'OPEN',
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (reporter_id) REFERENCES users(id),
  FOREIGN KEY (request_id) REFERENCES blood_requests(id),
  CHECK (status IN ('OPEN','RESOLVED','DISMISSED'))
) ENGINE=InnoDB;
```

Le verrou unique `active_donor_id` autorise plusieurs lignes historiques mais un seul engagement RESERVED par donneur. Le nombre cible est un nombre de personnes à mobiliser, pas une quantité de poches prescrite. Ne pas utiliser `ON DELETE CASCADE` sur les historiques ; définir une procédure d'anonymisation et de conservation appropriée.

## 7. Processus métier

### 7.1 Séquence : inscription et onboarding

```mermaid
sequenceDiagram
  actor U as Utilisateur
  participant F as React
  participant C as Clerk
  participant A as Spring Boot
  participant D as MySQL
  U->>F: Inscription
  F->>C: SignUp et verification
  C-->>F: Session active
  F->>C: getToken()
  C-->>F: JWT
  F->>A: GET /api/users/me + Bearer
  A->>A: Valider JWT et extraire sub
  A->>D: Chercher clerk_id
  D-->>A: Aucun profil
  A-->>F: 404 PROFILE_NOT_FOUND
  F-->>U: Choix DONOR ou REQUESTER
  U->>F: Valider choix
  F->>A: POST /api/users/onboarding
  A->>D: Creer USER unique (clerk_id)
  D-->>A: Profil cree
  A-->>F: 201 + profil
  F-->>U: Dashboard correspondant
```

L'onboarding est idempotent : si un profil existe déjà, retourner le profil existant sans modifier son rôle ni écraser son mode. En cas de concurrence, la contrainte unique protège le compte. Ne jamais accepter `clerkId` ou `role` fournis par le navigateur comme source d'identité.

### 7.2 Séquence : connexion et changement de mode

```mermaid
sequenceDiagram
  actor U as Utilisateur
  participant F as React
  participant C as Clerk
  participant A as API
  participant D as MySQL
  U->>C: Connexion
  C-->>F: Session
  F->>A: GET /api/users/me + JWT
  A->>D: Charger profil par sub
  D-->>A: USER, DONOR
  A-->>F: Profil
  F-->>U: Dashboard donneur
  U->>F: Switch REQUESTER
  F->>A: PATCH /api/users/me/mode
  A->>D: Modifier active_mode
  A-->>F: Profil actualise
  F-->>U: Dashboard demandeur
```

Le frontend navigue après succès de l'API ; si elle échoue, il conserve le mode courant. Aucun changement de JWT nécessaire puisque le mode n'est pas un claim d'autorisation.

### 7.3 Activité : publication et matching

```mermaid
flowchart TD
  A[Demandeur authentifie] --> B[Choisir centre et renseigner besoin]
  B --> C{Donnees valides et centre verifie ?}
  C -- Non --> B
  C -- Oui --> D[PENDING_REVIEW]
  D --> E{Validation de la demande}
  E -- Refus --> F[REJECTED + notification]
  E -- Accord --> G[OPEN]
  G --> H[Selectionner donneurs candidats]
  H --> I[Filtrer disponibilite, groupe, distance, consentement]
  I --> J[Exclure le demandeur et les comptes suspendus]
  J --> K[Creer notifications privees]
  K --> L[Diffusion STOMP apres commit]
  L --> M[Donneur consulte et propose un engagement]
```

Le matching est un filtre de mobilisation, jamais une décision transfusionnelle. Le MVP privilégie le groupe ABO/Rh identique déclaré. Une table de compatibilité élargie, dépendante du produit sanguin et validée par un professionnel, pourra être intégrée ensuite. Les tests médicaux, l'éligibilité réelle et la compatibilité finale relèvent du centre habilité. Aucun conseil médical automatisé.

Algorithme proposé : charger demandes OPEN non expirées ; exclure demandes propres ; vérifier compte actif et disponibilité ; filtrer groupe identique ; filtrer centres dans un rayon consenti (par défaut proposé 20 km, configurable) ; trier par urgence déclarée puis distance puis ancienneté ; paginer. Distance calculée par Haversine sur coordonnées du centre et position du donneur, pas distance routière. Une position manquante ou périmée exclut les alertes géolocalisées mais n'empêche pas une recherche manuelle par ville/centre. Proposition : position valable 24 h, suppression à la révocation du consentement. Pas de géolocalisation en arrière-plan pour le MVP.

### 7.4 Séquence : acceptation et verrouillage transactionnel

```mermaid
sequenceDiagram
  actor U as Donneur
  participant A as DonationService
  participant D as MySQL
  participant N as NotificationWorker
  U->>A: POST /api/requests/42/accept
  A->>D: BEGIN + verrouiller demande 42 FOR UPDATE
  A->>D: Verrouiller profil donneur
  A->>D: Lire engagements actifs et confirmes
  alt Demande valide et capacite disponible
    A->>D: INSERT donation RESERVED
    A->>D: Recalculer statut + notification + outbox
    A->>D: COMMIT
    A-->>U: 201 Engagement reserve
    N->>D: Lire outbox apres commit
    N-->>U: Notification privee
  else Deja reservee ou non eligible au filtre
    A->>D: ROLLBACK
    A-->>U: 409 ou 403
  end
```

Règles : une demande a une capacité égale à `target_donors`. `RESERVED + CONFIRMED` ne doit jamais dépasser la capacité. Tous les traitements qui modifient la capacité verrouillent d'abord la demande, puis le profil si nécessaire, dans cet ordre. Unicité SQL en dernier rempart pour les acceptations concurrentes d'un même donneur sur deux demandes. Si une répétition concerne le même engagement actif, retourner cet engagement (200), pas un doublon. Traiter les deadlocks par retry borné et traduire les conflits en 409. Le serveur vérifie l'expiration avec son horloge, même si le job de nettoyage est en retard.

Pseudo-code :

```text
@Transactional accept(requestId, authenticatedUser):
  request = lockRequest(requestId)
  donor = lockDonorProfile(authenticatedUser.id)
  verifyAccountAndDonorProfile()
  if existingActiveEngagementForSameRequest: return existing
  verifyRequestOpenAndNotExpired()
  verifyRequesterIsNotDonor()
  verifyDeclaredGroupAndAvailability()
  verifyNoOtherActiveEngagement()
  expireOverdueReservationsForThisRequest()
  if reservedCount + confirmedCount >= target: conflict
  insert RESERVED with reservedUntil = min(now + configuredTTL, expiresAt)
  recomputeRequestStatus()
  insert notification and outbox in same transaction
  return engagement
```

La durée de réservation (proposition de test : 2 h) doit être paramétrable et validée avec les partenaires. Les réservations expirées d'autres demandes sont libérées par un job périodique, pas par une écriture hors ordre de verrouillage. En cas de retard du job, une nouvelle tentative peut temporairement être refusée.

### 7.5 Diagrammes d'états

**Demande :**

```mermaid
stateDiagram-v2
  [*] --> PENDING_REVIEW
  PENDING_REVIEW --> OPEN: validation
  PENDING_REVIEW --> REJECTED: refus
  PENDING_REVIEW --> CANCELLED: annulation
  PENDING_REVIEW --> EXPIRED: delai depasse
  OPEN --> RESERVED: capacite atteinte
  RESERVED --> OPEN: place liberee avant expiration
  RESERVED --> FULFILLED: tous dons confirmes
  OPEN --> CANCELLED: annulation autorisee
  RESERVED --> CANCELLED: annulation autorisee
  OPEN --> EXPIRED: date limite
  RESERVED --> EXPIRED: date limite
  FULFILLED --> [*]
  CANCELLED --> [*]
  EXPIRED --> [*]
  REJECTED --> [*]
```

**Engagement / don :**

```mermaid
stateDiagram-v2
  [*] --> RESERVED: acceptation atomique
  RESERVED --> CONFIRMED: preuve du centre verifiee
  RESERVED --> CANCELLED: annulation autorisee
  RESERVED --> EXPIRED: reservation expiree
  CONFIRMED --> [*]
  CANCELLED --> [*]
  EXPIRED --> [*]
```

`FULFILLED` signifie que le nombre cible de dons a été confirmé ; ne signifie pas que le patient a été transfusé. En absence d'intégration avec un centre, afficher « engagement » et utiliser des confirmations simulées dans la démonstration uniquement. Une demande expirée ou annulée conserve ses dons déjà confirmés ; les réservations restantes passent à EXPIRED ou CANCELLED dans la même transaction. Une annulation par le demandeur après un don confirmé doit passer par la modération. Une confirmation tardive exceptionnelle exige un workflow audité distinct (hors MVP).

### 7.6 Séquence : notification temps réel

```mermaid
sequenceDiagram
  participant F as React
  participant W as STOMP Gateway
  participant A as Backend
  participant D as MySQL
  F->>W: CONNECT avec JWT Clerk
  W->>W: Authentifier et associer principal sub
  F->>W: SUBSCRIBE /user/queue/notifications
  A->>D: Sauver notification + outbox
  A->>D: Commit puis worker lit evenement
  A->>W: Envoyer au principal destinataire
  W-->>F: Notification id + type
  F->>A: GET /api/notifications
  A-->>F: Historique persistant
  F->>A: PATCH /api/notifications/id/read
```

Livraison au moins une fois : le client déduplique par ID. Une diffusion WebSocket ne garantit pas la lecture. Au reconnect, récupérer les notifications par REST. Ne pas diffuser les informations médicales sur un topic public.

## 8. Contrat API

Préfixe `/api`, JSON, timestamps ISO 8601 UTC, authentification `Authorization: Bearer <Clerk session token>`. Les routes sont proposées, aucune n'est déclarée existante dans le dépôt.

| Méthode | Route | Accès / objectif |
|---|---|---|
| GET | /api/users/me | Authentifié ; profil local ou 404 PROFILE_NOT_FOUND |
| POST | /api/users/onboarding | Authentifié ; création USER idempotente |
| PATCH | /api/users/me/mode | USER ; préférences |
| GET | /api/donors/me | USER ; profil propre ou 404 |
| PUT | /api/donors/me | USER ; création/modification de son profil donneur |
| PATCH | /api/donors/me/availability | Profil donneur ; disponibilité |
| PUT | /api/donors/me/location | Profil donneur ; consentement et position |
| DELETE | /api/donors/me/location | Profil donneur ; retrait du consentement et effacement |
| GET | /api/centers | USER ; centres vérifiés |
| POST | /api/requests | USER ; création PENDING_REVIEW |
| GET | /api/requests/my | USER ; ses demandes |
| GET | /api/requests/compatible | USER avec profil donneur ; liste filtrée |
| GET | /api/requests/{id} | Propriétaire, admin autorisé ou donneur candidat/engagé ; DTO adapté |
| POST | /api/requests/{id}/cancel | Propriétaire ; état autorisé |
| POST | /api/requests/{id}/accept | Donneur valide ; transaction |
| GET | /api/donations/my | Donneur ; historique propre |
| POST | /api/donations/{id}/cancel | Donneur propriétaire ; état autorisé |
| GET | /api/notifications | Utilisateur ; ses notifications |
| PATCH | /api/notifications/{id}/read | Propriétaire ; lecture |
| POST | /api/requests/{id}/reports | USER ayant accès à la demande |
| GET | /api/admin/requests | ADMIN ; modération |
| POST | /api/admin/requests/{id}/approve | ADMIN ; vérification préalable |
| POST | /api/admin/requests/{id}/reject | ADMIN ; motif structuré |
| POST | /api/admin/donations/{id}/confirm | ADMIN autorisé ; preuve institutionnelle, audit |
| GET | /api/admin/users | ADMIN ; informations minimales |
| PATCH | /api/admin/users/{id}/status | ADMIN ; suspendre/réactiver et auditer |
| POST | /api/admin/centers | ADMIN ; créer centre |
| PATCH | /api/admin/centers/{id} | ADMIN ; modifier/vérifier centre |
| GET | /api/admin/reports | ADMIN ; signalements |
| PATCH | /api/admin/reports/{id} | ADMIN ; résolution |
| GET | /api/admin/stats | ADMIN ; agrégats |

### 8.1 Exemples de payloads

`POST /api/users/onboarding`

```json
{"displayName":"Utilisateur test","activeMode":"DONOR"}
```

Réponse `GET /api/users/me` :

```json
{"id":15,"displayName":"Utilisateur test","role":"USER","activeMode":"DONOR","hasDonorProfile":true,"accountStatus":"ACTIVE"}
```

`PATCH /api/users/me/mode` :

```json
{"activeMode":"REQUESTER"}
```

`POST /api/requests` :

```json
{"centerId":3,"bloodType":"A_POS","urgency":"HIGH","targetDonors":2,"expiresAt":"2026-12-01T12:00:00Z"}
```

Réponse 201 :

```json
{"id":42,"status":"PENDING_REVIEW","targetDonors":2,"reservedCount":0,"confirmedCount":0}
```

`POST /api/requests/42/accept` : corps vide ; identité dérivée du JWT. Réponse 201 :

```json
{"id":51,"requestId":42,"status":"RESERVED","reservedUntil":"2026-12-01T10:00:00Z"}
```

Dates et valeurs fictives ; le serveur calcule la date effective. La confirmation administrative doit inclure une référence de vérification non médicale selon le protocole retenu ; ajouter une colonne ou table de preuve avant d'activer cette fonctionnalité en production. Ne pas stocker des documents médicaux dans le MVP.

Erreur uniforme (exemple) :

```json
{"status":409,"code":"REQUEST_CAPACITY_REACHED","message":"Cette demande a atteint sa capacité.","traceId":"example-trace-id"}
```

| HTTP | Signification |
|---|---|
| 200 / 201 / 204 | Succès, création, opération sans contenu |
| 400 | Données invalides |
| 401 | Token absent, expiré ou invalide |
| 403 | Accès interdit, compte suspendu ou profil insuffisant |
| 404 | Ressource inexistante ou non visible |
| 409 | Conflit métier, état invalide, réservation concurrente |
| 429 | Trop de requêtes |
| 500 | Erreur interne générique, sans stack trace |

Utiliser des DTO distincts pour chaque écran ; ne jamais sérialiser directement les entités JPA. Pagination `page=0&size=20` avec `items`, `page`, `size`, `totalElements`. Liste de demandes donneur : groupe, centre public, urgence déclarée, distance approximative, disponibilité de places ; pas d'identité du patient. Liste demandeur : compteurs et statut des engagements, sans coordonnées privées.

## 9. Sécurité et Clerk

### 9.1 Authentification vs autorisation

| Contrôle | Responsable |
|---|---|
| Inscription, vérification email, connexion, session | Clerk |
| Signature JWT, issuer, expiration, nbf, audience si configurée, azp selon politique | Spring Security |
| Association JWT `sub` vers `users.clerk_id` | Backend |
| Rôle USER / ADMIN et suspension | MySQL + backend |
| Propriété des demandes, engagements, notifications | Services métier |
| Affichage du mode et navigation | React |

Ne jamais utiliser le mode comme frontière de sécurité. Aucun utilisateur ne peut s'attribuer ADMIN via onboarding, PATCH ou métadonnées client. Administrateur initial provisionné par procédure opérateur contrôlée (identifiant Clerk vérifié, migration ou commande administrative auditée), jamais via formulaire public. Pas de mot de passe ni de JWT persistant dans MySQL, ni de secret Clerk dans le frontend. Le backend reste l'unique source de vérité des rôles. Utiliser `getToken()` de Clerk pour les appels API ; ne pas copier le jeton dans localStorage.

### 9.2 Matrice d'autorisation

| Action | USER sans profil donneur | USER avec profil donneur | ADMIN |
|---|---|---|---|
| Changer de mode / créer une demande | Oui | Oui | Non (espace séparé) |
| Modifier son profil donneur | Oui | Oui | Non |
| Accepter une demande | Non | Oui, conditions métier | Non |
| Consulter ses demandes / notifications | Oui | Oui | Notifications propres |
| Consulter ses engagements | Non | Oui | Non |
| Modifier demande d'autrui | Non | Non | Modération seulement |
| Gérer centres et suspensions | Non | Non | Oui |
| Confirmer un don | Non | Non | Oui, preuve vérifiée |

Les droits USER sont indépendants du mode affiché. Toutes les opérations excluent les comptes suspendus sauf le traitement explicite de leur état par l'administration.

### 9.3 Intégration technique

- Ajouter `spring-boot-starter-oauth2-resource-server` (vérifier le nom/version compatible avec le BOM retenu).
- Configurer `spring.security.oauth2.resourceserver.jwt.issuer-uri` si l'émetteur fournit la découverte attendue, ou `jwk-set-uri` et un validateur explicite de l'issuer. Vérifier la configuration réelle dans Clerk, ne pas inventer d'URL.
- Définir les validateurs JWT : signature asymétrique et algorithmes autorisés, issuer exact, expiration, not-before, audience si utilisée, authorized party (`azp`) selon les origines prévues et politique de session. Tester le comportement de rotation des clés.
- Configurer `SecurityFilterChain` sans session serveur pour REST Bearer ; autoriser seulement les routes publiques explicitement choisies, CORS limité aux origines de l'application. Désactiver CSRF uniquement pour les endpoints stateless Bearer qui n'utilisent pas l'authentification par cookie ; traiter séparément WebSocket et éventuels webhooks.
- Mapper le rôle depuis la base à chaque requête ou via cache court invalidable ; vérifier suspension. Ne pas accepter un rôle fourni par le client.
- Remplacer les classes vides `JwtService` et `JwtAuthenticationFilter` par les mécanismes Resource Server ou les supprimer si inutiles ; retirer `app.jwt.secret` et JJWT si non utilisés.
- Clerk webhooks facultatifs pour synchroniser certains événements de compte. Vérifier leur signature et gérer les répétitions. Ils ne sont pas nécessaires à l'onboarding à la première connexion. Prévoir la gestion de suppression/révocation et la conservation des historiques.
- STOMP : authentifier le frame CONNECT avec le token, associer le principal stable (sub), autoriser uniquement les abonnements privés prévus, refuser les SEND arbitraires ; contrôler expiration/révocation/suspension et fermer les sessions concernées. Limiter les connexions et la taille des messages.

### 9.4 Risques et mesures

| Risque | Mesure |
|---|---|
| IDOR : consulter demande ou historique d'autrui | Vérifier le propriétaire et la visibilité à chaque requête |
| Escalade de privilège | DTO en liste blanche, rôle serveur, audit |
| Double réservation | Verrou SQL + contrainte unique + transaction |
| Localisation abusive | Consentement, précision limitée, TTL, aucun affichage de position privée |
| Fausse demande / spam | Modération, quotas, signalement, centre vérifié |
| Fuite de secrets | .gitignore, variables d'environnement, rotation |
| Injection / XSS | JPA paramétré, validation, échappement React, CSP |
| Fuite via logs / websocket | Redaction, destinations privées, logs minimaux |
| Défaillance notification | Outbox, retry borné, récupération REST |
| Risque médical | Validation institutionnelle, aucun diagnostic, données fictives en démo |

Avant production au Maroc, faire vérifier les obligations relatives aux données personnelles et de santé, aux transferts de données vers les fournisseurs externes, à la conservation et aux formalités auprès des organismes compétents. Aucun avis juridique n'est établi ici.

### 9.5 Révocation et cycle de vie des comptes

La validation hors ligne d'un JWT signé ne constate pas nécessairement la révocation d'une session ou la suppression d'une identité chez Clerk avant l'expiration du jeton. La déconnexion purge l'état privé du navigateur, mais ne garantit pas à elle seule le rejet immédiat d'une copie d'un JWT encore valide. Aucun délai de révocation immédiate externe n'est promis dans le MVP.

Le statut MySQL doit être contrôlé à chaque opération protégée : une suspension locale bloque l'opération suivante, y compris pour ADMIN, même si le JWT n'a pas expiré. Une nouvelle tentative d'onboarding ne réactive pas un compte existant et le switch ne change pas son statut. Les connexions privées éventuelles doivent également appliquer la politique de suspension et être fermées lorsqu'elle est détectée.

Sans webhook obligatoire, l'onboarding seul ne synchronise pas suppressions, révocations ou modifications d'identité externes. Le plan doit définir une procédure opérateur de rapprochement (identité externe vérifiée, suspension locale si nécessaire, contrôle du résultat) et préciser les limites de détection entre deux rapprochements. Aucun effacement en cascade des historiques ni réactivation automatique sur présentation d'un ancien jeton. Si une invalidation externe plus rapide devient requise, évaluer une vérification en ligne ou des événements Clerk signés, idempotents et rejouables ; ce mécanisme supplémentaire ne fait pas partie de D04. La procédure devra être validée sur l'instance Clerk de développement.

## 10. Organisation du code

### 10.1 Backend (package existant `com.blood.bloodlink`)

```text
backend/
  pom.xml
  .env.example
  src/main/java/com/blood/bloodlink/
    BloodlinkApplication.java
    config/       SecurityConfig, CorsConfig, WebSocketConfig
    security/     ClerkPrincipalService, JwtValidators, StompAuthInterceptor
    enums/        Role, UserMode, BloodType, RequestStatus, DonationStatus, ...
    entity/       User, DonorProfile, CollectionCenter, BloodRequest,
                  Donation, Notification, NotificationOutbox, AuditLog, Report
    repository/   Un repository JPA par agrégat
    dto/          Requests, Responses, PageResponse, ApiError
    mapper/       Conversion entités / DTO
    controller/   UserController, DonorController, BloodRequestController,
                  DonationController, CenterController, NotificationController,
                  AdminController, ReportController
    service/      UserService, DonorService, BloodRequestService, MatchingService,
                  DonationService, NotificationService, AdminService, AuditService
    job/          ReservationExpiryJob, RequestExpiryJob, NotificationOutboxJob
    exception/    GlobalExceptionHandler, BusinessException
  src/main/resources/
    application.properties
    application-dev.properties
    db/migration/V1__initial_schema.sql
  src/test/java/com/blood/bloodlink/
```

Contrôleur : HTTP, validation DTO, délégation. Service : règles métier et transactions. Repository : accès base et verrous. Entité : persistance. Mapper : projections sûres. Configuration : sécurité et infrastructure. Ne pas placer toute la logique dans les contrôleurs.

### 10.2 Frontend

```text
frontend/src/
  main.tsx                 # ClerkProvider + QueryClientProvider + Router
  App.tsx                  # Routes et layouts
  api/
    axios.ts               # Client HTTP existant à adapter
    users.ts, donors.ts, requests.ts, donations.ts, notifications.ts, admin.ts
  auth/
    AuthGuard.tsx
    AdminGuard.tsx
    OnboardingGuard.tsx
    useAuthenticatedApi.ts
  layouts/
    DonorLayout.tsx
    RequesterLayout.tsx
    AdminLayout.tsx
  pages/
    auth/SignInPage.tsx, SignUpPage.tsx, OnboardingPage.tsx
    donor/Dashboard.tsx, Profile.tsx, Requests.tsx, History.tsx
    requester/Dashboard.tsx, CreateRequest.tsx, RequestDetails.tsx, History.tsx
    admin/Dashboard.tsx, Requests.tsx, Users.tsx, Centers.tsx, Reports.tsx
    shared/Notifications.tsx, Settings.tsx, NotFound.tsx
  components/
    ModeSwitcher.tsx, Navbar.tsx, Sidebar.tsx, RequestCard.tsx,
    BloodTypeBadge.tsx, StatusBadge.tsx, CenterMap.tsx, Loading.tsx
  hooks/                   # useMe, useNotifications, useStomp
  types/                   # DTO TypeScript alignés sur contrat API
  store/                   # Préférences UI temporaires
  assets/
```

React Router : layouts imbriqués avec Outlet ; guards pour expérience utilisateur, pas pour sécurité serveur. TanStack Query : cache par identité et invalidation lors des mutations. Purger le cache et fermer le WebSocket à la déconnexion ou au changement de compte. Éviter les appels protégés avant que Clerk ait terminé son chargement. L'API authentifiée doit récupérer un jeton frais ; ne pas configurer un header fixe au démarrage.

## 11. Installation et déploiement

### 11.1 Prérequis

Git, JDK compatible avec le Spring Boot effectivement retenu, Node.js compatible avec Vite, MySQL 8, compte Clerk de développement. Vérifier les versions avec `java -version`, `node -v`, `npm -v`. L'archive contient les wrappers Maven et un package-lock ; ne pas présumer que les versions actuellement déclarées sont résolubles.

```bash
git clone https://github.com/anasarbay-codes/bloodlink_project.git
cd bloodlink_project
```

Dépôt privé : utiliser son propre compte GitHub autorisé. Ne pas partager les jetons personnels.

### 11.2 Configuration proposée

Frontend `.env.local` (exemples, noms à aligner avec le code) :

```dotenv
VITE_CLERK_PUBLISHABLE_KEY=pk_test_REPLACE_ME
VITE_API_BASE_URL=http://localhost:8080/api
VITE_WS_URL=ws://localhost:8080/ws
```

Backend : variables à fournir au processus Java (PowerShell, IDE, conteneur ou gestionnaire de secrets). Un fichier `.env` n'est pas automatiquement chargé par Spring Boot sans configuration supplémentaire.

```dotenv
DB_URL=jdbc:mysql://localhost:3306/bloodlink
DB_USERNAME=bloodlink_app
DB_PASSWORD=REPLACE_ME
CLERK_ISSUER_URI=REPLACE_WITH_ACTUAL_ISSUER
CLERK_JWK_SET_URI=REPLACE_WITH_ACTUAL_JWKS_IF_REQUIRED
APP_CORS_ALLOWED_ORIGINS=http://localhost:5173
```

Exemple de configuration cible, à adapter après choix du validateur :

```properties
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.jpa.show-sql=false
spring.security.oauth2.resourceserver.jwt.issuer-uri=${CLERK_ISSUER_URI}
app.cors.allowed-origins=${APP_CORS_ALLOWED_ORIGINS}
```

Créer la base et un utilisateur SQL dédié à privilèges minimaux ; idéalement séparer le compte de migration du compte applicatif en production. Flyway applique V1. Ne pas utiliser `ddl-auto=update` en production. Les secrets réels ne doivent jamais être commités ; conserver uniquement `.env.example` avec placeholders.

### 11.3 Démarrage local (après implémentation et configuration)

Backend sous Windows PowerShell, avec variables déjà chargées :

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Linux/macOS : `./mvnw test` puis `./mvnw spring-boot:run`.

Frontend dans un autre terminal :

```bash
cd frontend
npm ci
npm run dev
```

Build : `npm run build` et `npm run lint` côté frontend ; `mvnw.cmd clean verify` sous Windows côté backend. L'archive actuelle n'est pas un produit BloodLink fonctionnel complet ; ces commandes sont une procédure cible, non un résultat de test.

### 11.4 Déploiement cible

Frontend statique servi en HTTPS ; backend Java derrière reverse proxy ; MySQL sur réseau privé ; configuration Clerk de production ; migrations contrôlées, sauvegardes et restauration testées. Vérifier les origines CORS/azp, les callbacks et le proxy WebSocket. Ne pas exposer la base ni les endpoints d'administration de l'infrastructure sur Internet. En démonstration, utiliser comptes de test et données fictives. Respecter l'attribution et les conditions d'usage des tuiles OpenStreetMap ; choisir un fournisseur adapté si la charge augmente.

## 12. Tests et critères de validation

### 12.1 Plan de tests

| ID | Scénario | Résultat attendu |
|---|---|---|
| T01 | Inscription Clerk puis onboarding DONOR | Un seul USER, dashboard donneur |
| T02 | Répéter onboarding | Aucun compte dupliqué, aucun rôle modifié |
| T03 | Switch puis reconnexion | Dernier mode restauré, historiques préservés |
| T04 | JWT absent/expiré/mauvais issuer | 401 |
| T05 | USER appelle API admin | 403 |
| T06 | USER fournit role=ADMIN dans onboarding | Rejet ou champ non accepté ; reste USER |
| T07 | Accéder à historique d'un autre compte | 403/404 ; aucune donnée divulguée |
| T08 | Donneur sans profil accepte demande | 403 |
| T09 | Donneur accepte sa propre demande | Refus métier |
| T10 | Créer demande avec centre non vérifié | Refus |
| T11 | Modération puis matching | Seuls candidats autorisés notifiés |
| T12 | Deux donneurs acceptent simultanément une dernière place | Un succès et un conflit, jamais deux réservations |
| T13 | Même donneur accepte deux demandes simultanément | Une seule réservation active |
| T14 | Expiration d'une réservation | Place libérée si demande encore valide |
| T15 | Confirmation vérifiée de tous les dons | FULFILLED |
| T16 | Annulation/expiration de demande | Réservations restantes terminées ; historique conservé |
| T17 | Abonnement STOMP d'un autre utilisateur | Refus, aucune notification privée divulguée |
| T18 | Perte de connexion puis reconnexion | Notifications récupérables via REST |
| T19 | Révocation du consentement | Coordonnées supprimées et alertes géolocalisées arrêtées |
| T20 | Compte suspendu | Accès métier refusé et sessions STOMP concernées fermées |
| T21 | Outbox rediffuse un événement | Pas de doublon visible côté client |
| T22 | Changement de compte dans navigateur | Aucun cache de l'ancien utilisateur affiché |

Tests unitaires JUnit : matching, transitions, validateurs ; tests d'intégration Spring Boot avec MySQL réel de test (Testcontainers à ajouter si retenu), notamment verrous et contraintes ; tests MVC/Security avec JWT de test et cas de validation réelle en environnement Clerk de développement ; tests frontend avec Vitest/React Testing Library (à ajouter), E2E Playwright (option). Ne pas substituer H2 au test de concurrence MySQL. CI : compilation, lint, tests, vérification de migrations. Les résultats de tests restent à produire.

### 12.2 Définition du MVP terminé

Un évaluateur peut créer deux comptes de test, choisir des modes différents, compléter un profil donneur, créer et modérer une demande, voir le matching, accepter une demande, recevoir les notifications, consulter les historiques et changer de mode. Les refus d'accès et la concurrence sont démontrés. README d'installation reproductible, migrations versionnées, données de démonstration et documentation API fournis. Confirmation médicale réelle désactivée sans partenariat ; toute simulation clairement signalée.

## 13. Organisation de l'équipe et roadmap

### 13.1 Backlog proposé (ordre de dépendance, pas de calendrier imposé)

| Lot | Tâches | Livrable / dépendance |
|---|---|---|
| L0 Fondations | Aligner versions, choisir MySQL, config Git, conventions, Clerk dev | Builds vérifiés |
| L1 Identité | User, migrations, Resource Server, onboarding, guards, switch | Deux espaces accessibles ; L0 |
| L2 Donneur et centres | Profils, disponibilité, consentement, centres admin | Données de matching ; L1 |
| L3 Demandes | CRUD limité, modération, états, historiques | Demandes publiées ; L1-L2 |
| L4 Matching | Groupe identique, distance, pagination, carte | Liste compatible ; L2-L3 |
| L5 Engagement | Transaction, verrou, expiration, historique | Capacité protégée ; L3-L4 |
| L6 Temps réel | Notifications, outbox, STOMP sécurisé | Alertes et reprise ; L1-L5 |
| L7 Administration | Stats, signalements, suspension, audit | Supervision ; L1-L6 |
| L8 Qualité | Tests, sécurité, données fictives, README, démo | MVP livrable ; tous lots |

### 13.2 Répartition type (à adapter à la taille de l'équipe)

| Responsabilité | Travail |
|---|---|
| Backend identité / données | Clerk, Spring Security, User, Flyway, DTO communs |
| Backend métier | Demandes, matching, engagements, transactions |
| Frontend | Onboarding, layouts, dashboards, formulaires, carte |
| Temps réel / qualité | STOMP, outbox, tests concurrence, CI, documentation |

Chaque fonctionnalité doit avoir un responsable, un reviewer, des critères d'acceptation et une issue GitHub. Définir les contrats DTO ensemble avant de développer frontend et backend en parallèle. Si l'équipe est petite, regrouper les responsabilités.

### 13.3 Git et conventions

- `main` protégée, pull requests et revue ; branche `feat/clerk-auth`, `feat/onboarding`, `feat/request-locking`, etc.
- Commits lisibles : `feat: add donor onboarding`, `fix: prevent duplicate reservation`, `test: cover concurrent acceptance`.
- Ne jamais commiter `.env`, clés, dumps contenant des données réelles, `node_modules`, `target`.
- Une migration SQL déjà appliquée n'est pas réécrite ; ajouter V2, V3, etc.
- OpenAPI à maintenir (outil compatible à choisir), DTO et enums synchronisés avec TypeScript.
- Revue commune de sécurité avant fusion des lots identité, réservation et WebSocket.

### 13.4 Checklist de livraison

- [ ] Stack et versions confirmées par build reproductible
- [ ] Clerk configuré, JWT validé et rôles contrôlés
- [ ] Onboarding et switch testés
- [ ] Migrations MySQL et données de test disponibles
- [ ] Demandes, modération et matching fonctionnels
- [ ] Réservations atomiques et expiration testées
- [ ] Historiques isolés et notifications privées
- [ ] Interface responsive et carte fonctionnelle
- [ ] Administration, audit et signalements selon périmètre
- [ ] Tests automatisés et CI verts
- [ ] README et procédure de démonstration validés sur un autre PC
- [ ] Aucune donnée réelle ni secret dans le dépôt

## 14. Décisions et références

### 14.1 Décisions validées et points à confirmer

Les décisions suivantes sont validées par la demande du 6 décembre 2026. Elles remplacent les statuts « proposition » antérieurs pour l'identité et les utilisateurs uniquement. Comportements et critères : [spécification 001-user-auth](../specs/001-user-auth/spec.md). Elles ne constituent pas une intégration déjà réalisée.

| ID | Décision validée |
|---|---|
| D01 | Spring Security OAuth2 Resource Server vérifie les JWT Clerk ; aucune génération locale de JWT d'authentification |
| D02 | Table `users` avec identifiant local et `clerk_id` unique, dérivé du `sub` validé |
| D03 | Rôles USER/ADMIN stockés dans MySQL, USER par défaut ; base locale source de vérité du rôle et du statut |
| D04 | Création du compte local lors de l'onboarding idempotent, sans webhook obligatoire |
| D05 | Mode actif DONOR/REQUESTER persistant dans MySQL, indépendant des permissions |
| D06 | Attribution ADMIN contrôlée côté serveur ; premier ADMIN provisionné par un opérateur autorisé, jamais par inscription publique |
| D07 | Composants préconstruits Clerk SignUp, SignIn et UserButton, évolutifs et personnalisables |
| D08 | MySQL 8 pour le MVP |

Contraintes associées : React récupère les jetons via le SDK Clerk ; Axios transmet un jeton valide dans `Authorization: Bearer`. Clerk crée et signe les jetons. Vérifier signature, issuer exact, expiration, not-before, authorized party et audience selon la configuration Clerk réelle ; documenter les valeurs attendues et la politique des claims absents au plan, sans inventer d'audience. L'identité vient du `sub` validé ; jamais d'un identifiant ou rôle fourni par le navigateur. Vérifier côté backend autorisations, propriété et statut pour chaque opération protégée ; pour ce lot, aucun cache de droits ne doit contourner une suspension lors de l'opération suivante. CORS limité aux origines autorisées. Aucun mot de passe ni JWT dans MySQL, aucun stockage manuel de JWT dans localStorage, aucun secret dans le frontend, Git ou les logs.

#### Rapprochement documentaire et points pour le plan

- `GET /api/users/me`, `POST /api/users/onboarding` et `PATCH /api/users/me/mode` correspondent aux sections 7 et 8 : aucune divergence de route ni modification du contrat ici. Confirmer payloads, statuts de répétition/concurrence et erreurs au plan ; distinguer compte absent (`404 PROFILE_NOT_FOUND` proposé) et panne.
- L'exemple d'onboarding utilise `displayName`, alors que la demande propose prénom et nom dans SignUp. Le plan définira source et restitution sans nouvelle saisie obligatoire injustifiée. Vérification d'email et récupération du mot de passe recommandées sont retenues dans la recette MVP.
- La matrice 9.2 réserve opérations USER et switch aux USER ; ADMIN a un espace séparé. Cette séparation est conservée, aucun héritage automatique des droits USER n'est ajouté. ADMIN conserve son mode stocké sans que celui-ci accorde un droit métier.
- Le README mentionne Hospital et MySQL/MariaDB ; pour ce lot, retenir compte unique USER/ADMIN, deux modes et MySQL 8. Aucun rôle Hospital ajouté. Le README reste inchangé à cette étape.
- Au commit local `c2837821c2f02490c0aa2e594659556d78c25777`, Clerk et JJWT sont déclarés, OAuth2 Resource Server absent. SecurityConfig, CorsConfig, JwtService et JwtAuthenticationFilter sont vides ; Role est aussi une classe vide. Le frontend reste le squelette Vite, sans intégration Clerk effective. Axios utilise `VITE_API_URL` alors que la section 11 propose `VITE_API_BASE_URL`. Des configurations JWT locales subsistent. Ces écarts sont à traiter au plan puis à l'implémentation, sans modification applicative ici.
- Versions, résolution des dépendances, compilation et configuration Clerk réelle restent à vérifier ; aucune incompatibilité effective n'est établie par la lecture seule.
- Définir procédure opérateur et traçabilité, réponse minimale au compte suspendu et rapprochement du cycle de vie externe (9.5). Aucune migration ni commande de provisionnement exécutée ici.
- Validation future : tests unitaires rôle/mode, validation et idempotence ; intégration MySQL 8 pour unicité/concurrence ; sécurité pour JWT absents/expirés/falsifiés, mauvais issuer, nbf, azp/audience selon politique réelle, propriété, escalade et suspension ; recette Clerk de développement pour inscription, vérification, récupération, connexion, switch et déconnexion. Vérifier rotation des clés et absence de fuite intercomptes. Aucun de ces tests exécuté pendant la spécification.

Les autres décisions métier conservent leur statut antérieur :

| Décision | Statut |
|---|---|
| Clerk pour l'authentification | Confirmé par l'utilisateur |
| React / Spring Boot / MySQL ou MariaDB / STOMP / Leaflet | Stack fourni |
| Compte unique, deux modes, admin séparé | Validé pour ce lot ; D02–D06 et matrice 9.2 |
| MySQL 8 plutôt que MariaDB | Validé : D08 |
| Demandeur particulier et non forcément patient | Hypothèse issue du Stack ; README initial mentionne Hospital |
| Centre vérifié, modération avant publication | Proposition de sûreté et de confiance |
| Institution distincte et confirmation réelle | À définir avec partenaire ; pas de protocole légal vérifié |
| Groupe identique pour matching MVP | Proposition conservatrice, non validation médicale |
| Une réservation active par donneur | Proposition métier |
| Rayon 20 km, TTL position 24 h, réservation 2 h | Valeurs de test configurables, à valider |
| Artemis différé, Flyway et outbox ajoutés | Propositions techniques |
| Données de preuve, consentements détaillés et conservation | À formaliser avant production |

### 14.2 Références de travail

Sources internes : `Stack.txt`, `bloodlink_project-main.zip`, échanges de conception avec l'équipe. Documentation externe à consulter lors de l'implémentation (liens de référence, non vérifiés dans cette rédaction) :

- Clerk : https://clerk.com/docs
- Spring Security : https://docs.spring.io/spring-security/reference/
- Spring Boot : https://docs.spring.io/spring-boot/
- React : https://react.dev/
- MySQL : https://dev.mysql.com/doc/
- Leaflet : https://leafletjs.com/reference.html
- OpenStreetMap : https://www.openstreetmap.org/
- Mermaid : https://mermaid.js.org/
- OWASP API Security : https://owasp.org/API-Security/

### 14.3 Utilisation de ce document

Placer le fichier dans `docs/BloodLink_Architecture_et_Conception.md` ou à la racine du dépôt. GitHub peut afficher les blocs `mermaid`. Les représentations de cas d'utilisation et de déploiement sont des diagrammes de flux Mermaid inspirés de l'UML ; elles ne prétendent pas reproduire toute la notation UML formelle. Pour une soutenance exigeant UML strict, les reproduire dans un outil UML. Mettre à jour ce document en même temps que les décisions techniques et les migrations.
