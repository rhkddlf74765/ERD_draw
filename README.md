# ERD_draw

한 줄씩 입력하는 DSL로 ER 다이어그램을 그리고, 관계형 모델과 SQL(PostgreSQL)까지 자동으로 만드는 웹 서비스입니다.

- 서비스: https://erd-draw.com
- 개발 기간: 2026년 (1인 개발)

![ERD_draw 에디터 화면](docs/images/erd-draw-domain.png)

*ERD_draw의 핵심 도메인을 ERD_draw로 그린 화면입니다. 왼쪽에 DSL을 입력하면 오른쪽에 ER 다이어그램과 관계형 모델이 그려집니다.*

```txt
Entity Student                 ─┐
sid INT PK                      │   ER 다이어그램 (Chen 표기)
Entity Course                   ├─▶ 관계형 모델 다이어그램
cid INT PK                      │   CREATE TABLE ... (PostgreSQL)
Relation Enroll [Student MANY TOTAL] -- [Course MANY PARTIAL]
```

## 주요 기능

- **DSL 한 줄 입력 → ER 다이어그램**: 줄을 입력·수정·삭제할 때마다 해당 요소만 다이어그램에 반영합니다.
- **관계형 모델 변환**: 엔티티·관계·속성을 테이블, PK, FK, 연결 테이블로 바꿉니다. 1:1, 1:N, M:N, N항 관계, 재귀 관계, 복합·다중값 속성을 지원합니다.
- **SQL 생성**: 관계형 모델에서 PostgreSQL `CREATE TABLE`과 제약조건을 만듭니다.
- **문법 오류 안내**: `[3번째 줄] 'MANYY': 카디널리티는 ONE 또는 MANY여야 합니다`처럼 줄 번호와 문제 단어를 알려 줍니다.
- **작업 공간과 계정**: 사용자마다 여러 작업 공간을 만들고 전환합니다. 기기별 로그인·로그아웃을 지원합니다.

## 기술 스택

| 영역 | 사용 |
|---|---|
| 백엔드 | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA (Hibernate 6), Flyway |
| 데이터 | PostgreSQL 18, Redis 8.2 |
| 프론트엔드 | React 19, Vite 7 |
| 테스트 | JUnit 5, Testcontainers(PostgreSQL·Redis), Vitest, 운영 이미지 스모크 테스트 |
| CI/CD | GitHub Actions, GHCR |
| 운영 | Docker Compose, nginx, Let's Encrypt(certbot) |

## 아키텍처

### 시스템 구성

```mermaid
flowchart LR
    browser["브라우저<br/>React 19 · Vite"]
    nginx["nginx<br/>TLS(Let's Encrypt) · HSTS"]
    subgraph app["Spring Boot 3.5 · Java 21"]
        auth["Auth<br/>JWT · CSRF · 로그인 제한"]
        svc["Application Service<br/>트랜잭션 · 순서 조율"]
        parser["Parser<br/>DSL 한 줄 → 파싱 결과"]
        engine["ERD Engine<br/>엔티티 · 속성 · 관계<br/>생성 · 수정 · 삭제 · 연쇄 처리"]
        erd["ER Diagram<br/>노드 · 엣지 그래프"]
        rel["Relational Model<br/>EtoRTransformer<br/>스키마 버전으로 재생성 판단"]
        reld["Relational Diagram"]
        sql["SQL Engine<br/>방언별 렌더링"]

        auth --> svc
        svc -->|"줄 입력"| parser --> engine
        engine -->|"바뀐 요소"| erd
        svc -->|"관계 모델 · SQL 요청"| rel
        engine -.->|"스키마 버전"| rel
        rel --> reld
        rel --> sql
    end
    redis[("Redis 8.2<br/>Refresh 세션 · 로그인 실패 횟수")]
    pg[("PostgreSQL 18<br/>Flyway로 스키마 관리")]

    browser -->|"HTTPS"| nginx --> auth
    auth --> redis
    engine --> pg
    erd --> pg
    rel --> pg
```

