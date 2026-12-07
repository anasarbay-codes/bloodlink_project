# BloodLink

## Description

Plateforme de don de sang géolocalisé en urgence.

## Technologies

- Frontend : React + TypeScript
- Backend : Spring Boot
- Database : MySQL / MariaDB
- Security : Spring Security + JWT
- Real-time : WebSocket + STOMP
- Messaging : ActiveMQ Artemis
- Maps : Leaflet + OpenStreetMap

## Actors

- Hospital
- Donor
- Administrator

## Features

- Authentication and authorization
- Emergency blood requests
- Blood compatibility matching
- Donor geolocation
- Real-time notifications
- Request acceptance and locking
- Administration dashboard

## Développement local de l’authentification

Prérequis : JDK 17 ou plus récent, Node.js compatible avec Vite 8, MySQL 8 et une instance Clerk de développement.

1. Créez la base MySQL `bloodlink` et un utilisateur applicatif dédié. Copiez `backend/.env.example` et `frontend/.env.example` vers `.env` dans leurs dossiers respectifs. Renseignez la connexion MySQL, l’issuer et le JWKS Clerk côté backend, ainsi que la clé publiable Clerk côté frontend. Les fichiers `.env` sont ignorés par Git.
2. Dans Clerk, activez la connexion par email et mot de passe avec vérification de l’email. Configurez les claims du jeton de session `aud` (valeur `bloodlink-api`) et `email_verified` (valeur `{{user.email_verified}}`). L’origine locale attendue est `http://localhost:5173`.
3. Depuis la racine, lancez le backend dans un terminal PowerShell :

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

4. Dans un second terminal à la racine, lancez le frontend :

   ```powershell
   cd frontend
   npm ci
   npm run dev
   ```

Ouvrez [BloodLink en local](http://localhost:5173). L’API écoute sur `http://localhost:8080/api`.

Pour les tests Maven, configurez les variables `TEST_DB_*` avec la base locale dédiée `bloodlink_auth_test` et l’utilisateur `bloodlink_test`, puis lancez `.\mvnw.cmd verify` depuis `backend`. Dans `frontend`, lancez `npm run test -- --run`, `npm run lint` et `npm run build`.
