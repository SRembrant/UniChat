# Se construye con la RAIZ del proyecto como contexto (ver docker-compose.yml):
#   docker build -f servidorchat/Dockerfile .
# ---------- Etapa 1: compilacion ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Descarga dependencias primero (se cachea mientras pom.xml no cambie)
COPY servidorchat/pom.xml .
RUN mvn -q dependency:go-offline
COPY servidorchat/src ./src
RUN mvn -q -DskipTests package

# ---------- Etapa 2: ejecucion ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/servidorchat-0.0.1-SNAPSHOT.jar app.jar
# Valores por defecto; se pueden sobrescribir con -e o en docker-compose
ENV PORT=5000 \
    REDIS_HOST=redis \
    REDIS_PORT=6379
EXPOSE 5000
ENTRYPOINT ["java", "-jar", "app.jar"]