### 요청 흐름

엔진은 두 흐름으로 나뉩니다. 줄을 입력할 때는 ER 모델과 ER 다이어그램만 바꾸고 스키마 버전을 올립니다. 관계형 모델은 관계 모델이나 SQL을 요청할 때 그 버전이 바뀌었으면 다시 만듭니다. 그래서 줄 입력은 작업 공간 크기와 관계없이 빠르고, 비용이 큰 변환은 필요할 때 한 번만 합니다.

**줄 입력** (요청 1번 = 트랜잭션 1번)

```mermaid
sequenceDiagram
    autonumber
    participant B as 브라우저
    participant O as SchemaCommandOrchestrator
    participant P as Parser
    participant E as ERD Engine
    participant D as ER Diagram
    participant DB as PostgreSQL

    B->>O: 줄 입력 (POST /lines)
    Note over O,DB: 트랜잭션 하나
    O->>P: 파싱 (Lexer → SingleLineParser)
    P-->>O: 파싱 결과 (문법 오류면 오류 ID와 400)
    O->>E: 생성 · 수정 · 삭제 명령 (SchemaCommandFactory)
    E->>E: 타입별 핸들러 · 이름 중복 검사<br/>삭제 · 교체면 딸린 요소 수집
    E->>DB: 스키마 요소 저장
    E-->>O: 변경 결과
    O->>DB: 줄 저장 · 줄과 스키마 요소 연결
    O->>D: 변경 반영 (바뀐 노드 · 엣지만)
    D->>DB: 노드 · 엣지 저장
    O->>DB: 스키마 버전 증가
    O-->>B: 줄 결과 + ER 다이어그램 변경분
```

**관계 모델 · SQL 요청**

```mermaid
sequenceDiagram
    autonumber
    participant B as 브라우저
    participant S as SQL · 관계 모델 다이어그램 서비스
    participant F as FreshnessService
    participant T as EtoRTransformer
    participant G as SQL Engine
    participant DB as PostgreSQL

    B->>S: SQL 생성 또는 관계 모델 다이어그램 요청
    S->>F: 관계형 모델이 최신인지 확인
    F->>DB: 스키마 버전과 관계형 모델 버전 비교
    alt 스키마가 바뀌었으면 재생성
        F->>DB: 기존 관계형 모델 삭제
        loop 스키마 요소마다 (엔티티 → 관계 → 나머지)
            F->>T: 변환
            T->>T: MappingSpecifier → ContextLoader → Assembler
            T->>DB: 테이블 · 컬럼 · PK · FK 저장
        end
        F->>DB: 관계형 모델 버전 갱신
    end
    alt SQL 요청
        S->>DB: 관계형 모델 조회
        S->>G: 작업 공간 방언으로 생성
        G-->>S: CREATE TABLE ...
    else 관계 모델 다이어그램 요청
        S->>DB: 관계형 모델 조회 · 다이어그램 저장
    end
    S-->>B: 응답
```

## 문제 해결

### 1. 데이터가 쌓일수록 느려지는 관계형 모델 재생성: 5.7초 → 0.46초 (-92%)

**문제**

- 스키마를 바꾼 뒤 관계형 모델이나 SQL을 처음 요청하면, 관계형 모델을 지우고 다시 만듭니다. 줄 수에 따라 느려지는 유일한 구간이었습니다.
- 800줄 작업 공간에서 1.4초가 걸렸고, 다른 사용자의 데이터가 쌓이면 더 느려져 100명분(테이블 약 2만 개)에서는 5.7초가 걸렸습니다.

**원인 찾기: 가설을 측정으로 판정**

