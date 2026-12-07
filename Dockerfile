# ---------- Etapa 1: compilar ----------
# Use a mesma versão do <java.version> do pom.xml
ARG JAVA_VERSION=21
FROM eclipse-temurin:${JAVA_VERSION}-jdk AS build
WORKDIR /app

# Copia primeiro só o necessário para baixar dependências (aproveita cache do Docker)
COPY .mvn .mvn
COPY mvnw pom.xml ./
# Remove CRLF (arquivos criados no Windows) e garante permissão de execução
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN ./mvnw -B dependency:go-offline

# Copia o código e gera o .jar
COPY src src
RUN ./mvnw -B clean package -DskipTests

# ---------- Etapa 2: executar ----------
FROM eclipse-temurin:${JAVA_VERSION}-jre
WORKDIR /app

# Roda sem privilégios de root
RUN useradd --system --create-home appuser
USER appuser

COPY --from=build /app/target/*.jar app.jar

# Limites de memória para caber nos 512 MB do plano gratuito do Render
ENV JAVA_OPTS="-Xmx400m -Xss256k -XX:+UseContainerSupport"

EXPOSE 8080
# O Render define a variável PORT; o Spring a lê via server.port=${PORT:8080}
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]