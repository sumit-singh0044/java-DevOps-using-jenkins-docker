FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# the parent pom lists all 3 modules, so all 3 poms must be present
COPY pom.xml .
COPY api-gateway/pom.xml api-gateway/
COPY billing-service/pom.xml billing-service/
COPY user-registration/pom.xml user-registration/
COPY billing-service/src billing-service/src
RUN mvn -B -q -pl billing-service -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/billing-service/target/billing-service-*.jar app.jar
EXPOSE 5052
ENTRYPOINT ["java", "-jar", "app.jar"]