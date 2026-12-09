FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY . .
RUN mvn -B -ntp -DskipTests package
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd --system officehours && useradd --system --gid officehours officehours
COPY --from=build --chown=officehours:officehours /workspace/web/target/officehours-v2.jar app.jar
USER officehours
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
