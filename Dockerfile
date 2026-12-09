FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -Dmaven.test.skip=true package

FROM tomcat:9.0-jdk17-temurin
COPY --from=build /app/target/resume-assistant.war /usr/local/tomcat/webapps/resume-assistant.war
