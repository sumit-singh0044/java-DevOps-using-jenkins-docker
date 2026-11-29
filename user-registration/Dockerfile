FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# the parent pom lists all 3 modules, so all 3 poms must be present
COPY pom.xml .
COPY api-gateway/pom.xml api-gateway/
COPY billing-service/pom.xml billing-service/
COPY user-registration/pom.xml user-registration/
COPY user-registration/src user-registration/src
RUN mvn -B -q -pl user-registration -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/user-registration/target/user-registration-*.jar app.jar
EXPOSE 5051
ENTRYPOINT ["java", "-jar", "app.jar"]