
# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /app

COPY pom.xml .
RUN mvn -q -B dependency:go-offline

COPY src ./src
RUN mvn -q -B -DskipTests package

# ---- Run stage ----
FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8086

# Use Render's assigned port, with 8086 as the local fallback.
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8086} -jar app.jar"]
