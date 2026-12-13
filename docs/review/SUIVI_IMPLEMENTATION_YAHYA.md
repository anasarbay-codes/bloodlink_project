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

## Lot 4 — Interaction et partage des coordonnées

Le développement reprend sur `work_yahya` au commit de revue `2a035f2529cd7d50d69dade3dde6556bfab4fb43`. V1 à V5, les interfaces DONOR et ADMIN et le contrat P0 servent de référence à ce lot serveur. [Contrat Interaction](../../specs/003-fondation-metier/contracts/api.md#interactions--yahya) · [Contrat de partage](../../specs/003-fondation-metier/contracts/api.md#partage-après-acceptation)

| Fichiers | Rôle |
|---|---|
| [Interaction.java](../../backend/src/main/java/com/blood/bloodlink/entity/Interaction.java) et [InteractionRepository.java](../../backend/src/main/java/com/blood/bloodlink/repository/InteractionRepository.java) | Mapping de V4, participants et annonce immuables. Listes des interactions reçues ou envoyées, tri date/ID et projection des identifiants à verrouiller. Mise à jour conditionnelle de PENDING et contrôle du nombre de lignes modifiées. |
| [InteractionContactShare.java](../../backend/src/main/java/com/blood/bloodlink/entity/InteractionContactShare.java) et [InteractionContactShareRepository.java](../../backend/src/main/java/com/blood/bloodlink/repository/InteractionContactShareRepository.java) | Mapping du partage par clé interaction/utilisateur. Chaque écriture renseigne explicitement les coordonnées et actualise la date UTC. |
| [InteractionDto.java](../../backend/src/main/java/com/blood/bloodlink/dto/InteractionDto.java) et [InteractionController.java](../../backend/src/main/java/com/blood/bloodlink/controller/InteractionController.java) | Validation des champs, IDs, directions et statuts. POST, GET et PATCH de statut sous `/api/interactions`. GET, PUT et DELETE de `/api/interactions/{id}/contact-share`. DTO d’interaction sans coordonnées, DTO de partage limité à l’autre participant et réponses privées. |
| [InteractionService.java](../../backend/src/main/java/com/blood/bloodlink/service/InteractionService.java) | Applique C04/C05, résout les participants à partir du compte ou de l’annonce, sérialise les mutations et traduit exclusivement la collision de la clé PENDING en `DUPLICATE_INTERACTION`. Contrôle le consentement, la participation et l’état avant lecture ou écriture d’un partage. |

La SOLICITATION vise un profil donneur visible. Son annonce facultative doit appartenir à l’expéditeur et être disponible. L’OFFER vise l’auteur de l’annonce accessible et exige un profil donneur existant. La disponibilité et la publication volontaire de ce profil restent indépendantes de l’offre. Le masquage administratif interdit l’offre. Seul le destinataire accepte ou refuse. Seul l’expéditeur annule. Une suspension interdit la création et l’acceptation. Le participant actif peut toujours refuser ou annuler selon son rôle dans l’interaction.

L’acceptation ne crée aucun partage. Chaque PUT exige un nouveau consentement explicite et remplace les seules coordonnées de son auteur. Le GET lit uniquement celles que l’autre participant a partagées. Le DELETE retire la ligne de son auteur et fonctionne si l’autre participant est suspendu. Une suspension purge, dans la même transaction, les partages dans les deux sens pour toutes les interactions du compte. Une réactivation n’en restaure aucun.

Les transactions verrouillent les comptes par identifiant croissant, puis l’annonce, le profil et l’interaction selon l’action. Les lectures effectuées après acquisition des verrous dans les opérations Interaction utilisent READ COMMITTED. Les écritures liées utilisent le même verrou pessimiste d’annonce que BloodRequest. La clôture conserve son traitement atomique des interactions PENDING. Les partages et la suspension se sérialisent sur les verrous de compte.

- [BloodRequestRepository.java](../../backend/src/main/java/com/blood/bloodlink/repository/BloodRequestRepository.java) ajoute la lecture de l’auteur et le verrou de l’annonce par ID. [DonorProfileRepository.java](../../backend/src/main/java/com/blood/bloodlink/repository/DonorProfileRepository.java) ajoute le verrou du profil.
- [ModerationService.java](../../backend/src/main/java/com/blood/bloodlink/service/ModerationService.java) purge les partages dans la transaction de suspension. [CorsConfig.java](../../backend/src/main/java/com/blood/bloodlink/config/CorsConfig.java) autorise DELETE sur la route de partage avec les origines existantes. [GlobalExceptionHandler.java](../../backend/src/main/java/com/blood/bloodlink/exception/GlobalExceptionHandler.java) étend les enveloppes 415 et 500 aux nouvelles routes.
- [DonorOnlySchemaFilterProvider.java](../../backend/src/main/java/com/blood/bloodlink/config/DonorOnlySchemaFilterProvider.java) exclut désormais aussi les deux tables V4 sous le seul profil `donor-only`. Le profil complet conserve toute la validation Hibernate. Le retrait de ce filtre attend la recette du profil complet dans l’environnement cible.

**Spec Kit.** T010 reste ouverte pour l’intégration formelle. T014 et T017 restent ouvertes tant que leurs prérequis d’intégration ne sont pas remplis. T030 reste ouverte pour son interface et sa revue côté DONOR.

**Validation du lot 4.** MySQL 8.0.44 isolé, V1 à V5 appliquées et validées sous le profil complet. **50 tests JUnit réussis sur 50**, dont 11 nouveaux, sans échec ni saut. R04/R05 côté serveur couvre les créations avec et sans annonce, l’offre, les transitions, les doublons concurrents, les courses contre la clôture, le rollback, les contrôles de rôle et le partage avec purge transactionnelle. Le démarrage `donor-only` a également été vérifié sur un schéma isolé arrêté à V2. Les tests utilisent des fixtures et des JWT simulés. [Tests MySQL et HTTP](../../backend/src/test/java/com/blood/bloodlink/InteractionIntegrationTests.java) · [Validation DTO](../../backend/src/test/java/com/blood/bloodlink/dto/InteractionDtoTest.java) · [Erreurs 500 et 503](../../backend/src/test/java/com/blood/bloodlink/exception/InteractionErrorTest.java)

`mvn -B -nsu -q test` échoue toujours à résoudre le POM parent Spring Boot 4.2.0 avec `Permission denied: getsockopt`. La compilation des sources et l’exécution JUnit ont utilisé les dépendances locales. La recette dans l’environnement cible, la vérification croisée du binôme et les parcours avec Clerk réel restent à réaliser.

**Compatibilité et écarts connus.** Le client DONOR conserve les routes et corps qu’il utilise déjà. Son type `Interaction` déclare un sous-ensemble de la réponse et omet `updatedAt`, fourni par le serveur. Le client n’intègre pas encore les routes de partage. Les écarts de pagination commune et de projection ADMIN consignés au lot précédent restent hors de ce lot. Aucun amendement du contrat P0.

**Questions de soutenance.** Pourquoi l’ordre des verrous doit-il être le même pour la clôture et les interactions liées ? Pourquoi l’index unique en base est-il nécessaire pour les PENDING ? Comment la suspension empêche-t-elle la réapparition d’un partage après réactivation ?

## Lot 4.2 — Phase A d’intégration

Référence vérifiée le 12 décembre 2026. `work_yahya` et `origin/review_yahya` pointaient vers `70e2620d6d87402f7605b55365e53dea5b8efd6e`. L’espace de travail était propre au départ. Le contexte Spec Kit résout `003-fondation-metier`.

| Vérification | Résultat |
|---|---|
| Backend local | Le processus Java sur le port 8080 est BloodLink avec `spring.profiles.active=donor-only`. Ce profil limite Flyway à V2 et applique le filtre Hibernate temporaire. `application-dev.properties` existe et contient seulement un commentaire. Le profil explicite `dev` laisse Flyway aller jusqu’à V5 et permet la validation complète Hibernate. |
| Développement | MySQL 8.0.44, schéma local `bloodlink` sur 3306. Tables `users`, `donor_profiles` et `flyway_schema_history`, toutes InnoDB. V1 et V2 réussies. Trois comptes, aucun profil donneur et aucune ligne de migration échouée. V3 à V5 absentes. |
| Ancien test local | Schéma distinct `bloodlink_auth_test` sur 3306. V1 et V2 réussies et V5 échouée. V3 et V4 absentes. Zéro compte et zéro profil. Les tests de cette phase ont utilisé une instance séparée portant le même nom de schéma, sur un autre port. |
| Java et Maven effectifs | Temurin JDK 21.0.10, cible de compilation Java 17. Maven installé 3.10.0, wrapper 3.10.1. Maven utilise les emplacements standard pour les paramètres et le cache utilisateur. `mvn validate` et `.\mvnw.cmd -B -ntp test` ont réussi hors sandbox. Les 50 tests Surefire ont été exécutés sur la nouvelle instance MySQL isolée, sans échec, erreur ni saut. |
| Blocage réseau | La requête à Maven Central échoue dans le sandbox. La même URL répond HTTP 200 hors sandbox. Le wrapper a fonctionné hors sandbox avec le POM et les dépendances existants. |
| Sauvegarde | `%USERPROFILE%\BloodLink-Backups\2026-12-12-70e2620\bloodlink-v1-v2.sql` et son fichier `.sha256` sont hors Git. Le dump cohérent InnoDB a été lancé en lecture seule avec une transaction unique, sans verrouillage explicite de tables. Le dossier et le fichier sont protégés par ACL Windows pour le compte utilisateur. La restauration a réussi sur une instance éphémère isolée. L’historique, les effectifs et les sommes de contrôle du contenu de `users` et `donor_profiles` correspondent à la source. La copie restaurée temporaire a été retirée. |
| Recette R08 | V1 à V5 ont réussi sur le schéma vierge de la suite Maven. Deux schémas isolés supplémentaires ont été arrêtés à V1 et V2 avant mise à niveau jusqu’à V5. Les comptes témoins sont conservés dans les deux cas, ainsi que le profil donneur témoin depuis V2. Le redémarrage explicite en `dev` a validé les cinq migrations sans les rejouer, validé Hibernate et chargé BloodRequest, Interaction et Moderation. |
| Compatibilité sur 3306 | Les deux collations MySQL des migrations sont disponibles et les privilèges du compte de développement comprennent les opérations et créations de tables requises. V3 référence `users`, V4 référence `users` et V3, puis V5 vérifie les tables V3/V4. L’historique de développement relu après la recette contient toujours uniquement V1 et V2 réussies, avec trois comptes et zéro profil donneur. |

Pour refaire la restauration de contrôle, préparer une nouvelle instance MySQL sur un port distinct de 3306 et un schéma vide avec un compte dédié. Puis vérifier l’empreinte et charger le fichier dans ce schéma. Le client demande le mot de passe de façon interactive. Réutiliser le contrôle d’historique, d’effectifs et de sommes de contrôle ci-dessous sur le schéma restauré.

```powershell
$backupDir = Join-Path $env:USERPROFILE 'BloodLink-Backups\2026-12-12-70e2620'
$dump = Join-Path $backupDir 'bloodlink-v1-v2.sql'
if ((Get-FileHash $dump -Algorithm SHA256).Hash -ne (Get-Content "$dump.sha256" -Raw).Trim()) {
    throw 'Empreinte de sauvegarde invalide'
}
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$restorePort = [int](Read-Host 'Port de la nouvelle instance MySQL isolée')
if ($restorePort -le 0 -or $restorePort -eq 3306) { throw 'Instance isolée requise' }
$restoreUser = Read-Host 'Compte dédié au schéma de restauration vide'
& $mysql --no-defaults --protocol=TCP --host=127.0.0.1 "--port=$restorePort" "--user=$restoreUser" --password --database=bloodlink_restore "--execute=source $($dump.Replace('\','/'))"
if ($LASTEXITCODE -ne 0) { throw 'Échec de la restauration de contrôle' }
```

### Procédure proposée pour la phase B

À exécuter après autorisation distincte. Dans le terminal du backend actuel, arrêter Spring avec **Ctrl+C**. Confirmer que 8080 est libre et que le service MySQL reste démarré. Vérifier l’empreinte ci-dessus et l’absence d’écriture métier depuis la sauvegarde. Si les données ont changé, renouveler la sauvegarde privée et vérifier sa restauration avant de poursuivre.

Depuis PowerShell, conserver la sortie des agrégats de référence localement. Le compte demandé ci-dessous est le compte applicatif MySQL de développement. S’assurer que la configuration effective vise bien `bloodlink` sur 3306 et qu’aucune surcharge Flyway ne redirige la connexion ou ne fixe une cible différente.

```powershell
Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$devUser = Read-Host 'Compte applicatif MySQL de développement'
$check = 'SELECT installed_rank,version,script,success FROM flyway_schema_history ORDER BY installed_rank; SELECT COUNT(*) AS users FROM users; SELECT COUNT(*) AS donor_profiles FROM donor_profiles; CHECKSUM TABLE users, donor_profiles EXTENDED;'
& $mysql --no-defaults --protocol=TCP --host=127.0.0.1 --port=3306 "--user=$devUser" --password --database=bloodlink "--execute=$check"
if ($LASTEXITCODE -ne 0) { throw 'Contrôle MySQL en échec' }
```

Depuis la racine Git, démarrer explicitement avec `dev`. Au démarrage, Flyway valide V1/V2 et applique les seules migrations manquantes V3, V4 et V5. Hibernate valide ensuite le mapping complet. Le backend devient disponible après ces contrôles.

```powershell
Set-Location backend
.\mvnw.cmd -B -ntp "-Dspring-boot.run.profiles=dev" spring-boot:run
```

Dans un second terminal, relancer la commande MySQL de lecture et vérifier les **cinq** succès, les mêmes effectifs et les mêmes sommes de contrôle pour `users` et `donor_profiles`. Vérifier dans les logs que `dev` est actif et que Hibernate a démarré après Flyway. Faire un contrôle HTTP sans jeton, puis une recette avec des sessions Clerk réelles coordonnées avec Yahya. Vérifier BloodRequest, les deux sens d’Interaction, le partage et le refus pour un tiers, ainsi que la séparation USER/ADMIN en modération. Utiliser les scénarios de recette P0 et garder les jetons hors des commandes enregistrées et du dépôt. Un 401 sans jeton prouve seulement la présence de la garde. [Recette P0](../../specs/003-fondation-metier/quickstart.md)

S’arrêter si le port est occupé, la sauvegarde ne correspond pas, la connexion vise un autre schéma, l’historique initial contient un échec, Flyway ou Hibernate échoue, ou les données diffèrent. En cas d’échec de migration, garder le serveur arrêté et conserver les logs filtrés et la sauvegarde. Lancer la restauration de contrôle sur un nouveau schéma isolé pour examiner la reprise. Revenir au profil précédent ne défait aucune migration MySQL.

L’activation explicite ne demande aucun changement de fichier source. Après recette et validation distincte, retirer si nécessaire `spring.profiles.default=donor-only` de [application.properties](../../backend/src/main/resources/application.properties), le [profil temporaire](../../backend/src/main/resources/application-donor-only.properties) et son [filtre](../../backend/src/main/java/com/blood/bloodlink/config/DonorOnlySchemaFilterProvider.java). Réévaluer alors les trois conditions `!donor-only` des contrôleurs BloodRequest, Interaction et Moderation qui dépendaient du mécanisme transitoire. Le lot 4.2 phase A se limite à ce suivi.

### Prérequis et clôture de phase

T007 et T008 sont cochées. Les composants front communs T004/T005 existent, avec la validation croisée restant à formaliser. T006 est en place et appliquée en développement. T009 existe et V5 a réussi sur les instances de recette isolées. T004 à T006 et T009 restent décochées dans le plan de tâches. T010 attend en outre l’intégration formelle et la vérification croisée par Anas. T014/T017 seront réévaluées ensuite selon leurs prérequis. T030 attend encore ses interfaces et sa revue. [Tâches Spec Kit](../../specs/003-fondation-metier/tasks.md)

Au point d’arrêt de la phase A, l’activation et la recette avec Clerk réel restaient à autoriser. Les tests Maven de régression ont été exécutés sur une instance isolée. Pour les rejouer depuis VS Code, définir `TEST_DB_URL`, `TEST_DB_USERNAME` et `TEST_DB_PASSWORD` vers une **nouvelle instance** isolée et son schéma `bloodlink_auth_test`. Vérifier le port. Exécuter ensuite depuis `backend` la commande `.\mvnw.cmd -B -ntp test`.

## Lot 4.2 — Phase B exécutée

Le 12 décembre 2026, sur `work_yahya` à `70e2620d6d87402f7605b55365e53dea5b8efd6e`, la sauvegarde a été vérifiée de nouveau. Une restauration isolée a reproduit les lignes Flyway V1/V2, les effectifs et les sommes de contrôle de la base active. Le backend `donor-only` a quitté après Ctrl+C sur sa console, puis le port 8080 a été vérifié libre.

Le backend a été relancé explicitement en `dev` sur `127.0.0.1:8080`. La cible d’exécution Flyway était V5, avec baseline et exécution hors ordre désactivées. Flyway a validé V1/V2 puis appliqué **exactement V3, V4 et V5** sur `bloodlink`. L’historique affiche cinq succès. Les trois comptes, les zéro profils donneurs et les sommes de contrôle des deux tables existantes correspondent à l’état précédant la migration. Hibernate a validé le schéma et Spring Boot a terminé son démarrage. Le backend reste lancé. Le profil `donor-only` et sa configuration permanente sont conservés.

Les mappings BloodRequest, Interaction, contact-share et Moderation sont présents. Sur le backend local, les sondes sans jeton ont reçu `401`, `WWW-Authenticate: Bearer` et `Cache-Control` incluant `no-store`. Un faux jeton est refusé dans chacune des quatre familles. Les parcours avec comptes et rôles simulés ont été rejoués par **50 tests Maven réussis sur MySQL isolé**, sans échec ni saut. Aucune mutation métier n’a servi aux sondes HTTP sur `bloodlink`. La recette avec de vraies sessions Clerk et la validation croisée d’Anas restent à faire. T010, T014, T017 et T030 gardent leur statut.

### Recette avec Clerk réel

Se connecter dans le frontend local à un compte Clerk USER vérifié et onboardé. Dans les outils réseau du navigateur, ouvrir un appel réussi à `/api/users/me` et relever localement la valeur après `Bearer` dans son en-tête Authorization. Pour les vérifications dans PowerShell 7, saisir cette valeur à l’invite masquée. Ne pas l’ajouter à une commande enregistrée, un document ou un message.

```powershell
$api = 'http://127.0.0.1:8080/api'
$clerkToken = Read-Host 'Jeton de session Clerk, sans le préfixe Bearer' -MaskInput
try {
    $headers = @{ Authorization = "Bearer $clerkToken" }
    foreach ($path in @('/users/me', '/requests?size=1', '/interactions?direction=received&size=1', '/admin/reports?size=1')) {
        $reply = Invoke-WebRequest -Uri ($api + $path) -Headers $headers -SkipHttpErrorCheck
        "$($reply.StatusCode) $path"
    }
} finally {
    Remove-Variable clerkToken,headers -ErrorAction SilentlyContinue
}
```

Attendre `200` pour le compte, le flux et les interactions d’un USER actif, et `403` pour la file ADMIN. Avec une session ADMIN, vérifier `200` sur la file et `403` sur les routes métier USER. Avec deux comptes USER et une interaction de recette, faire accepter l’interaction par son destinataire, vérifier que le partage est absent, puis envoyer un PUT sur `/api/interactions/{id}/contact-share` avec `consent: true` et un contact synthétique. Vérifier `204` côté auteur, `200` pour la lecture par l’autre participant et `404` pour un tiers. Après DELETE par l’auteur, la lecture par l’autre participant revient à `404`.

### État Git et récupération pour Anas

La tête distante `work_yahya` vérifiée est `1a7edd386a405cf4c9e5841ca917bfa174a29225`. Elle est ancêtre du HEAD local, avec zéro commit distant exclusif et douze commits locaux exclusifs. La publication proposée vise `HEAD:refs/heads/work_yahya` après confirmation. Elle attend la revérification du SHA distant et de l’ascendance. Le seul changement local supplémentaire est ce suivi. Les sauvegardes, fichiers `.env`, journaux et sorties de build restent locaux.

Une fois `work_yahya` publiée, Anas peut récupérer le backend dans un checkout séparé avec `git fetch origin work_yahya` puis `git worktree add --detach ../bloodlink-yahya-backend origin/work_yahya` depuis son dépôt. Dans ce checkout, préparer son propre `backend/.env` d’après le modèle versionné, contrôler et sauvegarder sa base locale, puis lancer depuis `backend` la commande `.\mvnw.cmd -B -ntp "-Dspring-boot.run.profiles=dev" spring-boot:run`. Flyway applique les migrations manquantes au démarrage. Anas doit contrôler l’historique V1 à V5 et l’absence d’échec avant la recette DONOR/ADMIN avec sa propre instance et ses comptes Clerk de développement.

## Lot 5D — Périmètre de livraison finale

La livraison finale couvre les parcours DONOR et REQUESTER. La finalisation et la recette complète d’ADMIN sont reportées. L’espace ADMIN existant, son backend, le rôle, les routes, les contrôles d’accès et les signalements restent disponibles selon les règles actuelles.
