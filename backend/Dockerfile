# =============================================================================
# Pugazh Tex — Backend-Only Dockerfile for Render (Java 17 + Spring Boot 3.3.5)
# Optimized for Render Free/Starter memory limits (512 MB RAM)
# =============================================================================

FROM maven:3.9.9-eclipse-temurin-17-alpine AS builder
WORKDIR /backend
COPY pom.xml ./
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN mkdir -p /app/uploads/products
COPY --from=builder /backend/target/pugazhtex-backend-1.0.0.jar /app/app.jar

ENV PORT=8080
ENV SPRING_PROFILES_ACTIVE=prod
ENV APP_UPLOAD_DIR=/app/uploads
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -XX:+UseSerialGC -XX:MaxRAMPercentage=70.0 -Djava.awt.headless=true -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
