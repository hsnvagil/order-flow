FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY order-contracts/pom.xml order-contracts/
COPY order-infrastructure/pom.xml order-infrastructure/
COPY order-api/pom.xml order-api/
COPY order-outbox-worker/pom.xml order-outbox-worker/
COPY order-notification-worker/pom.xml order-notification-worker/
COPY order-contracts/src order-contracts/src
COPY order-infrastructure/src order-infrastructure/src
COPY order-api/src order-api/src
RUN mvn -pl order-api -am clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine AS final
WORKDIR /app
EXPOSE 8080
COPY --from=build /app/order-api/target/order-api-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]

