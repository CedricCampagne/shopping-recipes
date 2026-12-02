# Étape 1 : construction avec le JDK et Maven
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# On copie d'abord ce qui décrit les dépendances : cette couche est mise en cache
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Puis le code : seul ce qui suit est refait quand le code change
COPY src src
RUN ./mvnw clean package -DskipTests -B

# Étape 2 : exécution avec le JRE seul, sans privilèges
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system --no-create-home appuser
COPY --from=build /app/target/*.jar app.jar
USER appuser

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "app.jar"]