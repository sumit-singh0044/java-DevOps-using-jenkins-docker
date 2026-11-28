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
