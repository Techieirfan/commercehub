FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY src src
RUN mvn -B -DskipTests package
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd --system commercehub && useradd --system --gid commercehub commercehub
COPY --from=build /src/target/commercehub-0.1.0-SNAPSHOT.jar app.jar
USER commercehub
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
