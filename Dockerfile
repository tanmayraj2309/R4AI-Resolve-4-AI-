# Stage 1: Build React + Vite frontend static bundle
FROM node:22-alpine AS frontend-build
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# Stage 2: Bundle static frontend into Spring Boot & build fat JAR
FROM maven:3.9.9-eclipse-temurin-21 AS backend-build
WORKDIR /backend
COPY backend/pom.xml ./
RUN mvn dependency:go-offline -B
COPY backend/src ./src
COPY --from=frontend-build /frontend/dist ./src/main/resources/static/
RUN mvn package -DskipTests -B

# Stage 3: Minimal production runtime (honors dynamic $PORT on Render/Railway/Cloud Run)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=backend-build /backend/target/*.jar app.jar
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -XX:MaxRAMPercentage=75.0 -Dserver.port=${PORT:-8080} -jar app.jar"]
