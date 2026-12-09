FROM gradle:8.13-jdk17 AS build
WORKDIR /workspace
COPY . .
RUN ./gradlew :server:installDist --no-daemon

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /workspace/server/build/install/server /app
ENV SERVER_HOST=0.0.0.0
ENV PORT=8080
ENV DB_URL=jdbc:sqlite:/data/receptariy_server.db
RUN mkdir -p /data
EXPOSE 8080
ENTRYPOINT ["/app/bin/server"]
