# Feature Specification: BloodLink — Authentification et gestion des utilisateurs

**Feature Branch**: `chore/setup-speckit` (branche conservée ; dossier indépendant de la branche)

**Created**: 2026-12-06

**Status**: Draft — relue, en attente de validation explicite de l'utilisateur

**Input**: Demande `/speckit.specify` : authentification, compte unique, onboarding idempotent, rôles USER/ADMIN, modes DONOR/REQUESTER persistants, protection des comptes et ressources. Lot P0 du MVP académique en binôme ; échéance le 11 décembre 2026 inclus. Décisions techniques validées centralisées dans l'architecture, section 14.1.

## User Scenarios & Testing *(mandatory)*

Les priorités P1/P2 ordonnent les parcours à l'intérieur du lot P0 ; tous restent requis pour la recette. Chaque parcours se vérifie séparément avec les comptes et états initiaux indiqués.

### User Story 1 - S'inscrire et se connecter (Priority: P1)

En tant que visiteur, je veux créer mon identité avec prénom, nom, email et mot de passe, vérifier mon email et me connecter pour accéder à mon compte.

**Why this priority**: Une identité vérifiée conditionne les parcours privés.

**Independent Test**: Avec un email de test, réaliser inscription, vérification, connexion et récupération du mot de passe ; vérifier les accès privés.

**Acceptance Scenarios**:

1. **Given** un visiteur sans compte, **When** il termine l'inscription et la vérification d'email, **Then** il est authentifié et accède au choix de son mode initial.
2. **Given** une identité existante, **When** les identifiants sont corrects, **Then** la connexion réussit ; un mot de passe incorrect ne donne aucun accès privé.
3. **Given** un mot de passe oublié, **When** la récupération par email est terminée, **Then** l'utilisateur peut se reconnecter avec son nouveau mot de passe.
4. **Given** un visiteur ou une session invalide, **When** un profil privé, une annonce ou une fonction métier est demandé, **Then** aucune donnée protégée n'est divulguée et une connexion est demandée.
5. **Given** un email non vérifié, **When** l'utilisateur tente de poursuivre, **Then** la vérification reste requise avant onboarding et accès métier.

### User Story 2 - Configurer un compte unique (Priority: P1)

En tant qu'utilisateur authentifié, je veux choisir DONOR ou REQUESTER au premier accès, puis retrouver le même compte à chaque connexion.

**Why this priority**: Le compte local relie l'identité aux données BloodLink.

**Independent Test**: Avec une identité sans compte local, soumettre le choix initial, le répéter puis lancer deux soumissions concurrentes ; vérifier l'unicité et les valeurs conservées.

**Acceptance Scenarios**:

1. **Given** une identité authentifiée sans compte local, **When** l'application recherche son compte, **Then** elle propose l'onboarding et bloque les fonctions métier.
2. **Given** un choix DONOR ou REQUESTER, **When** l'onboarding réussit, **Then** un seul compte actif de rôle USER est créé et l'espace choisi s'ouvre.
3. **Given** un compte existant, y compris ADMIN ou suspendu, **When** l'onboarding est rejoué avec un autre mode, **Then** aucun doublon ni changement de rôle, statut ou mode n'a lieu ; un compte suspendu reste bloqué.
4. **Given** deux soumissions concurrentes valides pour la même identité, **When** elles aboutissent, **Then** un seul compte existe et les résultats convergent vers son mode enregistré, sans annoncer un second compte.
5. **Given** un USER actif déjà configuré, **When** il se reconnecte, **Then** il retrouve directement son espace dans le mode enregistré.
6. **Given** un mode absent ou autre que DONOR/REQUESTER, **When** il est soumis, **Then** il est refusé sans création ni modification du compte.

### User Story 3 - Changer de mode sans perdre son activité (Priority: P1)

En tant que USER actif, je veux passer de DONOR à REQUESTER et inversement sans reconnexion, tout en conservant mes données.

**Why this priority**: Le compte unique doit permettre les deux usages.

**Independent Test**: Préparer un USER avec données dans les deux usages ; changer de mode dans les deux sens, actualiser et se reconnecter.

**Acceptance Scenarios**:

