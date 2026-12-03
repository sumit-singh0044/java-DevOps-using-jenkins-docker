# Microservices Demo (Java 21 / Spring Boot 3.3 / MySQL)

| Service           | Port | Database   | Role                                                             |
|-------------------|------|------------|------------------------------------------------------------------|
| api-gateway       | 5050 | -          | Single entry point (Spring Cloud Gateway)                        |
| user-registration | 5051 | `userdb`   | Registers users, notifies billing after commit                   |
| billing-service   | 5052 | `billingdb`| Creates a FREE billing account when a user-created event arrives |

```
client -> gateway:5050 -> /api/users/**   -> user-registration:5051
                       -> /api/billing/** -> billing-service:5052
user-registration --(async POST /internal/events/user-created)--> billing-service
```
`/internal/**` on billing is deliberately not routed through the gateway.

## Requirements
JDK 21, Maven 3.9+, MySQL 8 (or Docker)

## 1. Start MySQL
Option A - Docker:

    docker compose up -d

Option B - your own MySQL: make sure the user/password match the settings below.
The databases `userdb` and `billingdb` are created automatically
(`createDatabaseIfNotExist=true`), and tables are created by Hibernate (`ddl-auto=update`).

## Configuration (application.properties)
Each DB-backed service reads these environment variables (defaults in brackets):

    DB_HOST [localhost]   DB_PORT [3306]   DB_USERNAME [root]   DB_PASSWORD [root]
    BILLING_SERVICE_URL [http://localhost:5052]   (user-registration, gateway)
    USER_SERVICE_URL    [http://localhost:5051]   (gateway)

Example: `DB_PASSWORD=secret mvn -pl billing-service spring-boot:run`

## 2. Build
    mvn clean package

## 3. Run (3 terminals, project root; start billing first)
    mvn -pl billing-service spring-boot:run
    mvn -pl user-registration spring-boot:run
    mvn -pl api-gateway spring-boot:run

## 4. Try it (always through the gateway)
    curl -X POST http://localhost:5050/api/users \
      -H "Content-Type: application/json" \
      -d '{"name":"Sumit","email":"sumit@example.com"}'

    curl http://localhost:5050/api/users
    curl http://localhost:5050/api/billing/accounts
    curl http://localhost:5050/api/billing/accounts/1

Billing log should print: `Billing account 1 created for user 1 ...`

Verify in MySQL:

    docker exec -it microservices-mysql mysql -uroot -proot \
      -e "select * from userdb.users; select * from billingdb.billing_accounts;"

## Ideas to extend
Replace the REST notification with Kafka (outbox pattern), add JWT at the gateway,
add Dockerfiles, use Flyway instead of `ddl-auto=update`, and a non-root DB user.


# Jenkins CI/CD Setup (Docker + ngrok + GitHub Webhook)

Local CI/CD for the microservices project (`api-gateway`, `user-registration`, `billing-service`).
Jenkins runs in Docker, builds the code with Maven, builds Docker images, and redeploys the containers.
A GitHub webhook, exposed through ngrok, triggers a build on every push.

## Architecture

```
git push ──▶ GitHub ──webhook──▶ ngrok (public URL) ──▶ Jenkins container
                                                            │
                                   checkout ─▶ mvn verify ─▶ docker compose build/up
                                                            │ (docker.sock)
                                                            ▼
                                                  Docker Desktop engine
                                      (mysql, billing-service, user-registration)
```

- Jenkins runs in a container and controls the **host's Docker engine** through the mounted `/var/run/docker.sock`.
- Images and containers created by the pipeline appear in Docker Desktop next to the Jenkins container.
- ngrok is needed because GitHub cannot reach `localhost:8080` on a laptop.

## Prerequisites

- Docker Desktop (with Docker Compose)
- A GitHub repository containing this project
- A free ngrok account and its authtoken (https://dashboard.ngrok.com/get-started/your-authtoken)

## 1. Jenkins + ngrok with Docker Compose

Create a separate folder (e.g. `jenkins-local/`) with these files.

### `Dockerfile`

```dockerfile
FROM jenkins/jenkins:lts-jdk21
USER root
RUN apt-get update && apt-get install -y maven git && rm -rf /var/lib/apt/lists/*
# Docker CLI + compose plugin, so pipelines can run docker commands
COPY --from=docker:27-cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=docker:27-cli /usr/local/libexec/docker/cli-plugins/docker-compose /usr/local/lib/docker/cli-plugins/docker-compose
```

### `.env`

```
NGROK_AUTHTOKEN=your-ngrok-authtoken
```

Do not commit this file. Add `.env` to `.gitignore`.

### `docker-compose.yml`

```yaml
name: jenkins-local

services:
  jenkins:
    build: .
    container_name: jenkins
    user: root                        # local use only (needed for the Docker socket)
    ports:
      - "8080:8080"                   # Jenkins UI
      - "50000:50000"                 # build agents
    volumes:
      - jenkins-home:/var/jenkins_home
      - /var/run/docker.sock:/var/run/docker.sock

  ngrok:
    image: ngrok/ngrok:latest
    container_name: ngrok
    command: http jenkins:8080
    environment:
      NGROK_AUTHTOKEN: ${NGROK_AUTHTOKEN}
    ports:
      - "4040:4040"                   # ngrok inspector
    depends_on:
      - jenkins

volumes:
  jenkins-home:
```

No Dockerfile is needed for ngrok, because the official image is pulled directly.

### Start

```bash
docker compose up -d --build
docker compose logs -f jenkins
```

Wait for `Jenkins is fully up and running`. Get the initial admin password with:

```bash
docker compose exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

## 2. First-time Jenkins setup

1. Open http://localhost:8080 and paste the initial password.
2. Choose **Install suggested plugins** (includes the Git and GitHub plugins).
3. Create the admin user.

Verify the tools inside the container:

```bash
docker compose exec jenkins mvn -v
docker compose exec jenkins docker version
docker compose exec jenkins docker compose version
```

## 3. Jenkinsfile

Place a file named `Jenkinsfile` (no extension) in the **root of the project repository**.

```groovy
pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
    }

    environment {
        COMPOSE_PROJECT_NAME = 'microservices-demo'
    }

    stages {
        stage('Checkout') {
            steps {
                echo 'Starting source code checkout from Git repository...'
                checkout scm
                echo 'Source code checkout completed successfully!'
            }
        }

        stage('Build & Test') {
            steps {
                echo 'Starting Maven build and test execution...'
                sh 'mvn -B clean verify'
                echo 'Maven build and tests completed successfully!'
            }
        }

        stage('Docker images') {
            steps {
                echo 'Starting Docker image build using Docker Compose...'
                sh 'docker compose build'
                echo 'Docker images built successfully!'
            }
        }

        stage('Deploy') {
            steps {
                echo 'Starting containers with the new images...'
                sh 'docker compose up -d'
                sh 'docker compose ps'
                echo 'Deployment completed!'
            }
        }
    }

    post {
        success { echo 'Pipeline completed successfully!' }
        failure { echo 'Pipeline failed! Please check the Jenkins console logs.' }
    }
}
```

The stages are: **Checkout**, **Build & Test**, **Docker images**, and **Deploy**.
`docker compose up -d` recreates only the services whose image changed. MySQL data is kept in its volume.

## 4. Create the Jenkins pipeline job

1. **New Item** → name (e.g. `microservices-demo`) → **Pipeline** → OK.
2. Under **Build Triggers**, tick **GitHub hook trigger for GITScm polling**.
3. Under **Pipeline** set:
    - Definition: **Pipeline script from SCM**
    - SCM: **Git**
    - Repository URL: your GitHub repo URL
    - Credentials: only for private repos (GitHub username + personal access token, added under *Manage Jenkins → Credentials*)
    - Branch Specifier: `*/main`
    - Script Path: `Jenkinsfile`
4. **Save** and click **Build Now** once to confirm the pipeline works.

## 5. Expose Jenkins with ngrok

ngrok starts with the compose stack. Get the public URL by any of these:

- Open http://localhost:4040/status
- Run `docker compose logs ngrok`
- PowerShell: `(Invoke-RestMethod http://localhost:4040/api/tunnels).tunnels.public_url`

The URL looks like `https://xxxx-xxxx.ngrok-free.dev`.

Notes:
- On the free plan the URL changes whenever the ngrok container restarts, and the GitHub webhook must be updated. A free static domain can be claimed in the ngrok dashboard (Domains), then used with `command: http --url=<your-domain> jenkins:8080`.
- Opening the URL in a browser may show an ngrok warning page (click **Visit Site**), then the Jenkins login page. GitHub's webhook calls are not affected by that page.

## 6. Add the GitHub webhook

Repository → **Settings → Webhooks → Add webhook**:

| Field | Value |
|---|---|
| Payload URL | `https://<your-ngrok-url>/github-webhook/` (keep the trailing slash) |
| Content type | `application/json` |
| Events | Just the push event |
| Active | ticked |

After saving, open the webhook → **Recent Deliveries**. A green tick with a `200` response means GitHub can reach Jenkins.

## 7. Verify the automatic build

```bash
git commit --allow-empty -m "test webhook"
git push
```

**Jenkins** (http://localhost:8080)
- A new build appears in **Build History**.
- **Console Output** starts with `Started by GitHub push by <username>`.
- It ends with `Finished: SUCCESS`.

**GitHub**
- The latest delivery under *Settings → Webhooks → Recent Deliveries* has a green tick and `200`.

**ngrok**
- http://localhost:4040/inspect/http shows a `POST /github-webhook/` request with status `200`.

**Docker Desktop / terminal**

```bash
docker ps --format "table {{.Names}}\t{{.Status}}"
docker images --format "table {{.Repository}}\t{{.CreatedSince}}"
```

- The `user-registration` and `billing-service` images show a recent created time.
- The containers show a fresh uptime, while `mysql` keeps its old one.

## Troubleshooting

| Problem | Likely cause / fix |
|---|---|
| Red cross in *Recent Deliveries* | ngrok URL changed or tunnel is down. Check `docker compose logs ngrok` and update the Payload URL. |
| `403` / `404` on the webhook | URL must end with `/github-webhook/` and use the ngrok URL, not `localhost`. |
| Green delivery, but no build | The trigger box is not ticked in the job, or the push was to a different branch than the job's Branch Specifier. |
| `mvn: command not found` in a build | Jenkins image was not built with Maven. Run `docker compose up -d --build`. |
| `Cannot connect to the Docker daemon` | `docker.sock` is not mounted, or Docker Desktop is not running. |
| Port conflict during Deploy | A copy of the services is running outside the pipeline (e.g. from IntelliJ). Stop it. |
| Git checkout fails | Wrong repo URL, or missing credentials for a private repo. |

## Useful commands

```bash
docker compose stop          # stop Jenkins and ngrok, keep jobs and settings
docker compose down          # remove containers, keep the jenkins-home volume
docker compose down -v       # also delete all Jenkins data (jobs, plugins, users)
docker network ls            # list networks
docker volume ls             # list volumes
```

## Security notes

- The ngrok URL makes Jenkins reachable from the internet. Keep the admin login enabled with a strong password, and stop ngrok when not needed.
- Mounting `docker.sock` and running Jenkins as root gives it full control of Docker on the host. Use this setup for local development only.
- Never commit the ngrok authtoken or other credentials.
- Alternative without any tunnel: use **Build Triggers → Poll SCM** (e.g. `H/2 * * * *`) so Jenkins checks GitHub on a schedule..
