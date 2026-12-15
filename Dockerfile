# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY .mvn/ .mvn/
COPY --chmod=755 mvnw .
COPY pom.xml .
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/obrigacoes.jar ./obrigacoes.jar
RUN install -d -o 10001 -g 10001 /app/anexos
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/obrigacoes.jar"]