1. **Given** un USER configuré actif, **When** le changement de mode est confirmé par le service, **Then** le nouvel espace s'ouvre avec la même identité, session et rôle.
2. **Given** un switch réussi, **When** l'utilisateur actualise puis se reconnecte, **Then** le dernier mode confirmé est restauré.
3. **Given** des profils, annonces, engagements et historiques, **When** le mode change, **Then** toutes ces données restent conservées ; la disponibilité donneur et les engagements ne sont pas annulés.
4. **Given** un refus ou une panne pendant le switch, **When** aucun succès n'est confirmé, **Then** l'espace courant reste affiché avec une erreur permettant de réessayer ; si le résultat est incertain, l'état enregistré est relu avant navigation.
5. **Given** une demande du mode déjà actif, **When** elle réussit, **Then** aucun autre changement n'a lieu ; une valeur invalide est refusée sans effet.
6. **Given** un USER sans profil donneur, **When** il choisit DONOR, **Then** l'espace s'ouvre et demande de compléter le profil avant les actions qui l'exigent.

### User Story 4 - Protéger les comptes et privilèges (Priority: P1)

En tant qu'utilisateur, je veux garder mes données privées ; en tant qu'opérateur autorisé, je veux désigner le premier administrateur et faire respecter les suspensions.

**Why this priority**: Les droits doivent être contrôlés indépendamment de l'écran affiché.

**Independent Test**: Avec deux USER, un ADMIN et un compte suspendu, vérifier propriété, refus et provisionnement opérateur hors inscription publique.

**Acceptance Scenarios**:

1. **Given** un USER dans l'un ou l'autre mode, **When** il demande une opération ADMIN, **Then** l'accès est refusé sans effet ni divulgation.
2. **Given** des identifiants, rôle ou statut manipulés dans le navigateur, **When** l'utilisateur tente de substituer une identité ou de s'élever ADMIN, **Then** la tentative est refusée et les droits enregistrés restent inchangés.
3. **Given** deux propriétaires distincts, **When** l'un tente de lire ou modifier une ressource privée de l'autre sans droit explicite, **Then** aucune donnée n'est divulguée ni modifiée, quel que soit le mode.
4. **Given** un compte suspendu, même ADMIN, **When** une nouvelle opération métier ou administrative est demandée avec une session encore valide, **Then** elle est refusée ; onboarding et switch ne lèvent pas la suspension.
5. **Given** un opérateur autorisé et un compte local existant identifié sans ambiguïté, **When** le premier ADMIN est provisionné, **Then** seul ce compte change de rôle, sans changement de données ou de mode ; répéter l'opération ne crée aucun compte.
6. **Given** un ADMIN actif, **When** il se reconnecte, **Then** son espace d'administration s'ouvre ; les opérations métier USER et le switch restent refusés, conformément à la matrice d'architecture existante.

### User Story 5 - Se déconnecter sans laisser ses données affichées (Priority: P2)

En tant qu'utilisateur sur un navigateur partagé, je veux terminer ma session sans exposer mon activité au compte suivant.

**Why this priority**: La confidentialité doit être maintenue entre deux sessions.

**Independent Test**: Connecter A, charger ses données, se déconnecter puis connecter B ; vérifier l'absence de données de A, y compris après retour arrière.

**Acceptance Scenarios**:

1. **Given** une session avec données chargées, **When** l'utilisateur se déconnecte, **Then** la session applicative est terminée, ses données privées et caches sont purgés et ses connexions privées fermées.
2. **Given** un changement de compte ou une expiration détectée, **When** la session est réévaluée, **Then** aucune donnée de l'ancienne identité n'est montrée à la nouvelle ; une authentification valide est requise pour reprendre l'accès.

### Edge Cases

