# Contexto de build: la raíz del repo (el jar incluye ../frontend como recursos estáticos)
#   docker build -f backend/Dockerfile -t adaptacode .
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /repo
COPY backend/pom.xml backend/pom.xml
RUN mvn -q -B -f backend/pom.xml dependency:go-offline
COPY backend/src backend/src
COPY frontend frontend
RUN mvn -q -B -f backend/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /repo/backend/target/adaptacode-backend-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
