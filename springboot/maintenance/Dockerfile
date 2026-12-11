FROM eclipse-temurin:26-jdk-noble AS builder
WORKDIR /workspace
COPY gradlew build.gradle settings.gradle ./
COPY gradle/ gradle/
COPY src/ src/
RUN chmod +x gradlew && ./gradlew --no-daemon --max-workers=1 bootJar -x test
RUN mkdir -p /out && find build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*-plain.jar' -exec cp {} /out/app.jar \; && test -s /out/app.jar
FROM eclipse-temurin:26-jre-noble
WORKDIR /app
COPY --from=builder /out/app.jar app.jar
USER 10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
