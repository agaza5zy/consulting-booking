FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /app
ENV MAVEN_OPTS="-Xmx384m"
COPY pom.xml ./
COPY src ./src
RUN mvn -B -DskipTests package
FROM eclipse-temurin:17-jre-jammy
RUN groupadd --system consulting && useradd --system --gid consulting consulting && mkdir -p /data/uploads /app && chown -R consulting:consulting /data /app
WORKDIR /app
COPY --from=build /app/target/consulting-1.0.0.jar app.jar
USER consulting
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
