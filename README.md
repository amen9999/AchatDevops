# Achat DevOps

![Jenkins](https://img.shields.io/badge/Jenkins-D24939?logo=jenkins&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
![SonarQube](https://img.shields.io/badge/SonarQube-4E9BCD?logo=sonarqube&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![Prometheus](https://img.shields.io/badge/Prometheus-E6522C?logo=prometheus&logoColor=white)
![Grafana](https://img.shields.io/badge/Grafana-F46800?logo=grafana&logoColor=white)

Jenkins CI/CD pipeline for a Spring Boot purchasing management application: from code to deployment, with
quality checks, security checks and monitoring.

> Team project carried out as part of the DevOps module at SESAME.

- **Build and tests:** Maven compiles the application and runs 32 JUnit tests (services, database queries and full API).
- **Quality:** SonarQube analyzes the code.
- **Security:** OWASP Dependency-Check scans the dependencies, Trivy scans the Docker image.
- **Delivery:** the JAR is published to Nexus, then placed in the Docker image.
- **Deployment:** Docker Compose starts the application, its database and the monitoring.
- **Monitoring:** Prometheus collects the metrics, Grafana displays them.

## Architecture

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/architecture-dark.svg">
  <img src="docs/images/architecture-light.svg" alt="Jenkins compiles, tests and analyzes the code, publishes the JAR to Nexus, builds and scans the Docker image, then deploys it with Docker Compose. Prometheus and Grafana monitor everything.">
</picture>

The OWASP and Trivy scans report vulnerabilities without blocking the pipeline.

## Quick start

You need Java 17, Maven and Docker with Docker Compose. Jenkins is not required to run the application.

```bash
git clone https://github.com/amen9999/AchatDevops.git
cd AchatDevops
cp .env.example .env    # then choose the two MySQL passwords in it
mvn clean package
docker build -f docker/Dockerfile -t achat:1.0.0 .
docker compose up -d
```

| Service | Address |
|---|---|
| API (Swagger) | http://localhost:8082/SpringMVC/swagger-ui/index.html |
| Grafana (`admin` / `admin`) | http://localhost:3000 |
| Prometheus | http://localhost:9090 |
| MailHog | http://localhost:8025 |

In Grafana, add the Prometheus data source `http://prometheus:9090`, then import the dashboards
`1860` (machine), `9964` (Jenkins) and `11378` (Spring Boot).

The `.env` file is ignored by Git: the MySQL passwords are never in the repository.

## Jenkins pipeline

![Full pipeline run in Jenkins](docs/images/pipeline-jenkins.png)

Full run on December 25, 2026, on a temporary Jenkins with SonarQube and Nexus. The OWASP vulnerability
database had been downloaded beforehand.


The [`Jenkinsfile`](Jenkinsfile) expects this configuration in Jenkins:

| Item | Name |
|---|---|
| Tools | `maven-3.9.4`, `java-17` |
| SonarQube server | `sonarqube` |
| Credentials | `nexus-cred`, `sonar-token`, `nvd-api-key`, `mysql-root-password`, `mysql-password` |
| On the machine | Docker and Trivy |

When starting a build, enter the Nexus address in the `NEXUS_IP` parameter. To release a new version, change
the version in `pom.xml` and in the `APP_VERSION` parameter: Nexus keeps the JAR of an already published version.

## Vulnerabilities

Trivy scans of the Docker image, before and after the move to Spring Boot 4.2 and the system package
updates (December 25, 2026):

| Severity | Before | After | Main components fixed |
|---|---|---|---|
| 🔴 CRITICAL | 13 | 0 | Tomcat, Spring, Spring Boot |
| 🟠 HIGH | 65 | 0 | Tomcat, Jackson, Spring, Alpine packages |
| 🟡 MEDIUM | 66 | 0 | Tomcat, Spring, Jackson, Alpine packages |
| 🟢 LOW | 27 | 0 | Tomcat, Logback, Alpine packages |

OWASP also reports 2 vulnerabilities (1 HIGH, 1 MEDIUM) in DOMPurify, a JavaScript library bundled in Swagger UI,
which does not have a fixed version yet. New vulnerabilities are published regularly: the pipeline repeats the scan on every run.

## Structure

```text
.
├── Jenkinsfile          # CI/CD pipeline
├── docker/Dockerfile    # Application image
├── docker-compose.yml   # Application, database and monitoring
├── monitoring/          # Prometheus configuration
├── src/                 # Application code and tests
└── pom.xml
```

## Team

| Role | Responsibility |
|---|---|
| Product Owner | Backlog priorities, validation of deliverables |
| Scrum Master | Facilitation, progress tracking |
| DevOps Developer | Jenkins pipeline, Docker, monitoring |
| Security Developer | OWASP, Trivy, security report |
