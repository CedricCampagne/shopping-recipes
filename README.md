# Shopping Recipes

Composez vos listes de courses à partir de vos recettes : l'application ajuste les quantités selon le nombre de personnes, regroupe les ingrédients identiques et exporte la liste en PDF.

**[Essayer la démo en ligne](https://shopping-recipes-six.vercel.app)** : l'inscription est libre, il suffit de créer un compte.

> **Bon à savoir** : le projet est hébergé gratuitement. Après 15 minutes sans visite, l'API se met en veille. La première connexion peut alors prendre **jusqu'à 2 minutes** ; ensuite, tout est instantané.

<!--
Ajouter 2 ou 3 captures dans docs/screenshots/ puis décommenter :

![Liste de courses](docs/screenshots/shopping-list.png)
![Détail d'une recette](docs/screenshots/recipe-detail.png)
-->

## Fonctionnalités

- Inscription, connexion et déconnexion.
- Recettes : création, modification, suppression, recherche et filtrage.
- Ingrédients : gestion avec unités (g, kg, ml, l, pièce, tranche).
- Liste de courses : ajout de plusieurs recettes, quantités recalculées selon les portions, ingrédients identiques regroupés.
- Listes sauvegardées par compte : consultation, changement de statut, suppression.
- Export PDF d'une liste.

## Stack technique

| Couche | Technologies |
|---|---|
| Frontend | Angular 21 (composants standalone, signals, reactive forms), TypeScript, Tailwind CSS |
| Backend | Java 21, Spring Boot 3.2, Spring Security, Spring Data JPA, API REST |
| Base de données | PostgreSQL, migrations Flyway |
| Tests | JUnit 5, Mockito, MockMvc (backend) ; Vitest (frontend) |
| Déploiement | Vercel (front), Render (API en Docker), Supabase (PostgreSQL) |

## Architecture

```mermaid
flowchart LR
    U[Navigateur] -->|HTTPS| V["Vercel<br/>Angular + proxy /api"]
    V -->|"/api/* retransmis"| R["Render<br/>API Spring Boot (Docker)"]
    R -->|JDBC| S[("Supabase<br/>PostgreSQL")]
```

Le dépôt contient deux applications :

- `api/` : l'API REST Spring Boot.
- `front/shopping-recipes-front/` : l'application Angular.

## Choix techniques

- **Authentification par JWT dans un cookie `HttpOnly`, `Secure` et `SameSite=Lax`** : le jeton n'est pas lisible par JavaScript, ce qui limite les conséquences d'une faille XSS. Le cookie est créé et supprimé par une classe dédiée (`AuthCookieFactory`) et lu par un filtre Spring Security.
- **Proxy `/api` côté Vercel** : le navigateur ne parle qu'à un seul domaine, le cookie reste « de première partie » et aucune configuration CORS n'est nécessaire en production.
- **Schéma versionné** : 20 migrations Flyway, Hibernate en `ddl-auto: none`, index sur les clés étrangères.
- **Règles métier côté serveur** : calcul des quantités selon les portions et fusion des ingrédients identiques, couverts par des tests unitaires.
- **PDF généré côté serveur** (Thymeleaf et Flying Saucer).
- **Configuration sûre par défaut** : tout passe par des variables d'environnement, aucun secret dans le dépôt. Le profil `dev` (logs SQL, cookie non `Secure`) n'est activé qu'en local.
- **Image Docker multi-étapes** exécutée par un utilisateur non root.
- **Frontend** : routes chargées à la demande, guard d'authentification, intercepteur HTTP qui gère l'expiration de session.

## Lancer le projet en local

### Prérequis

- Java 21
- Node.js compatible Angular 21 (20.19+ ou 22.12+)
- PostgreSQL

### Backend

1. Créer une base vide, par exemple `shoppinglist`.
2. Dans `api/`, copier `.env.example` vers `.env` et renseigner les valeurs (voir le tableau ci-dessous).
3. Charger les variables puis démarrer l'API (exemple avec Git Bash ou Linux) :

```bash
cd api
set -a; source .env; set +a
./mvnw spring-boot:run
```

L'API écoute sur `http://localhost:8080`. Flyway crée le schéma au premier démarrage. Les variables peuvent aussi être définies dans la configuration d'exécution de votre IDE.

### Frontend

```bash
cd front/shopping-recipes-front
npm install
npm start
```

L'application est disponible sur `http://localhost:4200` et appelle l'API locale (`environment.development.ts`).

### Variables d'environnement de l'API

| Variable | Rôle |
|---|---|
| `DB_URL` | Adresse JDBC, par exemple `jdbc:postgresql://localhost:5432/shoppinglist` |
| `DB_USERNAME` / `DB_PASSWORD` | Identifiants PostgreSQL |
| `JWT_SECRET` | Clé de signature des jetons, 32 caractères minimum |
| `JWT_EXPIRATION` | Durée de vie du jeton en millisecondes (ex. `86400000` pour 24 h) |
| `SPRING_PROFILES_ACTIVE` | `dev` en local uniquement ; à ne pas définir en production |
| `PORT` | Facultatif, `8080` par défaut |

### Avec Docker (facultatif)

```bash
docker build -t shopping-recipes-api ./api
docker run --rm -p 8080:8080 --env-file api/.env \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/shoppinglist \
  shopping-recipes-api
```

## Tests

```bash
# Backend
cd api && ./mvnw test

# Frontend
cd front/shopping-recipes-front && npm test
```

Plus de 130 tests côté backend (services, calculs de quantités, sécurité JWT, cookie d'authentification, contrôleurs) et plus de 40 côté frontend (services HTTP, guard, intercepteur, initialisation de session, formulaire de connexion).

## Déploiement

| Service | Rôle | Remarque |
|---|---|---|
| Vercel | Front Angular | `vercel.json` : retransmission de `/api/*` vers l'API et repli vers `index.html` |
| Render | API (Docker, dossier `api/`) | Offre gratuite, mise en veille après 15 min d'inactivité |
| Supabase | PostgreSQL | Connexion par session pooler |

Chaque fusion dans `main` déclenche le redéploiement.

## Limites connues et pistes d'amélioration

- Démarrage à froid de l'API (offre gratuite) : prévoir un message d'attente côté interface.
- Pas encore d'intégration continue (GitHub Actions) ni de limitation des tentatives de connexion.
- Mise à jour de Spring Boot vers une version plus récente.
- Tests d'intégration avec une vraie base PostgreSQL (Testcontainers).
- Centralisation des messages et des états de chargement de l'interface.

## Auteur

**Cédric Campagne**, développeur web en reconversion professionnelle.
[LinkedIn](https://www.linkedin.com/in/VOTRE-PROFIL) · [Portfolio](https://VOTRE-PORTFOLIO)
