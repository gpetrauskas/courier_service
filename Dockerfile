FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app-backend
COPY pom.xml .
RUN mvn dependency:resolve-plugins dependency:go-offline
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21.0.13_9-jdk-ubi9-minimal
COPY --from=build /app-backend/target/courier-project-0.0.1-SNAPSHOT.jar app-backend.jar
CMD ["java", "-jar", "app-backend.jar"]
