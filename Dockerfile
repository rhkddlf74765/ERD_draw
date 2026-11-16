# syntax=docker/dockerfile:1

# =========================
# Build Stage
# =========================
FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./

RUN chmod +x mvnw

# Maven dependency 다운로드
RUN ./mvnw dependency:go-offline

# 실제 소스 코드 복사
COPY src src

# Spring Boot JAR 생성
RUN ./mvnw clean package -DskipTests \
    && find target \
       -maxdepth 1 \
       -type f \
       -name "*.jar" \
       ! -name "*.original" \
       -exec cp {} app.jar \;


# =========================
# Runtime Stage
# =========================
FROM eclipse-temurin:21-jre-jammy AS runtime

WORKDIR /app

# root가 아닌 애플리케이션 사용자 생성
RUN groupadd --system spring \
    && useradd --system --gid spring spring

COPY --from=build \
     --chown=spring:spring \
     /workspace/app.jar \
     /app/app.jar

USER spring:spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]