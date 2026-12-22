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
COPY order-outbox-worker/src order-outbox-worker/src
RUN mvn -pl order-outbox-worker -am clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine AS final
WORKDIR /app
COPY --from=build /app/order-outbox-worker/target/order-outbox-worker-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]

