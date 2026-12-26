# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
# Compile and package inside Docker; the host Maven/JDK are not used.
RUN --mount=type=cache,id=microservices-study-maven,target=/root/.m2,sharing=locked \
    mvn -B -ntp clean package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/target/product-service-0.0.1-SNAPSHOT.jar /app/app.jar
USER 10001:10001
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
