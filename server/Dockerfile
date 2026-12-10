# Збірка серверного модуля :server без Android SDK.
# Gradle Wrapper 9.6.0 і gradle-daemon-jvm.properties вимагають JDK 25.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

COPY gradlew gradlew.bat settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
COPY server ./server

RUN chmod +x gradlew \
 && ./gradlew :server:installDist -PserverOnly=true --no-daemon

# Рантайм сервера: цільова версія Java у server/build.gradle.kts — 17.
FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build --chown=app:app /workspace/server/build/install/server /app
RUN mkdir -p /data && chown app:app /data

ENV SERVER_HOST=0.0.0.0 \
    PORT=8080 \
    DB_URL=jdbc:sqlite:/data/receptariy_server.db

USER app
EXPOSE 8080
ENTRYPOINT ["/app/bin/server"]
