# syntax=docker/dockerfile:1
# RPG Ninja Online — build + runtime. A Railway usa este Dockerfile
# automaticamente quando ele está na raiz do repositório.
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY ninja-rpg-api/pom.xml ninja-rpg-api/pom.xml
COPY ninja-rpg-api/src ninja-rpg-api/src
RUN cd ninja-rpg-api && mvn -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/ninja-rpg-api/target/ninja-rpg-api-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
