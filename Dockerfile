# =============================================================================
# Pugazh Tex — Unified Full-Stack Single-Container Dockerfile
# Stage 1: Build Vite Frontend (dist/)
# Stage 2: Bundle Frontend into Spring Boot Static Resources & Package JAR
# Stage 3: Lightweight Java 17 Runtime Serving Frontend + REST API + /uploads
# =============================================================================

FROM node:20-alpine AS frontend-builder
WORKDIR /frontend
COPY package.json package-lock.json ./
RUN npm ci
COPY index.html vite.config.js ./
COPY public ./public
COPY src ./src
RUN npm run build

FROM maven:3.9.9-eclipse-temurin-17-alpine AS backend-builder
WORKDIR /backend
COPY backend/pom.xml ./
RUN mvn dependency:go-offline -B
COPY backend/src ./src
# Embed built Vite SPA directly into Spring Boot static resources
COPY --from=frontend-builder /frontend/dist ./src/main/resources/static
RUN mvn package -DskipTests -B

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN mkdir -p /app/uploads/products
COPY --from=backend-builder /backend/target/pugazhtex-backend-1.0.0.jar /app/app.jar

ENV PORT=8080
ENV APP_UPLOAD_DIR=/app/uploads
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