| 가설 | 확인 방법 | 결과 |
|---|---|---|
| DB가 병목이다 | 요청 시간 중 DB 실행 시간 비중 (`pg_stat_statements`) | 데이터가 없을 때 13~21%. **기각** |
| 애플리케이션 쪽이 병목이다 | JFR 프로파일링 | 시간의 55%가 조회 직전 Hibernate 자동 flush(영속성 컨텍스트 전체 검사). **채택** |
| 데이터가 쌓이면 DB가 병목이 된다 | 다른 사용자 0/10/30/100명분으로 같은 측정 | 0→100명에서 DB 비중 30%→87%. **채택** |
| 삭제의 외래 키 검사가 느리다 | `EXPLAIN ANALYZE` | 외래 키 검사 트리거가 자식 테이블을 전체 스캔. 외래 키 32개 중 18개에 인덱스 없음. **채택** |

PostgreSQL은 참조하는 쪽 외래 키 컬럼에 인덱스를 자동으로 만들지 않습니다. 그래서 데이터가 쌓일수록 삭제가 비례해서 느려졌습니다.

**해결**

1. 자동 flush가 필요 없는 조회 하나에 `FlushMode.COMMIT`을 적용했습니다. 생성되는 SQL은 전후가 같습니다.
2. 스키마를 Hibernate 자동 생성에서 Flyway로 옮긴 뒤, 외래 키 18개와 조회 조건 3개에 인덱스를 추가했습니다. 모든 외래 키에 인덱스가 있는지 검사하는 통합 테스트를 두어, 새 외래 키가 인덱스 없이 추가되면 CI가 실패합니다.
3. 지연 로딩을 최대 100개씩 묶어 조회(batch fetch)해 요청당 SQL을 4,016개에서 3,028개로 줄였습니다.

**결과** (800줄 작업 공간 재생성, 중앙값)

| 다른 사용자 데이터 | 개선 전 | 개선 후 | 변화 |
|---|---|---|---|
| 없음 | 1,360ms | 511ms | -62% |
| 30명분 | 2,537ms | 412ms | -84% |
| 100명분 | 5,662ms | 456ms | **-92% (12.4배)** |

- 개선 후에는 데이터 양과 관계없이 0.4~0.5초를 유지합니다(100명분까지 측정). p95도 100명분에서 5,974ms → 579ms입니다.
- 운영 서버 사양에 맞춰 자원을 제한한 환경(CPU 2개, 앱 메모리 1.9GB, DB 512MB)에서도 100명분 6,046ms → 481ms(-92%)였습니다.
- 측정 방법: 조건마다 같은 DB 덤프를 복원하고 `VACUUM FULL ANALYZE`, 앱 컨테이너를 새로 띄운 뒤 예열 5회와 측정 30회. 개선 전후 이미지를 번갈아 재고, 중앙값 차이 ±10% 안은 "차이 없음"으로 판정했습니다. 로컬 Docker(WSL)에서 잰 상대 비교입니다.

### 2. 로그아웃 후에도 유효한 토큰과 여러 탭의 동시 재발급

**문제**

- 처음에는 24시간짜리 JWT를 쿠키에 담고, 로그아웃하면 쿠키만 지웠습니다. 토큰을 탈취당하면 로그아웃해도 최대 24시간 동안 쓸 수 있었습니다. CSRF 보호도 꺼져 있었습니다.
- 처음 시도한 사용자별 토큰 버전 방식은 버렸습니다. 오래 읽어 둔 사용자 정보를 저장하면 버전이 되돌아가 무효화한 토큰이 살아나는 문제를 재현했고, 로그아웃이 모든 기기에 적용돼 기기별 로그아웃 요구와도 맞지 않았습니다.

**해결**

- **15분 Access JWT + 기기별 Refresh 세션(Redis)**: 일반 API는 서명과 만료만 확인해 DB를 조회하지 않습니다. Refresh 토큰은 원문 대신 SHA-256 해시만 저장하고, 로그아웃하면 그 기기의 세션만 삭제합니다.
- **회전과 재사용 탐지**: 재발급할 때마다 Refresh 토큰을 바꾸고, 이미 쓴 토큰이 다시 오면 탈취로 보고 그 기기의 세션을 삭제합니다.
- **여러 탭의 동시 재발급**: 탭 여러 개가 동시에 만료를 만나 같은 토큰으로 재발급하면, 회전이 여러 번 일어나거나 정상 요청이 탈취로 오인됩니다.
  - 판정과 회전을 Redis Lua 스크립트 하나로 원자적으로 처리해, 한 요청만 회전합니다.
  - 회전 직후 10초 안에 들어온 직전 토큰은 탈취가 아니라 409로 응답하고, 화면은 다른 탭이 받은 새 쿠키로 다시 요청합니다. 같은 탭 안에서는 진행 중인 재발급 하나를 함께 기다립니다.
