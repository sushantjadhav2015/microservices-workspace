FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY . .
ARG SERVICE
RUN mvn -B -ntp -pl ${SERVICE} -am verify

FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
ARG SERVICE
COPY --from=build --chown=app:app /build/${SERVICE}/target/*.jar app.jar
USER app
ENV SERVER_PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=6 CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]