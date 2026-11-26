# Один fat jar на три сервиса. Главный класс выбирается в docker-compose через -Dloader.main.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S app && adduser -S -G app app
WORKDIR /app
COPY --from=build /build/target/coursetracker-1.0.0.jar /app/app.jar
RUN chown -R app:app /app
USER app
EXPOSE 8080 8081 8082
# Переопределяется в compose: -Dloader.main=...GatewayApplication / CatalogApplication / ProviderApplication
ENTRYPOINT ["java", "-Dloader.main=com.example.coursetracker.gateway.GatewayApplication", "-cp", "/app/app.jar", "org.springframework.boot.loader.launch.PropertiesLauncher"]