- **그 밖의 보호**: CSRF 토큰, 로그인 실패 제한(계정별 10분 10회, 429), Redis 장애 시 503으로 응답하고 로그인을 풀지 않음.

**결과**

- 실제 Redis에서 같은 토큰으로 32개 스레드가 동시에 재발급하는 실험을 50회 반복했고, 매회 회전은 1건, 나머지 31건은 유예 응답이었습니다.
- 같은 테스트가 실제로 경쟁 조건을 잡는지 확인하려고, Lua 스크립트를 "읽고 나서 쓰기"로 바꾼 복사본에서 테스트가 실패하는 것을 확인했습니다.
- 한 기기에서 로그아웃하면 그 기기만 막히고 다른 기기는 유지되는 것을 통합 테스트와 실제 이미지 시나리오로 확인했습니다.
- 남은 한계: 로그아웃 후 복사된 Access 토큰은 최대 15분 유효합니다. 짧은 수명과 DB 없는 인증을 맞바꾼 선택입니다.

## 품질과 운영

### 검증된 것만 배포하는 릴리스 구조

- `main`에 merge되면 운영 이미지를 **한 번만** 빌드해 GHCR에 올립니다.
- 그 이미지를 태그가 아닌 digest로 지정해 운영과 같은 설정(compose, PostgreSQL, Redis)으로 띄우고, 스모크 테스트(회원가입 → 로그인 → 작업 공간 → DSL 입력 → SQL 생성)를 통과한 경우에만 같은 digest에 배포 태그(`latest`)를 붙입니다.
- 테스트한 이미지와 배포하는 이미지가 항상 같습니다. 따로 빌드하면 베이스 이미지 갱신이나 빌드 환경 차이로 달라질 수 있기 때문입니다.
- 도입 계기: 테스트용 설정이 운영 설정을 통째로 대체하고 있어, DB 사용자 이름에 따라 속성 입력이 전부 500이 되는 버그가 테스트를 통과한 적이 있습니다. 스모크 테스트는 DB 사용자 이름을 스키마 이름과 다르게 두어 이런 문제를 잡습니다.

### CI

| 워크플로 | 하는 일 |
|---|---|
| `ci-unit` | 단위 테스트와 패키징 (PR merge 조건) |
| `ci-integration` | Testcontainers로 운영과 같은 PostgreSQL 18·Redis 8.2를 띄운 통합 테스트 (PR merge 조건) |
| `ci-docker` | 운영 이미지를 빌드해 운영 compose로 띄우고 스모크 테스트 (PR merge 조건) |
| `ci-secrets` | gitleaks로 PR의 커밋과 현재 파일에서 비밀값 검사 (PR merge 조건) |
| `release-image` | 위의 릴리스 구조 (main merge 후) |
| `deploy` | `release-image` 성공 후 사람 승인 → AWS SSM으로 서버 배포(백업·기동 확인·자동 복귀) → 운영 스모크 테스트, 실패하면 직전 이미지로 롤백 |

- merge 조건은 브랜치 보호의 필수 검사로 걸려 있고, 최신 `main`과 합친 상태로 다시 통과해야 merge됩니다. 따로 검사된 PR 두 개가 합쳐져 검사되지 않은 조합이 `main`에 들어가는 일을 막기 위해서입니다.

