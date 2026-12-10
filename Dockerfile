# ==============================================================================
# Stage 1: Build (Maven + JDK 21)
# ==============================================================================
FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

# Copia apenas o pom.xml primeiro para aproveitar o cache de camadas do Docker
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copia o código-fonte e gera o executável Spring Boot (.jar)
COPY src ./src
RUN mvn clean package -DskipTests -B

# ==============================================================================
# Stage 2: Runtime (JRE 21 Alpine enxuto + usuário non-root)
# ==============================================================================
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Cria usuário e grupo non-root para segurança do container
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copia apenas o artefato final gerado no Stage 1
COPY --from=build /app/target/lecturesync-api-*.jar app.jar
RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8080

# Flags otimizadas para container de 512 MB RAM (Render Free Tier)
ENTRYPOINT ["java", \
  "-XX:+UseSerialGC", \
  "-XX:MaxRAMPercentage=65.0", \
  "-XX:MaxMetaspaceSize=128m", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]