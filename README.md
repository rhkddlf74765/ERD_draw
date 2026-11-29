# ERD_draw

한 줄씩 입력하는 DSL로 ER 다이어그램을 그리고, 관계형 모델과 SQL(PostgreSQL)까지 자동으로 만드는 웹 서비스입니다.

- 서비스 주소: (배포 후 추가)

```
Entity Student                 ─┐
sid INT PK                      │   ER 다이어그램 (Chen 표기)
Entity Course                   ├─▶ 관계형 모델 다이어그램
cid INT PK                      │   CREATE TABLE ... (PostgreSQL)
Relation Enroll [Student MANY TOTAL] -- [Course MANY PARTIAL]
```

## 주요 기능

- **DSL 한 줄 입력 → ER 다이어그램**: 줄을 입력·수정·삭제할 때마다 해당 요소만 다이어그램에 반영합니다.
- **관계형 모델 변환**: 엔티티·관계·속성을 테이블, PK, FK, 연결 테이블로 바꿉니다. 1:1, 1:N, M:N, N항 관계, 재귀 관계, 복합·다중값 속성을 지원합니다.
- **SQL 생성**: 관계형 모델에서 PostgreSQL `CREATE TABLE`과 제약조건을 만듭니다. 스키마가 바뀌면 관계형 모델을 다시 만든 뒤 생성합니다.
- **문법 오류 안내**: `[3번째 줄] 'MANYY': 카디널리티는 ONE 또는 MANY여야 합니다`처럼 줄 번호와 문제 단어를 알려 줍니다.
- **작업 공간**: 사용자마다 여러 작업 공간을 만들고 전환합니다.

## DSL 문법 요약

키워드와 타입 이름은 대소문자까지 정확히 씁니다. 속성은 바로 앞의 엔티티(또는 관계) 줄에 속합니다.

| 종류 | 문법 | 예 |
|---|---|---|
| 엔티티 | `Entity 이름` | `Entity Member` |
| 속성 | `이름 타입 [제약조건...]` | `email VARCHAR UNIQUE NOT NULL` |
| 다중값 속성 | 타입 뒤에 `[]` | `tags VARCHAR[]` |
| 복합 속성 | `COMPOSITE 이름`, 하위는 `부모.하위 타입` | `COMPOSITE Address` / `Address.city VARCHAR` |
| 제약조건 | `PK`, `UNIQUE`, `NOT NULL`, `DEFAULT 값` | `age INT NOT NULL DEFAULT 18` |
| 관계 | `Relation 이름 [엔티티 카디널리티 참여] -- [...]` | `Relation Order [Member MANY TOTAL] -- [Product MANY PARTIAL]` |
| N항 관계 | 참여를 `--`로 3개 이상 | `Relation Teach [Student MANY TOTAL] -- [Course MANY PARTIAL] -- [Professor ONE PARTIAL]` |

- 타입: `INT`, `BIGINT`, `FLOAT`, `DOUBLE`, `VARCHAR`, `BOOLEAN`, `DATE`, `TIME`, `DATETIME`, `TIMESTAMP`, `TIMEZONE`
- 카디널리티: `ONE`, `MANY` / 참여 방식: `TOTAL`(전체), `PARTIAL`(부분)
- 문자열은 작은따옴표로 감쌉니다: `nick VARCHAR DEFAULT 'guest'`
- N항 관계의 연결 테이블 PK는 Chen 표기 카디널리티로 정합니다. 위 `Teach`의 PK는 (Student, Course)이고, 교수는 그 조합마다 한 명입니다.

## 아키텍처

```
브라우저 (React 19, Vite)
   │  HTTPS, 쿠키(Access·Refresh 토큰), CSRF 토큰
   ▼
nginx ── TLS(Let's Encrypt, certbot이 갱신), HTTP → HTTPS, HSTS
   ▼
Spring Boot 3.5 (Java 21)
   ├ parser            DSL 한 줄 → 토큰 → 파싱 결과, 오류 ID별 메시지(parser.error)
   ├ ERDEngine         파싱 결과로 스키마 요소(엔티티·속성·관계) 생성·수정·삭제와 연쇄 처리
   ├ diagram           ER 다이어그램 그래프(노드·엣지)와 배치
   ├ relationalModel   스키마 → 테이블·컬럼·키 변환, 스키마 버전으로 최신 여부 판단
   ├ sql               관계형 모델 → 방언별 SQL (PostgreSQL)
   └ auth              JWT Access(15분) + Redis Refresh 세션(회전·재사용 감지), 로그인 시도 제한, CSRF·CSP, 보안 이벤트 로그
   │
   ├ PostgreSQL 18    스키마·다이어그램·관계형 모델
   └ Redis 8.2        Refresh 세션, 로그인 실패 횟수
```

## 기술 스택

