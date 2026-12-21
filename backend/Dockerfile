# Imagen del backend de Anteverto para publicarlo (Render).
# Probar en el PC:  docker build -t anteverto-backend backend

# ---------- Etapa 1: compilar ----------
FROM eclipse-temurin:24-jdk-noble AS compilacion
WORKDIR /fuente

# Primero solo lo necesario para bajar las dependencias (así Docker las guarda en caché)
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline

# Después el código. Las pruebas ya corren en GitHub Actions (y necesitan Docker), aquí no.
COPY src src
RUN ./mvnw -B -ntp -DskipTests package && cp target/*.jar app.jar

# ---------- Etapa 2: ejecutar ----------
# Seguridad: solo el JRE (sin compilador ni Maven) y sin el código fuente
FROM eclipse-temurin:24-jre-noble

# Seguridad: el servidor NO corre como administrador (root)
RUN useradd --system --uid 10001 --no-create-home anteverto

WORKDIR /app
COPY --from=compilacion /fuente/app.jar app.jar
USER 10001

# Render indica el puerto con la variable PORT (application.properties la lee)
EXPOSE 8080

# Memoria: el plan gratis tiene 512 MB. Java usa como máximo el 75 % y un recolector liviano.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k"

ENTRYPOINT ["java", "-jar", "/app/app.jar"]