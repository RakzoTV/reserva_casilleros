# 1) Compila el jar
FROM maven:3.9-eclipse-temurin-24-alpine AS compilacion
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Las pruebas no corren aquí porque necesitan PostgreSQL. La caché evita descargar las dependencias cada vez
RUN --mount=type=cache,target=/root/.m2 mvn -B package -Dmaven.test.skip=true

# 2) Imagen final: solo Java y el jar
FROM eclipse-temurin:24-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=compilacion /app/target/*.jar app.jar
USER app
# Sin la zona horaria, las fechas de auditoría saldrían en UTC
ENV JAVA_TOOL_OPTIONS="-Duser.timezone=America/La_Paz -XX:MaxRAMPercentage=75"
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
