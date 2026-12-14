# BloodLink

BloodLink est une application web de mise en relation entre personnes qui recherchent des donneurs de sang et des donneurs potentiels. Elle permet de publier et consulter des demandes, de gérer des profils donneurs et de suivre les interactions. Elle ne remplace pas les professionnels de santé ni les centres de transfusion.

## Fonctionnalités disponibles

- Inscription et connexion avec Clerk, vérification du jeton côté API et création du profil local.
- Espaces adaptés aux donneurs, aux demandeurs et à l’administration.
- Profil donneur et consultation des demandes.
- Création, consultation et suivi des demandes de sang.
- Interactions entre donneurs et demandeurs, avec partage des coordonnées selon les règles de l’application.
- Signalement et modération des demandes.
- Interface responsive avec thème clair/sombre.

La géolocalisation et les notifications temps réel sont des objectifs de conception, mais ne sont pas nécessaires au parcours actuellement livré.

## Technologies

| Partie | Technologies |
| --- | --- |
| Frontend | React 19, TypeScript, Vite, React Router, TanStack Query |
| Authentification | Clerk (`@clerk/react`) |
| Backend | Java 17, Spring Boot, Spring Security, Spring Data JPA |
| Base de données | MySQL 8+, migrations Flyway |
| Temps réel | Spring WebSocket est configuré côté backend |
| Tests frontend | Vitest, Testing Library |

## Organisation du dépôt

- `frontend/` : application React et ses tests.
- `backend/` : API Spring Boot, migrations SQL et tests.


## Prérequis

- JDK 17 ou supérieur.
- Node.js compatible avec Vite 8 et npm.
- MySQL 8.0.16 ou supérieur, avec une base de développement dédiée.
- Une application Clerk de développement configurée pour l’origine `http://localhost:5173`.

## Configuration locale

Les fichiers `.env` contiennent des valeurs locales et ne doivent pas être ajoutés à Git. Des exemples sont fournis dans `backend/.env.example` et `frontend/.env.example`.

1. Copiez chaque fichier `.env.example` en `.env` dans son dossier respectif.
2. Dans `backend/.env`, renseignez l’issuer et l’URL JWKS de votre application Clerk, l’audience `bloodlink-api`, l’origine autorisée, ainsi que l’URL, l’utilisateur et le mot de passe MySQL.
3. Dans `frontend/.env`, renseignez `VITE_CLERK_PUBLISHABLE_KEY` et l’URL de l’API, généralement `http://localhost:8080/api`.
4. Configurez le jeton de session Clerk avec l’audience `bloodlink-api` et le claim booléen `email_verified`.

Pour la recette d’authentification et la configuration complète, consultez le [guide de démarrage](specs/001-user-auth/quickstart.md). Les tests backend utilisent uniquement la base locale dédiée `bloodlink_auth_test`.

## Démarrage

Dans deux terminaux, depuis la racine du dépôt :

```powershell
Set-Location backend
.\mvnw.cmd spring-boot:run
```

```powershell
Set-Location frontend
npm ci
npm run dev
```

L’application frontend est disponible sur <http://localhost:5173> et l’API sur <http://localhost:8080>.
Au premier démarrage, Flyway applique les migrations à la base configurée. Assurez-vous que MySQL est lancé et que les identifiants de développement sont corrects.

## Vérifications

```powershell
# Frontend
Set-Location frontend
npm run build
npm run lint
npm run test -- --run

# Backend
Set-Location ..\backend
.\mvnw.cmd verify
```

Les tests d’intégration MySQL nécessitent une base `bloodlink_auth_test` locale distincte de la base de développement. Le [guide de démarrage et de recette](specs/001-user-auth/quickstart.md) détaille la configuration et les scénarios manuels.
