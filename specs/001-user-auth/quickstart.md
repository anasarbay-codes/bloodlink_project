# Quickstart — préparation et validation du lot identité

Date : 2026-12-07. Guide de démarrage et de recette.


## À préparer personnellement — Clerk

1. Créer/sélectionner une application Clerk de développement ; conserver les secrets hors Git.
2. Activer email/mot de passe, email requis, vérification email et récupération du mot de passe.
   Proposer prénom/nom ; Google/MFA/téléphone non requis.
3. Relever Publishable key, issuer exact et URL JWKS publique de cette instance. Ne pas recopier
   un issuer d'exemple. Aucune Secret key Clerk backend nécessaire pour ce plan.
4. Dans Sessions > Customize session token, ajouter les claims aud="bloodlink-api" et
   email_verified="{{user.email_verified}}". Vérifier sur un jeton de développement que la valeur
   obtenue est un booléen true après vérification, et que sub/sid/exp/nbf/azp sont présents.
   Ne jamais coller ce jeton dans le dépôt, les logs ou un service de décodage tiers.
5. Configurer les URLs de connexion/inscription et retours vers l'application locale ; utiliser
   exactement http://localhost:5173 comme origine prévue. 127.0.0.1 est distinct : l'ajouter
   explicitement seulement si utilisé, à la fois dans la configuration Clerk et les allowlists.
6. Préparer deux identités USER de test et un compte local à promouvoir ADMIN après onboarding.
   Les tests JWT négatifs automatisés n'ont pas besoin de compromettre les vrais jetons Clerk.

Références vérifiées dans [research.md](research.md) ; si le Dashboard a changé de libellé,
utiliser le réglage équivalent et vérifier les claims réellement émis.

## À préparer personnellement — MySQL et outils

- MySQL 8.0.16+ disponible, base bloodlink dédiée au développement, utilisateur applicatif dédié
  et mot de passe local. Pas d'utilisation de root par défaut à conserver dans le code cible.
- Base d'intégration séparée et explicitement nommée, ex. bloodlink_auth_test, jamais base réelle.
  Fournir cette base locale dédiée aux tests.
- Compte de migration autorisé à créer la table pour le développement (le même compte dédié peut
  suffire localement), compte applicatif limité aux accès nécessaires ; aucun droit global.
- JDK 17+ compatible, Node compatible Vite 8 et réseau pour Maven/npm. Vérifier le wrapper Maven.
- Si une table users existe déjà, arrêter la migration automatique et comparer son schéma ; pas
  de DROP ni baseline aveugle. Les migrations de ce lot ne créent aucune table métier V2.

## Variables à fournir — valeurs privées non incluses

| Variable | Portée | Usage |
| --- | --- | --- |
| VITE_CLERK_PUBLISHABLE_KEY | frontend/.env ignoré | Clé publiable, seule clé Clerk autorisée côté client |
| VITE_API_URL | frontend/.env | http://localhost:8080/api ; conserver le nom déjà utilisé par Axios |
| CLERK_ISSUER_URI | backend/.env ou variables système | Issuer exact de l'instance |
| CLERK_JWK_SET_URI | backend/.env ou variables système | JWKS public exact de l'instance |
| CLERK_AUDIENCE | backend/.env ou variables système | bloodlink-api, égal au claim configuré |
| CLERK_AUTHORIZED_PARTIES | backend/.env ou variables système | Liste séparée par virgules d'origines exactes, ex. http://localhost:5173 |
| APP_CORS_ALLOWED_ORIGINS | backend/.env ou variables système | Même origine SPA, liste explicite |
| DB_URL | backend/.env ou variables système | JDBC MySQL vers la base de développement |
| DB_USERNAME | backend/.env ou variables système | Utilisateur dédié |
| DB_PASSWORD | backend/.env ou variables système | Secret local, jamais VITE_ ni argument de commande |
| TEST_DB_URL / TEST_DB_USERNAME / TEST_DB_PASSWORD | backend/.env ou variables système de test | Base MySQL dédiée ; vérifier suffixe/nom avant test destructif |

Copier backend/.env.example vers backend/.env uniquement si le fichier privé est absent.
Compléter les deux mots de passe MySQL et les URL publiques Clerk. Conserver frontend/.env déjà préparé.
Vérifier depuis la racine avec git check-ignore -v frontend/.env backend/.env.
Spring Boot importe le fichier comme un fichier Java .properties. Utiliser une entrée NOM=valeur
par ligne, sans export ni guillemets d'encadrement. Échapper les antislashs selon le format properties.
Les variables système portant les mêmes noms restent prioritaires. Aucune clé secrète Clerk requise.
Le profil test exige bloodlink_auth_test sur localhost ou 127.0.0.1 et l'utilisateur bloodlink_test.

## Démarrage et tests

Depuis la racine, dans deux terminaux PowerShell :

    Set-Location backend
    .\mvnw.cmd verify
    .\mvnw.cmd spring-boot:run

    Set-Location frontend
    npm ci
    npm run build
    npm run lint
    npm run test -- --run
    npm run dev

