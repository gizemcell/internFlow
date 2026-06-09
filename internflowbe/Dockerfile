# 1. Aşama: Build (Derleme) Aşaması
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Testleri atlayarak projeyi derle ve .jar dosyasını oluştur
RUN mvn clean package -DskipTests

# 2. Aşama: Çalıştırma Aşaması (Sadece JRE kullanarak boyutu küçültüyoruz)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# Build aşamasında oluşan jar dosyasını kopyala
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]