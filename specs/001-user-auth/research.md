# Research — décisions et diagnostic

Date : 2026-12-07. Recherche effectuée pendant speckit.plan, sans installation ni modification
applicative. Deux recherches déléguées en lecture seule, versions et sécurité, conformément au workflow.

## R1 — Compatibilité et état réel

**Décision** : conserver les versions déclarées, restaurer d'abord l'installation reproductible
lors de l'implémentation autorisée. Aucune incompatibilité établie n'impose de downgrade.

**Preuves locales** : Java Temurin 21.0.10, cible POM 17, Node 24.13.1, npm 11.8.0,
Maven système 3.10.0, wrapper 3.10.1. POM Boot 4.2.0. Lock : React/DOM 19.3.1,
Vite 8.3.8, TS 6.0.3, Clerk 6.19.7. Installés : React/DOM 19.2.7 et Vite 8.1.3 ;
Clerk et Leaflet absents. Lock présent mais node_modules divergent.

| Diagnostic exécuté | Résultat | Conclusion limitée |
| --- | --- | --- |
| TypeScript app et config, noEmit/incremental false | Succès | Sources actuelles typables, pas l'intégration future |
| npm.cmd run build | Échec Vite sur leaflet/dist/leaflet.css, après tsc réussi | Installation incomplète, ne pas supprimer l'import pour masquer le problème |
| backend/mvnw.cmd -o -DskipTests compile | NullArray / Cannot start maven from wrapper | Échec lanceur avant compilation |
| Maven système -o -f backend/pom.xml -DskipTests validate | Parent non résolu dans le contexte offline | Résolution/cache non disponible ; pas une incompatibilité de code prouvée |

La documentation Boot 4.2.0 accepte Java 17–27 et Maven >=3.6.3 ; Node 24 satisfait Vite 8.
Le lock Clerk inclut React 19.3.x dans ses peerDependencies ; typescript-eslint accepte TS <6.1.
Il reste à résoudre réellement tous les artefacts et compiler ; les anciens target ne sont pas une preuve.

**Alternative écartée** : changer arbitrairement tout le stack ; cela ne répare pas le wrapper
ou l'installation divergente. Action future : npm ci puis build/lint ; diagnostiquer wrapper,
autoriser la résolution Maven normale puis compiler et tester. Si un artefact manque en ligne,
consigner l'erreur et choisir uniquement une version publiée compatible avec le BOM, sans changer D01–D08.

