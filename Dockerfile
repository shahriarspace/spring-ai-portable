FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml lombok.config ./
RUN --mount=type=secret,id=maven_settings,target=/root/.m2/settings.xml,required=false \
    --mount=type=cache,target=/root/.m2/repository \
    ./mvnw -B -q dependency:go-offline
COPY src/ src/
RUN --mount=type=secret,id=maven_settings,target=/root/.m2/settings.xml,required=false \
    --mount=type=cache,target=/root/.m2/repository \
    ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre
RUN groupadd --system --gid 10001 app && useradd --system --gid app --uid 10001 app
WORKDIR /app
COPY --from=build --chown=app:app /workspace/target/spring-ai-portable-0.1.0-SNAPSHOT.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
