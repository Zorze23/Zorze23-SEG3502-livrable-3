# Backend CAR-HMS (Kotlin, Spring Boot) : compilation avec Gradle, exécution sur un JRE 21.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar -x test

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 carhms
COPY --from=build /workspace/build/libs/car-hms.jar app.jar
USER carhms
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
