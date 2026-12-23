# Multi-stage Dockerfile for Java application
# Stage 1: Build the Java application
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /build

# Copy Maven files
COPY pom.xml .
COPY src ./src

# Build the application (skip tests for faster builds)
RUN apt-get update && apt-get install -y maven \
    && mvn clean package -DskipTests \
    && apt-get clean && rm -rf /var/lib/apt/lists/*

# Stage 2: Runtime image with Java
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# Copy the built JAR from builder stage
COPY --from=builder /build/target/*.jar app.jar

# Create uploads directory
RUN mkdir -p /app/uploads

# Set default port (Railway will override with PORT env var)
ENV PORT=8082
ENV JAVA_OPTS="-Xmx512m -Xms256m"

# Expose the application port
EXPOSE ${PORT}

# Run the application with the PORT from environment
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Dserver.port=${PORT} -jar app.jar"]
