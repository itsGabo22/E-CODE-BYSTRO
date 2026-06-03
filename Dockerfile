FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml ./
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S bystro && adduser -S bystro -G bystro
COPY --from=builder /app/target/*.jar /app/ecode-bystro-backend.jar
RUN chown bystro:bystro /app/ecode-bystro-backend.jar
USER bystro
EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/ecode-bystro-backend.jar"]
