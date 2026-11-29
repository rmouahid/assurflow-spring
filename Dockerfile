# Étape 1 : compiler l'application. Le pom.xml est copié seul d'abord, pour que
# les dépendances Maven restent en cache tant qu'il ne change pas.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

# Étape 2 : le war exécutable (Tomcat embarqué de Spring Boot) sur un JRE seul.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/assurflow.war /app/assurflow.war
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/assurflow.war"]
