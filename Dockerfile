# Imagen base liviana de Java 21
FROM eclipse-temurin:21-jre-alpine

# Directorio de trabajo
WORKDIR /app

# Copiar el JAR construido al contenedor
COPY build/libs/*.jar /app/

RUN rm -f *-plain.jar \
 && mv *.jar app.jar

# Comando para ejecutar el JAR
ENTRYPOINT ["java", "-jar", "app.jar"]
