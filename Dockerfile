# syntax=docker/dockerfile:1
# RPG Ninja Online — build + runtime. A Railway usa este Dockerfile
# automaticamente quando ele está na raiz do repositório.
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY ninja-rpg-api/pom.xml ninja-rpg-api/pom.xml
COPY ninja-rpg-api/maven-settings.xml ninja-rpg-api/maven-settings.xml
COPY ninja-rpg-api/src ninja-rpg-api/src
# Espelho do Maven Central (settings) + até 3 tentativas: o Central direto
# devolve 429 para IPs de build compartilhados e derruba o deploy.
RUN cd ninja-rpg-api && \
    for i in 1 2 3; do \
      mvn -B -s maven-settings.xml package -DskipTests && break; \
      echo "Tentativa $i falhou, aguardando para tentar de novo..."; sleep 20; \
    done && test -f target/ninja-rpg-api-1.0.0.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/ninja-rpg-api/target/ninja-rpg-api-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