- Double clic, répétition après délai réseau et concurrence d'onboarding : un compte unique ; le premier état créé avec succès reste la référence.
- Deux onglets changent de mode : le dernier changement enregistré avec succès fait foi ; une relecture restitue cet état. La synchronisation instantanée entre onglets est hors périmètre.
- Session en cours de chargement : aucun affichage privé ni appel métier prématuré ; erreur de chargement distincte d'un compte local absent.
- Service indisponible : aucun accès accordé par défaut, aucun onboarding déduit d'une erreur réseau ; possibilité de réessayer.
- Preuve d'identité absente, expirée, falsifiée, prématurée ou de provenance/destination non admise : refus avant tout effet métier.
- Suspension pendant une session : refus dès l'opération protégée suivante, sans attendre une reconnexion.
- Identité supprimée ou session révoquée chez le fournisseur : ne pas promettre une invalidation immédiate d'une preuve déjà émise ; appliquer les limites documentées dans l'architecture, section 9.5.
- Échec de lecture du statut ou des droits : accès protégé refusé, sans réutiliser un droit fourni par le navigateur.
- Retour arrière après déconnexion : aucun réaffichage des données privées de l'ancien compte.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Proposer inscription avec prénom, nom, email et mot de passe, connexion email/mot de passe, vérification d'email et récupération du mot de passe. La vérification est retenue comme préalable d'accès pour le MVP (US1).
- **FR-002**: Réserver profils autorisés, annonces et fonctions métier aux utilisateurs authentifiés ; l'authentification seule ne donne pas accès aux données privées d'autrui (US1.4, US4.3).
- **FR-003**: Rechercher le compte local après authentification ; seule son absence avérée ouvre l'onboarding (US2.1 ; cas de panne).
- **FR-004**: Accepter uniquement DONOR/REQUESTER à l'onboarding, créer un compte actif unique par identité authentifiée avec rôle USER, puis ouvrir l'espace choisi (US2.2, US2.6).
- **FR-005**: Rendre l'onboarding idempotent, y compris en concurrence, sans écraser rôle, statut ou mode d'un compte existant ; les réponses convergent vers l'état conservé (US2.3–4).
- **FR-006**: Renvoyer directement le compte configuré vers son espace ; ADMIN actif vers l'administration, compte suspendu vers son état bloqué (US2.5, US4.4, US4.6).
- **FR-007**: Maintenir deux rôles USER/ADMIN et deux modes DONOR/REQUESTER. Le mode est une préférence ; aucun switch ne confère de privilège (US3.1, US4.1–3).
- **FR-008**: Permettre à un USER configuré actif de changer de mode sans reconnexion ni changement d'identité ou de rôle. Conserver la séparation de l'espace ADMIN prévue par l'architecture (US3.1, US4.6).
- **FR-009**: Conserver durablement le mode, le restaurer après actualisation et reconnexion, naviguer après confirmation, rester sur place en cas d'échec et relire l'état en cas de résultat incertain (US3.2, US3.4–5).
- **FR-010**: Préserver profils, annonces, engagements, historiques et disponibilité au switch ; maintenir les prérequis métier, notamment le profil donneur (US3.3, US3.6).
- **FR-011**: Déduire l'identité exclusivement d'une preuve authentifiée validée ; refuser les preuves absentes ou invalides avant tout accès protégé et toute substitution d'identité par le navigateur (US1.4, US4.2 ; cas de preuve invalide).
- **FR-012**: Vérifier côté service droits et propriété à chaque opération protégée. Rôles et statut locaux font autorité ; l'impossibilité de les vérifier entraîne un refus (US4.1–4 ; cas de statut indisponible).
- **FR-013**: Interdire tout choix ou changement de rôle, statut ou rattachement d'identité par inscription publique ou modification personnelle ; refuser sans effet les champs privilégiés soumis (US4.2, contrôle à appliquer à onboarding et switch).
- **FR-014**: Réserver à un opérateur autorisé un mécanisme répétable de provisionnement du premier ADMIN sur un compte local existant, sans doublon. Documenter prérequis, identification du compte et vérification du résultat (US4.5 ; revue de procédure).
- **FR-015**: Bloquer tout compte suspendu pour les opérations métier et administratives, même avec session valide ; ni onboarding ni switch ne lèvent ce blocage (US4.4 ; suspension en cours).
- **FR-016**: À la déconnexion, expiration détectée ou changement d'identité, purger les données privées de l'ancien compte et interrompre ses connexions privées avant l'affichage d'une autre identité (US5).
- **FR-017**: Distinguer absence d'authentification, compte non configuré, refus d'autorisation et indisponibilité avec un message compréhensible et une action appropriée, sans divulgation (US1–5 ; cas de chargement/panne).
- **FR-018**: Protéger secrets et preuves de session contre toute exposition non autorisée ; ne publier aucun secret dans le client, le dépôt ou les journaux et ne conserver aucun mot de passe dans les données BloodLink. Les contraintes techniques restent dans l'architecture (US1, US5 ; future revue de stockage et de journaux).
- **FR-019**: Documenter les limites de révocation et les besoins de synchronisation du cycle de vie, en distinguant suspension locale effective à la prochaine opération et révocation externe potentiellement différée (cas de cycle de vie ; revue documentaire).
- **FR-020**: Préserver les parcours existants selon leurs droits ; ne provoquer aucune régression par l'intégration de l'authentification ou du switch (US1–5 ; comparaison avant/après à l'implémentation).

Toutes les exigences FR sont obligatoires pour ce lot ; leurs références désignent les critères d'acceptation ou contrôles à réaliser.

### Key Entities *(include if feature involves data)*

- **Identité authentifiée** : identité externe stable, prénom, nom, email, état de vérification ; rattachée à un compte local unique. Le fournisseur d'identité gère les mots de passe.
- **Compte utilisateur local** : identifiant interne, rattachement externe unique, rôle, mode actif, statut actif/suspendu ; propriétaire des données métier. Son absence signifie onboarding incomplet.
- **Rôle de sécurité** : USER ou ADMIN, attribué sous contrôle du service, indépendant du mode.
- **Mode d'utilisation** : DONOR ou REQUESTER, préférence durable du compte.
- **Données métier rattachées** : profil donneur éventuel, annonces, engagements et historiques conservés au switch ; leur gestion détaillée relève d'autres fonctionnalités.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Les parcours inscription avec vérification, connexion correcte, refus d'identifiants incorrects et récupération de mot de passe réussissent tous avec les comptes de démonstration ; aucun accès métier avant vérification et onboarding.
- **SC-002**: Une première soumission, 10 répétitions puis au moins 2 soumissions concurrentes pour la même identité laissent exactement un compte, sans changement de droits ni écrasement du mode existant.
- **SC-003**: Sur 10 allers-retours de mode pour un compte de test, aucune reconnexion ni perte de données, identité ou rôle ; actualisation et reconnexion restaurent le dernier mode confirmé.
- **SC-004**: Tous les cas négatifs définis (preuve invalide, privilège insuffisant, identité substituée, ressource d'autrui, suspension, onboarding incomplet) sont refusés sans divulgation ni modification non autorisée.
- **SC-005**: Sur une séquence A → déconnexion → B, aucune donnée privée de A n'est visible pour B, y compris après retour arrière et rechargement.
- **SC-006**: Les deux membres du binôme réalisent chacun choix initial et switch sans aide avec les comptes préparés ; chaque opération nécessite au plus une validation utilisateur après choix du mode, hors saisie d'authentification.
- **SC-007**: Répéter le provisionnement du premier administrateur ne crée aucun compte ; seul le compte ciblé reçoit le privilège et aucune inscription publique ne permet de l'obtenir.

Ce sont des objectifs de recette à vérifier ultérieurement, aucun résultat de test applicatif n'est revendiqué.

## Assumptions

- Vérification d'email et récupération du mot de passe : recommandations de la demande retenues dans le socle MVP. Prénom et nom sont proposés à l'inscription ; leur caractère obligatoire n'est pas imposé, conformément au libellé « champs proposés ». Les règles de restitution locale seront alignées au plan.
- Google facultatif ; MFA et connexion téléphonique différés. Aucun nouveau rôle, compte Hospital ou système complexe de permissions.
- Profil donneur complet, annonces, matching, engagements, historiques et console complète de modération : hors développement de ce lot ; leurs protections et leur conservation au switch sont incluses. La suspension doit être contrôlée et préparée en recette même si son écran relève d'un autre lot.
- ACTIVE/SUSPENDED suivent l'architecture. Le compte suspendu peut recevoir seulement les informations minimales nécessaires au message de blocage ; son contrat précis reste à fixer au plan.
- La matrice d'architecture 9.2 maintient ADMIN dans un espace séparé sans héritage des opérations USER. Cette règle est conservée ; une éventuelle extension des usages ADMIN nécessiterait une décision explicite.
- D01–D08 et les contraintes techniques sont centralisées dans [l'architecture, section 14.1](../../docs/BloodLink_Architecture_et_Conception.md#141-décisions-validées-et-points-à-confirmer), sans duplication dans les exigences fonctionnelles.
- Dépendances : instance d'identité de développement, emails de test, environnement de données local et paramètres autorisés d'identité/origines. Valeurs réelles non validées ; aucun blocage technique établi dans cette étape documentaire.
- Les trois routes proposées restent celles de l'architecture. Payloads, erreurs et représentation des noms seront confirmés au plan ; les écarts à rapprocher sont consignés dans l'architecture, section 14.1.
- Constitution présente mais non renseignée : aucun principe ratifié applicable. Aucun AGENTS.md trouvé dans les chemins parents ni le dépôt inspecté.
- Branche effective conservée : `chore/setup-speckit` ; HEAD et `main` locaux correspondent à `c2837821c2f02490c0aa2e594659556d78c25777`. `.agents/`, `.specify/` et `frontend/env` étaient déjà non suivis et sont préservés. Aucun état distant n'est présumé vérifié.
- Cette étape produit uniquement spécification et documentation associée. Compilation, tests applicatifs et vérifications avec l'instance d'identité restent pour les étapes autorisées suivantes. Aucun plan, tâche, migration ou code applicatif n'est produit ici.
