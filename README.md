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

Configurer les deux fichiers privés .env à partir des exemples backend et frontend, puis suivre
[le guide de démarrage et de recette](specs/001-user-auth/quickstart.md).
Le profil test utilise exclusivement la base locale bloodlink_auth_test.
