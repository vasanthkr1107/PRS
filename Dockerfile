# =============================================================================
# Pugazh Tex — Single-Service Multi-Stage Dockerfile
# Stage 1: Build Vite frontend with Node 20 -> backend/src/main/resources/static
# Stage 2: Build Spring Boot JAR with Maven + JDK 17 (bundles static SPA)
# Stage 3: Run on eclipse-temurin:17-jre as a non-root user
# =============================================================================

# --- Stage 1: Frontend Build ---
FROM node:20-alpine AS frontend-builder
WORKDIR /workspace
COPY package.json package-lock.json ./
RUN npm ci
COPY index.html vite.config.js ./
COPY public ./public
COPY src ./src
RUN npm run build

# --- Stage 2: Backend JAR Build ---
FROM maven:3.9.9-eclipse-temurin-17-alpine AS backend-builder
WORKDIR /backend
COPY backend/pom.xml ./
RUN mvn dependency:go-offline -B
COPY backend/src ./src
# Copy Vite output built into backend/src/main/resources/static
COPY --from=frontend-builder /workspace/backend/src/main/resources/static ./src/main/resources/static
RUN mvn package -DskipTests -B

# --- Stage 3: Production Runtime (non-root) ---
FROM eclipse-temurin:17-jre
WORKDIR /app

RUN groupadd --system appgroup \
    && useradd --system --gid appgroup --home-dir /app --shell /sbin/nologin appuser \
    && mkdir -p /app/uploads/products \
    && chown -R appuser:appgroup /app

COPY --from=backend-builder --chown=appuser:appgroup /backend/target/pugazhtex-backend-1.0.0.jar /app/app.jar

ENV PORT=8080
ENV SPRING_PROFILES_ACTIVE=prod
ENV UPLOAD_DIR=/app/uploads
ENV JAVA_OPTS="-Xmx300m -XX:+UseSerialGC"

EXPOSE 8080
USER appuser

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Djava.awt.headless=true -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