Sources officielles vérifiées : [Spring Boot system requirements](https://docs.spring.io/spring-boot/system-requirements.html),
[Vite 8](https://vite.dev/blog/announcing-vite8), [historique Maven](https://maven.apache.org/docs/history).
Les pages non versionnées sont à rapprocher du BOM lors de l'implémentation.

## R2 — Validation Clerk et email

**Décision** : jeton de session standard, getToken() sans template JWT séparé.
Configurer dans Sessions > Customize session token les claims aud=bloodlink-api et
email_verified={{user.email_verified}}. Le claim email n'est pas fourni par défaut en v2 ;
sa valeur doit être un booléen signé, pas unsafeMetadata ni une valeur UI.

**Raison** : permet de contrôler l'email côté backend sans stocker le mot de passe, sans
CLERK_SECRET_KEY et sans requête Clerk Backend API à chaque appel. Absence/faux/type incorrect
=> 403 EMAIL_NOT_VERIFIED ; JWT cryptographiquement invalide => 401.

**Alternative écartée** : confiance dans la seule interface, ou copie d'un rôle client dans le jeton.

Sources : [session tokens](https://clerk.com/docs/guides/sessions/session-tokens),
[custom session tokens](https://clerk.com/docs/guides/sessions/customize-session-tokens),
[shortcodes JWT](https://clerk.com/docs/guides/sessions/jwt-templates).

## R3 — Resource Server et politique des claims

**Décision** : NimbusJwtDecoder avec issuer/JWKS publics exacts, algorithme asymétrique attendu,
exp/nbf présents et valides, sub/sid non vides, audience bloodlink-api obligatoire et azp exact
présent dans l'allowlist. sts=pending refusé s'il est rencontré. Tolérance horloge 60 s maximum.
Pas de décodage artisanal ni de génération locale avec JJWT.

**Raison** : les validateurs temporels ne prouvent pas seuls la présence des claims. La SPA
utilise une politique azp plus stricte que Clerk (qui peut omettre azp). La recette doit vérifier
que les navigateurs retenus produisent azp ; ne pas assouplir silencieusement le contrôle.
Un client masquant ce claim sera refusé avec la politique MVP documentée.

**Alternative écartée** : audience inventée sans configuration d'instance ; nous la configurons
explicitement. Les valeurs issuer/JWKS/origines restent celles de l'instance personnelle à fournir.
Sources : [vérification Clerk](https://clerk.com/docs/guides/sessions/manual-jwt-verification),
[Spring JWT Resource Server](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html).
La documentation Spring non versionnée peut afficher Security 7.2 ; utiliser la version du BOM réel.

## R4 — Concurrence, compte et rôles

**Décision** : identifiant local et clerk_id unique en MySQL 8, lecture préalable puis insertion
transactionnelle. Conflit d'unicité traité hors transaction perdante, suivi de relecture fraîche.
Switch atomique ciblant seulement active_mode sous conditions USER/ACTIVE. Aucun upsert de compte.
Rôle/statut lus à chaque opération sans cache de permission. ADMIN séparé, comme spec et V2.

**Raison** : protège le mode existant, l'identité et une suspension concurrente sans infrastructure
additionnelle. Pas d'H2 pour prouver la concurrence MySQL. Bootstrap par commande opérateur
explicitement activée, sans endpoint ni compte implicite. Migration Flyway users seule prévue.

**Alternative écartée** : webhook obligatoire, rôle Clerk public, verrou distribué, re-création au switch.

## R5 — Noms, réponse API et périmètre V2

**Décision** : prénom/nom gérés par Clerk. Le client peut transmettre un displayName facultatif
de présentation à création ; valeur de repli serveur Utilisateur, bornes dans data-model.md.
Pas de duplication locale d'email ni de synchronisation nominale obligatoire.
Les trois routes restent inchangées ; contrat précise les réponses et omet hasDonorProfile tant
qu'aucune table donneur n'existe. Cette précision évite d'annoncer un état métier fictif.

La conception V2 remplace certains parcours métier anciens : annuaire et annonces, sans réservations
ni confirmation médicale. Aucun de ces domaines n'est ajouté au lot. La non-perte de données reste
une contrainte du switch, sans créer de fausses tables pour la démontrer.

## R6 — React, nettoyage et révocation

**Décision** : composants Clerk, pont Axios getToken par appel avec désinscription de l'interceptor,
cache par identité et barrière de chargement. Nettoyage sur changement userId/session, signOut,
expiration ; annulation des requêtes et rejet des réponses tardives de l'ancien compte.

**Raison** : évite le Bearer figé et la fuite A→B. La signature hors ligne ne garantit pas la
révocation instantanée d'un JWT déjà émis ; suspension locale bloque l'opération suivante.
Pas de nouvelle connexion WebSocket ni webhook dans ce lot ; fermer celles qui existeraient.
Sources : [useAuth React](https://clerk.com/docs/react/reference/hooks/use-auth),
[SignUp React](https://clerk.com/docs/react/reference/components/authentication/sign-up).

## Inconnues résolues et dépendances d'exécution

Aucune décision de conception bloquante restante. Les valeurs personnelles Clerk/MySQL et
l'accès réseau/installation sont des prérequis de recette, pas des paramètres inventés dans le dépôt.
Aucun build applicatif complet réussi ni test d'intégration n'est revendiqué.

## R7 — Build après implémentation

npm ci a réinstallé les dépendances verrouillées et résolu Clerk/Leaflet sans supprimer l’import CSS.
Avec le téléchargement autorisé depuis Maven Central, Maven système a résolu le parent 4.2.0.
Le wrapper 3.10.1 a ensuite compilé le backend et exécuté les tests, sans changement de version.
Spring Security 7.2.0 et Flyway 12.11.0 se résolvent sous le BOM existant. La validation
cryptographique de test, dont la rotation JWKS, reste distincte de la recette avec Clerk réel.
