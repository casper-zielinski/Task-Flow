FROM eclipse-temurin:21-jdk-noble AS build
WORKDIR /build

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src src
# tests, Checkstyle and coverage run in the CI pipeline, the image only needs the JAR
RUN ./mvnw -B -DskipTests -Dcheckstyle.skip -Djacoco.skip package

FROM eclipse-temurin:21-jre-noble
WORKDIR /app

COPY --from=build /build/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
