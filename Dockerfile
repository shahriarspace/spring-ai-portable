FROM eclipse-temurin:21-jre

RUN groupadd --system app && useradd --system --gid app --uid 10001 app

WORKDIR /app
COPY --chown=app:app target/spring-ai-portable-*.jar app.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
