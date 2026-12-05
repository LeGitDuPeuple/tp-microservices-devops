# Image du microservice catalogue-service
# Prerequis : le JAR doit etre construit avant (mvn clean package -> target/catalogue-service.jar)

# Image Java : JRE 21 uniquement (pas de JDK, image plus legere)
FROM eclipse-temurin:21-jre

# curl sert au healthcheck Docker Compose (appel de /actuator/health)
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# Bonne pratique : ne pas executer l'application en root
RUN useradd --system --create-home spring
USER spring

WORKDIR /app

# Copie du JAR
COPY target/catalogue-service.jar app.jar

# Port d'ecoute du service
EXPOSE 8081

# Memoire limitee : 6 JVM + 3 PostgreSQL tournent sur la meme machine
ENV JAVA_OPTS="-Xms128m -Xmx384m"

# Commande de lancement
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