Le backend charge backend/.env en lançant depuis backend ou depuis la racine.
Pour démarrer depuis la racine après empaquetage : java -jar backend/target/backend-0.0.1-SNAPSHOT.jar.
Vite charge frontend/.env en lançant depuis frontend. Ouvrir http://localhost:5173.
Le démarrage normal applique Flyway à bloodlink, avec bloodlink_app. Les tests MySQL utilisent
uniquement bloodlink_auth_test, avec bloodlink_test. Les deux tests MySQL sont signalés comme
ignorés si le fichier backend/.env et TEST_DB_PASSWORD sont tous deux absents.
Si users existe déjà avant la première migration, comparer les schémas avant toute intervention.

## Recette automatisée et manuelle

| Vérification | Résultat attendu | Exigences |
| --- | --- | --- |
| Inscription, email, connexion, récupération | Parcours Clerk réel complet ; email non vérifié refusé aussi côté API | FR-001, SC-001 |
| /me sans compte puis onboarding | 404 précis puis 201 USER/ACTIVE, un seul compte | FR-003–006 |
| 10 répétitions + 2 requêtes concurrentes | Un compte, mode/role/statut conservés, réponses cohérentes | SC-002 |
| JWT absents, falsifiés, expirés, nbf futur | 401 sans effet ; signatures réellement vérifiées | FR-011, SC-004 |
| iss/aud/azp invalides/absents, claims typés incorrectement | Refus conforme au contrat ; email claim faux/absent => 403 | FR-011, FR-017 |
| USER vers admin, id/role/statut forgés | Refus sans élévation ni accès aux données d'autrui | FR-012–013 |
| Suspension USER et ADMIN en session | Refus dès la prochaine opération, onboarding ne réactive pas | FR-015 |
| 10 allers-retours + refresh + reconnexion | Mode persistant, identité/rôle/createdAt inchangés | FR-007–010, SC-003 |
| Panne ou réponse switch perdue | Pas de navigation optimiste ; relecture /me, erreur réessayable | FR-009, FR-017 |
| Déconnexion A puis B + réponse A tardive + retour arrière | Aucune donnée de A dans B, requêtes/caches nettoyés | FR-016, SC-005 |
| Premier ADMIN, répétition et mauvaise cible | Cible existante seule promue, pas de création ; cible absente/suspendue refusée | FR-014, SC-007 |
| Démonstration binôme | Chacun fait onboarding et switch sans aide, une validation après choix | SC-006 |

Tests de signature : JWT signés par clé de test + JWKS simulé, rotation de clé et contraintes
algorithmiques. MockMvc jwt() peut tester les droits mais ne suffit pas à tester le decoder.
Les ressources d'autrui/admin peuvent être simulées par contrôleurs dans src/test uniquement.
Pour les tables métier inexistantes, prouver la mise à jour du seul mode ; ajouter les fixtures
interdomaines quand ces domaines seront implémentés, sans bloquer le lot sur un ancien périmètre.

## Procédure opérateur cible

Démarrer la commande AdminProvisioningCommand en mode non web,
avec app.admin.bootstrap.enabled=true explicitement pour cette seule invocation et
app.admin.bootstrap.clerk-id égal à l'identité vérifiée dans Dashboard. Désactivée par défaut,
jamais fournie comme réglage permanent du serveur. Vérifier qu'exactement le compte actif
existant ciblé est ADMIN et que mode/createdAt sont inchangés. Répéter sans effet supplémentaire.
Depuis backend, après .\mvnw.cmd package :

    java -jar target/backend-0.0.1-SNAPSHOT.jar --spring.main.web-application-type=none --app.admin.bootstrap.enabled=true --app.admin.bootstrap.clerk-id=user_REMPLACER

Le Clerk ID identifie le compte mais n'est pas un secret d'authentification. Garder les mots de passe
dans le fichier privé ou l'environnement. Conserver l'option d'activation hors de la configuration permanente.
Consigner résultat et opérateur sans JWT ni coordonnées personnelles dans les logs.

Pour une révocation/suppression Clerk : suspendre le compte local vérifié, contrôler le refus API,
traiter la session externe et préserver les historiques. Sans synchronisation événementielle,
une révocation Clerk seule n'est pas détectée immédiatement par validation hors ligne ; une
copie de JWT peut rester valable jusqu'à expiration, avec tolérance horloge documentée.

## Vérification du jeton Clerk réel

