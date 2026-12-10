# ─── STAGE 1: Build ────────────────────────────────────────────
# Build context is the repo root (see docker-compose.yml) because this module
# depends on base-library and vendor-component through the Maven reactor.
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app

RUN apk add --no-cache maven

COPY pom.xml .
COPY base-library/pom.xml base-library/pom.xml
COPY vendor-component/pom.xml vendor-component/pom.xml
COPY app-springboot/pom.xml app-springboot/pom.xml
RUN mvn -pl app-springboot -am dependency:go-offline -q

COPY base-library/src base-library/src
COPY vendor-component/src vendor-component/src
COPY app-springboot/src app-springboot/src
RUN mvn -pl app-springboot -am clean package -DskipTests -q

# ─── STAGE 2: Run ──────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=builder /app/app-springboot/target/*.jar app.jar
RUN chown appuser:appgroup app.jar
USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]