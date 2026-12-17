# Stage 1: build the jar with Maven
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Download the libraries first. Docker caches this layer, so it only runs again when pom.xml changes.
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Then compile our code (fast, the libraries are already there)
COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: a small image with only the Java runtime and the jar
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
