# Smart Clinic backend: multi-stage build.
#   Stage 1 (build):   full JDK + Maven compile the app into a jar.
#   Stage 2 (runtime): only a JRE and that jar, so the final image is small and has no build tools.
#
# Build:  docker build -t smart-clinic-app ./app
# Run:    docker compose up -d   (from the repo root; starts MySQL, MongoDB and this app together)

# ---------- Stage 1: build ----------
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /build

# Download dependencies first. This layer is cached and only rebuilt when pom.xml changes,
# so editing source code doesn't re-download everything.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Then compile and package. Tests are skipped here because the context-load test needs live
# databases; the CI workflow runs the tests instead.
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Stage 2: runtime ----------
FROM eclipse-temurin:17-jre

# Run as an unprivileged user instead of root.
RUN groupadd --system spring && useradd --system --gid spring --no-create-home spring
WORKDIR /app

COPY --from=build --chown=spring:spring /build/target/back-end-0.0.1-SNAPSHOT.jar app.jar
USER spring

EXPOSE 8080

# Database hosts and secrets come from environment variables (see docker-compose.yml):
# MYSQL_HOST, MYSQL_PASSWORD, MONGODB_HOST, MONGODB_PASSWORD, JWT_SECRET.
# MaxRAMPercentage lets the JVM size its heap from the container's memory limit.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
