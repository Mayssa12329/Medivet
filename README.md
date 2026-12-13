# MediVet Connect — Version finale

Plateforme distribuée de gestion vétérinaire et de protection animale basée sur une architecture **microservices Spring Boot** (backend) et une interface **Angular** (frontend).

> Dépôt : https://github.com/Mayssa12329/Medivet.git  
> Branche : `main`

## Sommaire

- [Présentation](#présentation)
- [Fonctionnalités principales](#fonctionnalités-principales)
- [Architecture](#architecture)
- [Stack technique](#stack-technique)
- [Prérequis](#prérequis)
- [Démarrage rapide (Docker Compose)](#démarrage-rapide-docker-compose)
- [Accès utiles](#accès-utiles)
- [Comptes de test](#comptes-de-test)
- [Exécution locale (sans Docker)](#exécution-locale-sans-docker-service-par-service)
- [Vérification E2E](#vérification-e2e)
- [Structure du projet](#structure-du-projet)
- [Configuration](#configuration-variables-denvironnement)
- [Documentation complémentaire](#documentation-complémentaire)

## Présentation

**MediVet Connect** centralise les interactions entre propriétaires d'animaux, vétérinaires, bénévoles/refuges et administrateurs autour d'un même écosystème :

- gestion des comptes et des rôles (JWT) ;
- carnet de santé numérique des animaux (PetPass) ;
- prise de rendez-vous vétérinaires ;
- signalement d'animaux en détresse et coordination des missions de secours ;
- adoption (annonces, candidatures, rencontres) ;
- catalogue produits vétérinaires (VetPharma) ;
- notifications et audit administrateur.

L'architecture applique le principe **Database-per-Service** : chaque microservice possède sa propre base PostgreSQL. Les échanges inter-services se font via **REST**, **gRPC**, **SOAP** et un bus d'événements **RabbitMQ**.

## Fonctionnalités principales

- **Authentification & utilisateurs** : inscription, connexion, JWT, profil, gestion des rôles, validation des comptes professionnels.
- **PetPass** : création/gestion des animaux, dossier médical, vaccinations, autorisations d'accès vétérinaire.
- **VetBooking** : gestion des créneaux, réservation/annulation de rendez-vous, file d'attente.
- **HelpAnimal** : signalement d'un animal (photo + géolocalisation), suivi du dossier, clôture du sauvetage.
- **RescueCoordination** : création/suivi des missions de secours, assignation d'intervenants (gRPC).
- **AdoptAnimal** : publication d'annonces, candidatures, rencontres, vérification d'éligibilité et d'identité (SOAP VetInterop).
- **VetPharma** : gestion du catalogue produits (REST + gRPC).
- **Notification** : consommation des événements métier (RabbitMQ) et consultation des notifications.
- **Admin** : supervision, modération, orchestration et journal d'audit.
- **API Gateway** : point d'entrée unique (`/api/**`) avec routage vers les microservices.
- **Frontend Angular** : interface web unifiée (dashboard, pets, booking, adoption, secours, admin, etc.).

## Architecture

```text
[Frontend Angular :4200]
          |
          v
[API Gateway :8080]  ---- JWT / routage /api/v1/**
   |      |      |      |      |      |      |      |      |
 auth  petpass vetbook help  adopt rescue vetpharma notif  admin
 8081   8082    8083   8084  8085  8086    8087    8088   8089
   |      |      |      |      |      |      |      |      |
 auth_db pet_db vet_db help_db adopt rescue vet_db notif admin_db
                                        db            db

Services transverses : RabbitMQ (5672/15672), VetInterop SOAP (8090), PostgreSQL (une DB par service)
```

### Microservices et ports

| Service | Rôle | Port(s) | Base de données (hôte:conteneur) |
|---|---|---:|---|
| `api-gateway` | Point d'entrée unique, routage API | 8080 | - |
| `auth-service` | Authentification, JWT, utilisateurs, rôles | 8081 | `5431:5432` (`auth_db`) |
| `petpass-service` | Animaux, carnet médical, vaccins, autorisations | 8082 | `5432:5432` (`petpass_db`) |
| `vetbooking-service` | Vétérinaires, créneaux, rendez-vous, file d'attente | 8083 | `5453:5432` (`vetbooking_db`) |
| `helpanimal-service` | Signalements, photos, suivi de secours | 8084 | `5434:5432` (`helpanimal_db`) |
| `adoptanimal-service` | Annonces d'adoption, candidatures, rencontres | 8085 | `5435:5432` (`adoptanimal_db`) |
| `rescuecoordination-service` | Missions de secours (REST + gRPC) | 8086 / 9090(gRPC) | `5437:5432` (`rescue_db`) |
| `vetpharma-service` | Catalogue produits (REST + gRPC) | 8087 / 9091(gRPC) | `5436:5432` (`vetpharma_db`) |
| `notification-service` | Notifications et préférences (consommateur RabbitMQ) | 8088 | `5439:5432` (`notification_db`) |
| `admin-service` | Administration, orchestration, audit | 8089 | `5440:5432` (`admin_db`) |
| `vetinterop-service` | Registre d'identité/puces (SOAP + API REST) | 8090 | `5438:5432` (`vetinterop_db`) |
| `frontend` | Interface web Angular | 4200 | - |
| `rabbitmq` | Bus d'événements (AMQP + UI management) | 5672 / 15672 | - |

### Communications inter-services

- **REST** : appels synchrones entre services (ex. auth ↔ petpass/vetbooking, vetbooking → petpass, helpanimal → petpass, etc.).
- **gRPC** : RescueCoordination (missions) et VetPharma (produits), avec jeton interne partagé.
- **SOAP** : VetInterop pour la vérification d'identité de puce (adoptanimal/petpass).
- **RabbitMQ** : publication/consommation d'événements métier (notifications, audit, changements d'état).
- **Sécurité** : JWT pour les endpoints protégés, contrôle des rôles (`PROPRIETAIRE`, `VETERINAIRE`, `ADMINISTRATEUR`).

## Stack technique

- **Backend** : Java 17, Spring Boot 3, Spring Security (JWT), Spring Data JPA, Spring Cloud Gateway
- **Base de données** : PostgreSQL 16 (une instance par service)
- **Messagerie** : RabbitMQ (AMQP)
- **Interopérabilité** : REST, gRPC, SOAP/WSDL
- **Frontend** : Angular 21, TypeScript, RxJS
- **Conteneurisation** : Docker, Docker Compose
- **Documentation API** : OpenAPI/Swagger (springdoc)
- **Tests / vérification** : Postman, script PowerShell E2E (`e2e-verification.ps1`)

## Prérequis

- **Docker** et **Docker Compose** (recommandé pour lancer tout le projet)
- **Java 17+** et **Maven 3.9+** (pour exécution locale hors Docker)
- **Node.js 20+** et **npm** (pour lancer le frontend en local)

## Démarrage rapide (Docker Compose)

1. Cloner le dépôt :

```bash
git clone https://github.com/Mayssa12329/Medivet.git
cd Medivet
git checkout main
```

2. (Optionnel) Créer un fichier `.env` à partir du modèle :

```bash
cp .env.example .env
```

3. Construire et démarrer tous les services :

```bash
docker compose up -d --build
```

4. Vérifier l'état des conteneurs :

```bash
docker compose ps
```

5. Arrêter le projet :

```bash
docker compose down
```

> Au premier démarrage, la construction Maven/Angular peut prendre plusieurs minutes.

## Accès utiles

| Composant | URL |
|---|---|
| Frontend | http://localhost:4200 |
| API Gateway | http://localhost:8080 |
| Swagger Auth | http://localhost:8081/swagger-ui/index.html |
| Swagger PetPass | http://localhost:8082/swagger-ui/index.html |
| Swagger VetBooking | http://localhost:8083/swagger-ui/index.html |
| Swagger HelpAnimal | http://localhost:8084/swagger-ui/index.html |
| Swagger AdoptAnimal | http://localhost:8085/swagger-ui/index.html |
| Swagger RescueCoordination | http://localhost:8086/swagger-ui/index.html |
| Swagger VetPharma | http://localhost:8087/swagger-ui/index.html |
| Swagger Notification | http://localhost:8088/swagger-ui/index.html |
| Swagger Admin | http://localhost:8089/swagger-ui/index.html |
| RabbitMQ Management | http://localhost:15672 (medivet / medivet_password par défaut) |

## Comptes de test

### Administrateur (créé au démarrage si seed activé)

- Email : `admin@medivet.fr`
- Mot de passe : `Admin@123`

> Configurable via les variables `MEDIVET_SEED_ADMIN_*` dans `docker-compose.yml` / `.env`.

### Vétérinaires (comptes de test)

- `vet.test@medivet.fr` / `password123`
- `vet2@medivet.fr` / `password123`

Voir aussi : `COMPTES_VETERINAIRES.md`.

## Exécution locale (sans Docker, service par service)

Exemple pour lancer un microservice :

```bash
mvn spring-boot:run -pl backend/auth-service
```

Compilation globale :

```bash
mvn clean test-compile
```

Frontend (développement) :

```bash
cd frontend
npm install
npm start
```

Le frontend utilise un proxy (`proxy.conf.json`) vers l'API Gateway (`http://localhost:8080`).

## Vérification E2E

Un script de vérification bout en bout est fourni :

```powershell
./e2e-verification.ps1
```

Il exécute les scénarios principaux via l'API Gateway (inscription/authentification, flux métier inter-services, etc.).

## Structure du projet

```text
medivet-local-integration/
├── backend/                        # Tous les microservices Spring Boot
│   ├── api-gateway/                # Passerelle API (Spring Cloud Gateway)
│   ├── auth-service/               # Authentification & utilisateurs
│   ├── petpass-service/            # Carnet de santé animal
│   ├── vetbooking-service/         # Rendez-vous vétérinaires
│   ├── helpanimal-service/         # Signalements / secours
│   ├── adoptanimal-service/        # Adoption
│   ├── rescuecoordination-service/ # Missions de secours (REST + gRPC)
│   ├── vetpharma-service/          # Produits vétérinaires (REST + gRPC)
│   ├── notification-service/       # Notifications (RabbitMQ)
│   ├── admin-service/              # Administration & audit
│   └── vetinterop-service/         # Registre d'identité (SOAP)
├── frontend/                       # Application Angular
├── docs/                           # Architecture, scénarios, rapports
├── postman/                        # Collections Postman
├── docker-compose.yml              # Orchestration complète
├── .env.example                    # Exemple de configuration
├── e2e-verification.ps1            # Script de vérification E2E
└── pom.xml                         # POM parent (multi-modules Maven)
```

## Configuration (variables d'environnement)

Les principales variables sont documentées dans `.env.example` (ports DB, identifiants DB, secrets JWT, tokens internes, comptes seed, RabbitMQ, etc.).

Points importants :

- changer `JWT_SECRET` en environnement réel ;
- changer les mots de passe DB/tokens internes par défaut ;
- ne pas commiter de secrets (`.env` est prévu pour la config locale).

## Documentation complémentaire

- `docs/architecture.md` — vue d'architecture
- `docs/scenarios/` — scénarios fonctionnels/E2E
- `docs/rapport/` — livrables et rapport
- `postman/` — collections de tests API
- `COMPTES_VETERINAIRES.md` — comptes de test vétérinaires

## Équipe / livraison

Projet académique **MediVet Connect** (version finale intégrée), regroupant les modules Auth, PetPass, VetBooking, HelpAnimal, AdoptAnimal, RescueCoordination, VetPharma, Notification, Admin, VetInterop, API Gateway et Frontend.
