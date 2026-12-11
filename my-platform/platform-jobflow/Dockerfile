FROM eclipse-temurin:21-jre
WORKDIR /app
COPY build/libs/platform-jobflow.jar app.jar
EXPOSE 10520
ENTRYPOINT ["java", "-jar", "app.jar"]
