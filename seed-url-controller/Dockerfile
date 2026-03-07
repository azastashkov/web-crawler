FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY build.gradle settings.gradle gradlew ./
COPY gradle ./gradle
COPY seed-url-controller ./seed-url-controller
RUN chmod +x gradlew && ./gradlew :seed-url-controller:bootJar --no-daemon --no-watch-fs -x test

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/seed-url-controller/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