- 테스트: 백엔드 635개, 프론트엔드 75개. 테스트 이름은 한국어 동작 명세로 씁니다(예: "같은 토큰으로 동시에 요청하면 매번 한 요청만 회전하고 나머지는 유예 응답을 받는다").
- 스키마는 Flyway 마이그레이션으로 관리하고 Hibernate는 검사(`validate`)만 합니다. 통합 테스트도 같은 마이그레이션으로 스키마를 만들어, 엔티티와 마이그레이션이 다르면 실패합니다.
- 비밀값 커밋은 `pre-commit` hook과 `ci-secrets`가 같은 gitleaks 설정으로 두 번 막습니다. 기본 규칙이 놓치는 "설정 파일에 적은 평범한 비밀번호"도 잡도록 규칙을 더했습니다. CI는 실행마다 임의의 비밀값을 만들어 씁니다. 운영 비밀값에는 기본값이 없어 빠지면 앱이 시작하지 않습니다.
- CI 설정과 기준은 [docs/CI_POLICY.md](docs/CI_POLICY.md)에 버전으로 관리합니다.

### 배포

- 클라우드 VM 한 대에 Docker Compose로 앱·PostgreSQL·Redis·nginx를 띄웁니다. HTTPS는 Let's Encrypt이며 자동 갱신됩니다.
- 서버 반영은 승인 후 자동입니다: main merge → 이미지 검증 → 사람 승인 → 백업 → 검증된 이미지 태그로 교체 → 운영 스모크 테스트, 실패하면 직전 이미지로 되돌립니다. GitHub Actions는 AWS 키 없이 OIDC로 로그인하고, SSH 대신 배포·롤백만 할 수 있는 SSM 명령으로 서버에 접근합니다. 절차(처음 배포, 업데이트, 롤백, 백업)는 [docs/DEPLOY.md](docs/DEPLOY.md)에 있습니다.

## 개발 방식

AI(Claude Code)와 함께 개발했습니다. 설계 기준(객체 지향·Aggregate 규칙, 테스트 명세, 변경 크기)을 [CLAUDE.md](CLAUDE.md)에 먼저 정하고, 변경마다 계획을 검토·승인한 뒤 진행했습니다. 모든 코드는 직접 검토했고, 의존성과 설정 변경은 따로 승인했습니다.

## 알려진 한계(확장 예정)

- **SQL 방언은 PostgreSQL만 지원합니다.**
- **입력은 한 줄씩입니다.** 여러 줄을 붙여 넣어 한 번에 반영하는 일괄 입력은 아직 없습니다.
- **재생성은 전체를 지우고 다시 만듭니다.** ID 생성 방식(IDENTITY) 때문에 일괄 INSERT를 쓸 수 없어, 요청마다 약 2,400개의 INSERT가 남습니다. 시퀀스 ID 전환이 다음 후보입니다.
- **자동 배포는 아직 없습니다.** 검증된 이미지를 서버에 반영하는 것은 직접 합니다.
- **오류 로그 시스템이 없습니다.** 보안 이벤트와 문법 오류 ID는 로그에 남지만, 요청 단위로 묶어 분석하는 구조는 다음 단계입니다.
- **일부 문법 오류 메시지는 아직 영어입니다.** 자주 나는 14개를 먼저 한국어 안내로 바꿨습니다.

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

## 로컬 실행

필요한 것: JDK 21, Node 24, Docker

```bash
cp .env.example .env    # 비밀값은 openssl rand로 만든다
docker compose --env-file .env -f deploy/compose.yaml -f deploy/compose.prod.yaml up --build -d
BASE_URL=http://127.0.0.1:8080 node scripts/smoke-test.mjs   # 회원가입부터 SQL 생성까지 확인
```

테스트: `bash ./mvnw clean package`(통합 테스트에 Docker 필요), `cd frontend && npm test`

## 라이선스

Copyright © 2026 rhkddlf74765. All rights reserved.

이 저장소는 포트폴리오 열람용으로 공개합니다. 코드를 복사·수정·배포하거나 다른 프로젝트에 사용하는 것은 허락하지 않습니다.
