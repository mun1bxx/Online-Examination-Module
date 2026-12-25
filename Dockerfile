# ---------- Stage 1: Build Spring Boot JAR ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# ---------- Stage 2: Lightweight Java 21 Runtime ----------
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN mkdir -p /app/data

COPY --from=build /build/target/*.jar app.jar

ENV SPRING_PROFILES_ACTIVE=prod
ENV PORT=8080
ENV DATA_DIR=/app/data

EXPOSE 8080

# Tuned memory flags for free-tier 512MB containers
ENTRYPOINT ["sh", "-c", "java -Xmx384m -XX:+UseSerialGC -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
