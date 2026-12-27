# Imagen runtime-only: el JAR se construye una sola vez fuera de Docker.
# En CI se ejecuta `mvn -B verify` en el job de verificación y se descarga su artefacto;
# en local: `mvn -DskipTests package` antes de `docker build`.
FROM eclipse-temurin:25-jre-alpine

RUN apk add --no-cache curl \
    && addgroup -S appgroup \
    && adduser -S appuser -G appgroup

WORKDIR /app

COPY --chown=appuser:appgroup target/um.haberes.report-service.jar ./um.haberes.report-service.jar
COPY --chown=appuser:appgroup marca_um.png firma.png firma_new.png ./

USER appuser

ENTRYPOINT ["java", "-jar", "um.haberes.report-service.jar"]
