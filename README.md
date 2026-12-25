# Achat DevOps

![Jenkins](https://img.shields.io/badge/Jenkins-D24939?logo=jenkins&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
![SonarQube](https://img.shields.io/badge/SonarQube-4E9BCD?logo=sonarqube&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-2.7-6DB33F?logo=springboot&logoColor=white)
![Prometheus](https://img.shields.io/badge/Prometheus-E6522C?logo=prometheus&logoColor=white)
![Grafana](https://img.shields.io/badge/Grafana-F46800?logo=grafana&logoColor=white)

Chaîne CI/CD Jenkins d'une application Spring Boot de gestion des achats : du code au déploiement, avec
contrôles de qualité, de sécurité et supervision.

> Projet d'équipe réalisé dans le cadre du module DevOps à SESAME.

- **Build et tests :** Maven compile l'application et lance les tests JUnit.
- **Qualité :** SonarQube analyse le code.
- **Sécurité :** OWASP Dependency-Check examine les dépendances, Trivy examine l'image Docker.
- **Livraison :** le JAR est publié dans Nexus, puis placé dans l'image Docker.
- **Déploiement :** Docker Compose démarre l'application, sa base de données et la supervision.
- **Supervision :** Prometheus relève les métriques, Grafana les affiche.

## Architecture

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/architecture-dark.svg">
  <img src="docs/images/architecture-light.svg" alt="Jenkins compile, teste et analyse le code, publie le JAR dans Nexus, construit et analyse l'image Docker, puis la déploie avec Docker Compose. Prometheus et Grafana supervisent l'ensemble.">
</picture>

Les analyses OWASP et Trivy signalent les failles sans bloquer le pipeline.

## Démarrage rapide

Il faut Java 17, Maven et Docker avec Docker Compose. Jenkins n'est pas nécessaire pour lancer l'application.

```bash
git clone https://github.com/amen9999/AchatDevops.git
cd AchatDevops
cp .env.example .env    # puis y choisir les deux mots de passe MySQL
mvn clean package
docker build -f docker/Dockerfile -t achat:1.0.0 .
docker compose up -d
```

| Service | Adresse |
|---|---|
| API (Swagger) | http://localhost:8082/SpringMVC/swagger-ui/index.html |
| Grafana (`admin` / `admin`) | http://localhost:3000 |
| Prometheus | http://localhost:9090 |
| MailHog | http://localhost:8025 |

Dans Grafana, ajoutez la source de données Prometheus `http://prometheus:9090`, puis importez les tableaux de
bord `1860` (machine), `9964` (Jenkins) et `11378` (Spring Boot).

Le fichier `.env` est ignoré par Git : les mots de passe MySQL ne sont jamais dans le dépôt.

## Pipeline Jenkins

Le [`Jenkinsfile`](Jenkinsfile) attend cette configuration dans Jenkins :

| Élément | Nom |
|---|---|
| Outils | `maven-3.9.4`, `java-17` |
| Serveur SonarQube | `sonarqube` |
| Identifiants | `nexus-cred`, `sonar-token`, `nvd-api-key`, `mysql-root-password`, `mysql-password` |
| Sur la machine | Docker et Trivy |

Au lancement, indiquez l'adresse de Nexus dans le paramètre `NEXUS_IP`. Pour livrer une nouvelle version, changez
la version dans `pom.xml` et dans le paramètre `APP_VERSION` : Nexus garde le JAR d'une version déjà publiée.

## Vulnérabilités

Scans Trivy de l'image Docker, avant et après la mise à jour des bibliothèques et des paquets système
(25 décembre 2026) :

| Sévérité | Avant | Après | Composants restants |
|---|---|---|---|
| 🔴 CRITICAL | 13 | 5 | Spring Boot, Spring |
| 🟠 HIGH | 65 | 12 | Spring, Spring Boot, Micrometer |
| 🟡 MEDIUM | 66 | 18 | Spring, Logback |
| 🟢 LOW | 27 | 9 | Spring, Logback |

Les failles restantes demandent une nouvelle version majeure de Spring Boot : la branche 2.7 ne reçoit plus de
correctifs publics.

## Structure

```text
.
├── Jenkinsfile          # Pipeline CI/CD
├── docker/Dockerfile    # Image de l'application
├── docker-compose.yml   # Application, base de données et supervision
├── monitoring/          # Configuration de Prometheus
├── src/                 # Code et tests de l'application
└── pom.xml
```

## Équipe

| Rôle | Responsabilité |
|---|---|
| Product Owner | Priorités du backlog, validation des livrables |
| Scrum Master | Facilitation, suivi de l'avancement |
| Développeur DevOps | Pipeline Jenkins, Docker, supervision |
| Développeur Sécurité | OWASP, Trivy, rapport de sécurité |