| 영역 | 사용 |
|---|---|
| 백엔드 | Java 21, Spring Boot 3.5.9, Spring Security, Spring Data JPA (Hibernate 6) |
| 데이터 | PostgreSQL 18, Redis 8.2 |
| 프론트엔드 | React 19, Vite 7, Vitest 4 |
| 테스트 | JUnit 5, Testcontainers(PostgreSQL·Redis), 운영 이미지 스모크 테스트 |
| CI/CD | GitHub Actions(`ci-unit`, `ci-integration`, `ci-docker`, `release-image`), GHCR |
| 운영 | Docker Compose, nginx, certbot(Let's Encrypt) |

## 로컬 실행

필요한 것: JDK 21, Node 24, Docker

```bash
# 1. 환경변수: .env.example을 복사해 값을 채운다 (비밀값은 openssl rand로 만든다)
cp .env.example .env

# 2. DB와 Redis (127.0.0.1:5433, 6380)
docker compose --env-file .env -f deploy/compose.yaml -f deploy/compose.dev.yaml up -d

# 3. 프론트엔드 빌드 (결과는 src/main/resources/static/dist)
cd frontend && npm ci && npm run build && cd ..

# 4. 서버 (DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET_BASE64, ADMIN_PASSWORD, REDIS_PASSWORD 필요)
bash ./mvnw spring-boot:run
```

운영과 같은 구성(이미지 빌드 + 앱·DB·Redis)으로 띄우려면:

```bash
docker compose --env-file .env -f deploy/compose.yaml -f deploy/compose.prod.yaml up --build -d
BASE_URL=http://127.0.0.1:8080 node scripts/smoke-test.mjs   # 회원가입부터 SQL 생성까지 확인
```

테스트: `bash ./mvnw clean package`(통합 테스트에 Docker 필요), `cd frontend && npm test`

## 배포

CI가 `main`에서 운영 이미지를 한 번 빌드해 스모크 테스트를 통과한 것만 GHCR에 `latest`로 올리고, 서버는 nginx 뒤에서 그 이미지를 실행합니다. 절차(처음 배포, 업데이트, 롤백, 백업)는 [docs/DEPLOY.md](docs/DEPLOY.md)에 있습니다.

## 성능

운영 이미지와 `pg_stat_statements`(`deploy/compose.perf.yaml`), 측정 스크립트(`scripts/perf/line-input.mjs`)로 200·800줄을 한 줄씩 입력하며 쟀습니다. 로컬 WSL Docker에서 잰 상대 비교입니다.

| 작업 | 200줄 | 800줄 |
|---|---|---|
| 줄 입력 (구간 중앙값) | 약 20ms, 줄당 SQL 33개 | 약 20ms, 33개 (줄 수와 무관) |
| 스키마 변경 후 관계 모델·SQL 첫 요청 (관계형 모델 재생성) | 848ms | 1,770ms (줄 수에 따라 증가) |

- 줄 수에 따라 느려지는 유일한 구간인 재생성을 JFR로 프로파일링했습니다. 시간의 절반이 외부 테이블 조회 직전의 Hibernate 자동 flush(영속성 컨텍스트 전체 검사)였습니다.
- 그 조회 하나에 `FlushMode.COMMIT`을 적용해 **800줄 재생성이 약 2.07초 → 1.51초(약 27%)** 줄었습니다. 개선 전후 이미지를 번갈아 4회씩 잰 중앙값이고, 생성되는 SQL은 전후가 같습니다.
- 남은 비용은 행마다의 INSERT입니다. ID 생성 방식(IDENTITY) 때문에 일괄 INSERT가 꺼져 있어, 시퀀스 ID 전환이 다음 후보입니다.

## 알려진 한계

- **스키마 마이그레이션 도구가 없습니다.** DB 테이블은 Hibernate `ddl-auto=update`로 관리합니다. 부족한 테이블·컬럼만 추가하고 이름 변경·타입 변경·삭제는 반영하지 않으며 변경 이력이 남지 않습니다. 그래서 배포 후 엔티티를 바꿀 때는 백업 후 진행하고, 운영에서 `docker compose down -v`를 쓰지 않습니다. 다음 단계는 Flyway(직접 작성한 DDL + `validate`)입니다.
- **SQL 방언은 PostgreSQL만 지원합니다.**
- **입력은 한 줄씩입니다.** 여러 줄을 붙여 넣어 한 번에 반영하는 일괄 입력은 아직 없습니다.
- **오류 로그 시스템이 없습니다.** 보안 이벤트와 문법 오류 ID는 서버 로그에 한 줄씩 남지만, 요청 ID로 묶거나 파일로 모아 분석하는 구조는 다음 단계입니다.
- **일부 문법 오류 메시지는 아직 영어입니다.** 자주 나는 14개를 먼저 한국어 안내로 바꿨습니다.
