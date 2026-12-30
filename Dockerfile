FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src

# Build the application
RUN mvn -B clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
WORKDIR /app

# Create logs directory owned by the non-root user
RUN mkdir -p /app/logs && chown -R appuser:appgroup /app

# Copy the built JAR file from the build stage
COPY --from=build /app/target/*.jar app.jar
RUN chown appuser:appgroup app.jar

USER appuser

# Environment variables with safe defaults where appropriate
ENV JWT_EXPIRATION_TIME=900000
ENV ALLOWED_ORIGINS=http://localhost:5173

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
