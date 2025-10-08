# Stage 1: Build the app
FROM gradle:8.8.0-jdk21-jammy AS builder
WORKDIR /app

# Copy the build configuration and source
COPY build.gradle settings.gradle ./
COPY src ./src

# Build the Spring Boot app
RUN gradle bootJar --no-daemon

# Stage 2: Create the final, smaller runtime image
FROM openjdk:21-jdk-slim
EXPOSE 8081

# Set environment variable from build argument (passed via docker-compose)
ARG RAG_API_KEY
ENV RAG_API_KEY=${RAG_API_KEY}

# Set the work directory
WORKDIR /app

# Copy the built jar from the builder stage
COPY --from=builder /app/build/libs/*.jar app.jar

# Run app
ENTRYPOINT ["java", "-jar", "app.jar"]