Avec un compte de démonstration, ouvrir l'inspecteur réseau du navigateur uniquement sur
cette machine et regarder GET /api/users/me après connexion. Un 404 PROFILE_NOT_FOUND
avant onboarding ou un 200 après onboarding confirme que le serveur a accepté signature,
issuer, audience, azp et email_verified=true. Un 401 indique une preuve refusée.
Un 403 EMAIL_NOT_VERIFIED indique que le claim signé est absent, faux ou d'un autre type.
Ne pas copier ni partager le Bearer. Dans Clerk, utiliser le claim booléen et l'audience configurée
dans [la personnalisation du jeton de session](https://clerk.com/docs/guides/sessions/customize-session-tokens).

## Validation technique du 7 décembre 2026

Sur work_yahya, Maven verify a réussi avec 22 tests, dont 5 sur MySQL 8.0.44,
sans test ignoré. Flyway a validé V1 sur bloodlink_auth_test, avec bloodlink_test.
La suite vérifie la concurrence d’onboarding, la répétition sans modification, la
persistance du mode, l’isolation de deux comptes ainsi que le refus des comptes suspendus
USER et ADMIN. Les écritures simultanées du mode conservent les autres champs.
MockMvc vérifie aussi le contrat HTTP avec le service réel et les réponses 503
lors d’une indisponibilité MySQL simulée. Le conflit d’unicité est traité par relecture.

Vitest a réussi avec 12 tests. Le build Vite et ESLint passent. Les tests frontend vérifient
notamment l’envoi du Bearer, la lecture du mode après timeout, l’espace ADMIN sans switch,
l’expiration de session et l’isolation après déconnexion avec une réponse tardive du compte A.

Le mainteneur a confirmé les parcours réels d’inscription, de connexion Clerk, d’onboarding,
de création MySQL, de switch, de persistance après reconnexion, de promotion ADMIN et d’accès
aux espaces. Le problème JWT dû à l’horloge Windows est résolu.

Le contrôle ciblé du contenu Git n’a détecté aucune clé privée ni aucun jeton correspondant
aux motifs recherchés. Les paramètres sensibles sont des références ou exemples fictifs.
Git ignore backend/.env et frontend/.env. Les 37 tâches sont clôturées dans [tasks.md](tasks.md).

### Dépannage de l’erreur 401 après connexion Clerk

Si Clerk accepte la connexion et que GET /api/users/me renvoie 401, vérifiez d’abord
l’origine exacte de la page et la présence de l’en-tête Authorization dans l’onglet Réseau.
Ne copiez pas sa valeur. L’issuer et l’URL JWKS doivent correspondre à la même instance Clerk
que la clé publiable de Vite. L’audience du jeton de session doit être bloodlink-api.

Vérifiez l’heure UTC de la machine du backend. Le 7 décembre, deux réponses HTTPS fraîches
ont montré un retard de 3 618 secondes de Windows. Un jeton signé avec cet écart est
rejeté parce que nbf est encore dans le futur. La tolérance reste de 60 secondes.
Dans Windows, ouvrez Paramètres > Heure et langue > Date et heure, activez le réglage
automatique puis cliquez sur Synchroniser maintenant. Si la synchronisation échoue,
vérifiez le service Temps Windows et utilisez la source horaire de votre environnement.
Ne compensez pas une dérive UTC en modifiant le fuseau de l’application.

Pour obtenir uniquement la catégorie de rejet, ajoutez temporairement dans backend/.env
la ligne suivante, puis redémarrez Spring Boot :

    logging.level.bloodlink.auth.diagnostic=DEBUG

NBF_IN_FUTURE indique un jeton prématuré pour l’horloge du backend. AZP_MISMATCH indique
une origine hors liste. ISS_MISMATCH et AUD_MISMATCH pointent vers les réglages d’instance ou
d’audience. JWKS_REQUEST_FAILED signale un problème de récupération des clés. Le journal
n’inclut aucune valeur de claim, aucun JWT et aucun secret. Retirez le réglage après diagnostic.

Après la synchronisation, rechargez la page ou reconnectez-vous pour obtenir un nouveau
jeton de session. GET /api/users/me est attendu à 404 PROFILE_NOT_FOUND avant onboarding,
ou à 200 pour un compte utilisateur déjà configuré et actif.

### Recette manuelle confirmée

Le mainteneur a confirmé le 7 décembre 2026 la récupération du mot de passe via Clerk,
la conservation du compte local et du mode, le retour arrière après déconnexion,
l’isolation des comptes et la démonstration de l’onboarding et du switch.
Les étapes suivantes permettent de rejouer la recette.

1. **Récupération Clerk.** Sur /sign-in, utilisez un compte de démonstration avec mot de passe.
   Vérifiez le refus d'un mot de passe incorrect, puis lancez la récupération sur l'écran Clerk.
   Terminez la vérification par email et reconnectez-vous avec le nouveau mot de passe.
   Vérifiez que le compte local, le rôle et le mode sont conservés.
2. **Historique réel du navigateur.** Connectez A et ouvrez /account. Déconnectez-vous avec
   le bouton Clerk. Depuis l'accueil, utilisez Précédent puis Rechargez. Les données de A
   doivent rester masquées. Connectez B dans ce même navigateur et vérifiez son espace.
   Le test React couvre l'historique du routeur. Cette recette couvre aussi Clerk et la
   restauration d'une page par le navigateur.
3. **Recette binôme.** Chaque membre réalise le choix initial et le switch avec un compte
   de test. Consignez les résultats sans email, code de vérification ni secret.
