# syntax=docker/dockerfile:1

# =========================
# Frontend Build Stage
# =========================
# frontend/의 Vite 빌드 결과는 ../src/main/resources/static/dist로 출력되고,
# public 파일은 ../src/main/resources/static/public을 참조한다 (frontend/vite.config.js).
# 그래서 작업 폴더를 /build/frontend로 두고 같은 상대 구조를 만든다.
# 빌드 결과(JS)는 CPU와 무관하므로 빌드 장비의 플랫폼($BUILDPLATFORM)에서 돌린다. arm64 이미지를 만들 때 에뮬레이션으로 느려지지 않게 하기 위해서다.
FROM --platform=$BUILDPLATFORM node:24.13.0-alpine AS frontend

WORKDIR /build/frontend

# 의존성 설치 (package*.json이 바뀔 때만 다시 실행)
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

COPY frontend/ ./
COPY src/main/resources/static/public /build/src/main/resources/static/public

RUN npm run build


# =========================
# Build Stage
# =========================
# JAR도 CPU와 무관하므로 빌드 장비의 플랫폼에서 만든다. 실행 단계만 대상 플랫폼(amd64, arm64) 이미지를 쓴다
FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./

RUN chmod +x mvnw

# Maven dependency 다운로드
RUN ./mvnw dependency:go-offline

# 실제 소스 코드 복사
COPY src src

# 프론트엔드 빌드 결과물 복사 (dist는 git에 커밋하지 않는다)
COPY --from=frontend /build/src/main/resources/static/dist src/main/resources/static/dist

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