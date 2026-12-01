FROM eclipse-temurin:21.0.13_9-jdk-ubi9-minimal
COPY target/courier-project-0.0.1-SNAPSHOT.jar app.jar
CMD ["java", "-jar", "app.jar"]
