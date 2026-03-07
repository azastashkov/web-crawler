FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY build.gradle settings.gradle gradlew ./
COPY gradle ./gradle
COPY link-extractor ./link-extractor
RUN chmod +x gradlew && ./gradlew :link-extractor:bootJar --no-daemon --no-watch-fs -x test

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/link-extractor/build/libs/*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
