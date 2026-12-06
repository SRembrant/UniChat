# Se construye con la RAIZ del proyecto como contexto (ver docker-compose.yml):
#   docker build -f workertelegram/Dockerfile .
# ---------- Etapa 1: compilacion ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY workertelegram/pom.xml .
RUN mvn -q dependency:go-offline
COPY workertelegram/src ./src
RUN mvn -q -DskipTests package

# ---------- Etapa 2: ejecucion ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/workertelegram-0.0.1-SNAPSHOT.jar app.jar
# TELEGRAM_TOKEN y TELEGRAM_CHAT_ID se pasan al ejecutar (nunca dentro de la imagen)
ENV RABBITMQ_HOST=rabbitmq
ENTRYPOINT ["java", "-jar", "app.jar"]
