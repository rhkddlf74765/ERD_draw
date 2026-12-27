# CI 정책

> **CI 정책 버전: 4.2.3** (2026-12-27)
>
> 이 문서는 CI 관련 작업 전에 먼저 읽는 기준 문서다 (CLAUDE.md 1.5).
> 문서와 실제 설정(`.github/workflows/*` 등)은 한 묶음으로 버전 관리하며, 항상 일치해야 한다.
> "현재"는 이미 적용된 내용, "예정"은 아직 적용되지 않은 계획이다.

## 변경 이력

| 버전 | 날짜 | 변경 | PR |
|---|---|---|---|
| 1.0.0 | 2026-11-17 | 최초 작성. 기존 단일 workflow(`maven.yml`) 기준으로 정책 정의 | - |
| 1.0.1 | 2026-11-18 | 통합 테스트 기반 클래스 경로 수정 (`AbstractintegrationTest` → `support/AbstractIntegrationTest`). 테스트 패키지 정렬과 함께 반영 | #3 |
| 1.0.2 | 2026-11-18 | 로컬 사전 검증 명령에 `clean` 추가. 향후 계획에 뮤테이션 테스트(PIT) 추가 | #5 |
| 1.0.3 | 2026-11-18 | 프론트엔드 위치 변경 반영 (`src/main/resources/static` → `frontend`) | #9 |
| 1.0.4 | 2026-11-18 | Docker 이미지 빌드에 프론트엔드 빌드 단계 추가 (Node 24.13.0), `dist` git 커밋 중단 | #10 |
| 1.0.5 | 2026-11-18 | 2.3에 뼈대 테스트 `@Disabled("뼈대: 구현 예정")` 예외 추가 | #13 |
| 2.0.0 | 2026-11-18 | 단일 workflow(`maven.yml`)를 `ci-unit`, `ci-integration`으로 분리하고 merge 조건 변경. 공통 재사용 workflow, `./mvnw` 사용, `actions/checkout@v7`·`actions/setup-java@v6`, Docker 레이어 캐시 Action 제거, PR 중복 실행 취소. 2.4 테스트 분류 규칙 추가. contract 테스트는 미정으로 이동 | #17 |
| 2.1.0 | 2026-11-19 | `ci-docker` 추가: PR·main push마다 Docker 이미지 빌드와 기동 확인 (보고용, merge 조건 아님). 2.2에 승격 기준 추가. load workflow 계획은 미정으로 이동 | #20 |
| 2.2.0 | 2026-11-20 | git hooks 추가 (`.githooks/`): `pre-commit` 비밀값 검사(gitleaks), `pre-push` main 직접 push 차단 + 컴파일·단위 테스트. 3장에 설치·우회 규칙 | #21 |
| 2.2.1 | 2026-11-20 | 통합 테스트 DB를 운영과 같은 `postgres:18`로, Testcontainers 1.19.0 → 2.0.5. `ci-docker`가 앱 비밀값(JWT 키, 관리자 비밀번호)을 실행마다 만들고 API 문서가 꺼져 있는지 확인. 저장소 설정 "merge 후 브랜치 자동 삭제" 기록 | #22 |
| 2.2.2 | 2026-11-20 | `ci-docker`의 API 문서 확인 기준을 "200이 아님"에서 "404"로 (없는 경로가 500을 주던 버그 수정에 맞춤) | #23 |
| 2.2.3 | 2026-11-23 | 인증 세션 저장소 Redis 추가에 맞춰 `ci-docker`가 `REDIS_PASSWORD`를 실행마다 만들고 Redis도 함께 기동, 통합 테스트에 Redis 컨테이너(`redis:8.2-alpine`) 추가 | #28 |
| 2.3.0 | 2026-11-28 | `ci-docker`에 운영 설정 스모크 테스트 추가: 기동한 앱에서 회원가입 → 로그인 → 작업 공간 → 엔티티·속성·관계 입력 → SQL 생성(`scripts/smoke-test.mjs`, `actions/setup-node@v7`, Node 24.13.0). DB 사용자 이름을 `erd_ci`로 두어 스키마 이름과 다르게 한다 | - |
| 2.4.0 | 2026-11-28 | `release-image` 추가: main push마다 운영 이미지를 한 번만 빌드(`linux/amd64`·`linux/arm64`)해 GHCR에 `sha-<커밋>`으로 올리고, 그 digest를 그대로 운영 compose로 띄워 스모크 테스트한 뒤 통과하면 같은 digest에 `latest`를 붙인다. `Dockerfile` 빌드 단계를 빌드 장비 플랫폼(`$BUILDPLATFORM`)에서 실행 | - |
| 2.4.1 | 2026-11-30 | 통합 테스트 스키마를 Hibernate `create-drop`에서 Flyway 마이그레이션(컨텍스트마다 clean → migrate)으로. workflow·merge 조건은 그대로 | - |
| 3.0.0 | 2026-12-01 | `ci-secrets` 추가와 merge 조건 편입: PR·main push의 커밋과 현재 파일을 gitleaks로 검사한다. `.gitleaks.toml` 추가: 기본 규칙에 더해 설정 파일에 비밀번호를 실제 문자열로 적는 경우를 잡는 규칙(예외: `test-only-` 접두어, `change_me`, `REMOVED`). `.gitignore`에 키·인증서·DB 덤프·로컬 설정 파일 추가. 설정 파일의 실제 비밀번호가 기록에 남아 저장소를 새로 옮긴 사고(2026-12-01) 후속. `ci-docker` 승격은 4.0.0으로 미룸 | - |
| 4.0.0 | 2026-12-02 | `ci-docker`를 merge 조건으로 승격(승격 기준 충족). 저장소 공개로 merge 조건을 브랜치 보호로 강제: 필수 검사 4개, 최신 main과 맞춘 뒤 merge, 관리자 포함, force push·삭제 금지. merge 후 브랜치 자동 삭제를 새 저장소에 다시 켬. 자동 배포(Continuous Deployment) 1단계 | #2 |
| 4.1.0 | 2026-12-02 | 스모크 테스트에 고정 계정 방식과 정리 단계 추가: `SMOKE_EMAIL`·`SMOKE_PASSWORD`가 있으면 그 계정으로 로그인부터 하고(운영), 없으면 지금처럼 회원가입부터 한다(CI). 하나만 있으면 실패. 끝에(중간에 실패해도) 만든 작업 공간을 지우고 로그아웃한다. workflow 파일은 그대로. 자동 배포 2단계 | - |
| 4.2.0 | 2026-12-03 | `deploy` 추가: `release-image`가 main push로 성공하면 `production` 환경 승인을 기다렸다가, GitHub OIDC로 받은 AWS 자격 증명으로 배포 전용 SSM 문서(`erd-draw-deploy`)를 실행해 서버의 `deploy.sh`로 배포하고, 운영 주소에서 고정 계정 스모크 테스트를 한다. 스모크 실패 시 직전 이미지로 롤백. 수동 실행(재배포·롤백). merge 조건과 무관. `.gitleaks.toml` 예외에 workflow 권한 값(`read`·`write`·`none`) 추가 | - |
| 4.2.1 | 2026-12-03 | `deploy`의 배포 역할 ARN(계정 ID 포함)과 인스턴스 ID를 환경 변수에서 환경 Secrets로 옮김. 변수는 단계 환경변수로 공개 실행 로그에 출력되고, 단계 안에서 가리기(`add-mask`)는 그 출력 뒤에야 적용되어 첫 실행 로그에 남았다. 가리기 단계 제거, 두 값이 없으면 배포 전에 멈춤. 동작 범위 같음 | - |
| 4.2.2 | 2026-12-08 | 2.1 작업 흐름의 역할을 실제와 맞춤(브랜치·커밋·push·PR 생성은 Claude, merge는 사용자). 5.3에 저장소 merge 설정 기록: merge commit만 허용, merge 커밋 제목·본문 = PR 제목·본문, 뒤처진 브랜치는 Update with rebase | #39 |
| 4.2.3 | 2026-12-27 | 스모크 테스트에서 작업 공간 선택 단계를 뺌: 선택 API가 없어지고 작업 공간 API는 주소의 id로만 동작한다. workflow 파일은 그대로 | #63 |

## 1. 현재 CI 구성

| 항목 | 내용 | 실제 파일 |
|---|---|---|
| 워크플로 | `ci-unit`: 단위 테스트 + jar 패키징 | `.github/workflows/ci-unit.yml` |
| | `ci-integration`: 통합 테스트 | `.github/workflows/ci-integration.yml` |
| | 공통 재사용 workflow (두 workflow가 호출) | `.github/workflows/_maven-test.yml` |
| | `ci-docker`: Docker 이미지 빌드 후 운영과 같은 compose로 앱·PostgreSQL·Redis를 띄워 응답 확인과 스모크 테스트 (merge 조건) | `.github/workflows/ci-docker.yml` |
| | `ci-secrets`: 비밀값 검사. PR은 base..head, main push는 before..after 범위의 커밋과 현재 파일 전체를 gitleaks(v8.30.1, 공식 릴리스를 받아 sha256 대조)로 검사한다. 설정은 pre-commit hook과 같은 `.gitleaks.toml` (merge 조건) | `.github/workflows/ci-secrets.yml`, `.gitleaks.toml` |
| 실행 조건 | `main` 브랜치 push, `main` 대상 pull request (`ci-unit`·`ci-integration`·`ci-docker`·`ci-secrets` 동일). `release-image`는 `main` push와 수동 실행만, `deploy`는 `release-image` 완료(`workflow_run`)와 수동 실행만 | 각 파일 `on:` |
| 중복 실행 취소 | 같은 PR에 새 커밋이 push되면 진행 중인 이전 실행을 취소한다. `main` push는 취소하지 않는다 | 각 파일 `concurrency:` |
| 실행 환경 | `ubuntu-latest`, JDK 21 (temurin, `actions/setup-java@v6`, maven 캐시), `actions/checkout@v7` | `_maven-test.yml` |
| 실행 명령 | `ci-unit`: `bash ./mvnw -B clean package -Dgroups=unit` | `ci-unit.yml` |
| | `ci-integration`: `bash ./mvnw -B clean test -Dgroups=integration` | `ci-integration.yml` |
| | `ci-docker`: `docker/build-push-action@v7`(GitHub Actions 캐시) → `.env.example`을 `.env`로 복사하고 `JWT_SECRET_BASE64`·`ADMIN_PASSWORD`·`REDIS_PASSWORD`를 `openssl rand`로 채움 → `compose.yaml` + `compose.prod.yaml` `up --no-build` → `/login` 200 (최대 120초), `/dist/assets/landing.js`·`workspace.js` 200, `/v3/api-docs`가 404(운영 기본값에서 Swagger 꺼짐) → 스모크 테스트(아래) | `ci-docker.yml` |
| 운영 배포 | `deploy`: `release-image`가 `main` push로 성공하면(`workflow_run`) ① `production` 환경의 사람 승인을 기다린다(배포 브랜치 `main`만) ② 대상 확인: 40자리 커밋, 그 커밋의 `release-image` 성공 여부, 환경 변수·Secrets 존재(배포 전에 멈춘다) ③ `aws-actions/configure-aws-credentials@v6`로 OIDC 로그인(AWS 키 저장 없음) ④ `.github/scripts/ssm-run.sh`가 배포 전용 SSM 문서를 운영 인스턴스에 보내고 끝날 때까지 기다린다. 서버는 그 커밋의 `deploy/`·`scripts/`로 맞춘 뒤 `scripts/deploy.sh sha-<7자리>`(백업 → 교체 → 기동 확인, 실패하면 스스로 복귀) ⑤ 운영 주소에서 고정 계정 스모크 테스트 ⑥ 스모크가 실패하면 SSM으로 `deploy.sh --rollback`(이미지만). 수동 실행으로 특정 커밋 재배포와 롤백을 하며 이때도 승인이 필요하다. 배포는 한 번에 하나(`concurrency: deploy`, 대기 중인 배포는 최신 것으로 바뀐다). `release-image`와 분리한 이유: 승인 대기가 다음 merge의 이미지 빌드를 막거나 취소시키지 않게 하기 위해서다. merge 조건과 무관하다 | `.github/workflows/deploy.yml`, `.github/scripts/ssm-run.sh`, `deploy/aws/`, `docs/DEPLOY.md` 9장 |
| 이미지 배포 | `release-image`: `main` push(와 수동 실행)마다 ① QEMU·Buildx로 `linux/amd64`·`linux/arm64` 이미지를 **한 번만** 빌드해 GHCR에 `sha-<7자리>`로 올림 ② 그 digest를 태그가 아닌 digest로 지정해 `compose.yaml + compose.prod.yaml + compose.image.yaml`로 기동(빌드 안 함, DB 사용자 `erd_ci`) ③ 스모크 테스트 ④ 통과하면 `imagetools create`로 같은 digest에 `latest`를 붙이고, `latest`가 테스트한 digest인지 확인. 실패하면 `latest`를 옮기지 않는다. 테스트한 이미지와 배포하는 이미지를 같게 하기 위해서다(따로 빌드하면 베이스 이미지 태그 갱신·코드 조합·빌드 환경 차이로 달라질 수 있다). 러너가 amd64라 arm64 이미지는 스모크 테스트를 거치지 않는다. 실패한 이미지도 `sha-` 태그로 남으므로 서버는 이 workflow가 성공한 커밋만 배포한다. 인증은 `GITHUB_TOKEN`(`packages: write`)만 쓴다. 서버 반영은 `deploy`가 승인 뒤에 한다. 중간 취소하지 않는다. merge 조건과 무관하다 | `.github/workflows/release-image.yml`, `deploy/compose.image.yaml`, `Dockerfile` |
| 운영 설정 스모크 테스트 | `ci-docker`가 띄운 앱에서 핵심 흐름 하나(회원가입 → 로그인 → 작업 공간 생성 → 엔티티·속성·관계 5줄 입력 → SQL 생성, `CREATE TABLE` 3개와 외래 키 확인 → 작업 공간 삭제 → 로그아웃)를 실행한다. CI는 계정 값을 넘기지 않아 매번 새로 가입한다. 운영 확인은 `SMOKE_EMAIL`·`SMOKE_PASSWORD`(고정 계정)를 넘겨 회원가입 없이 로그인부터 하고, 작업 공간 삭제와 로그아웃으로 데이터와 세션을 남기지 않는다(정리는 중간 단계가 실패해도 한다). 테스트용 `application.properties`가 운영 설정을 통째로 대체하므로, 설정에 따라 달라지는 동작은 통합 테스트로 보장되지 않아 여기서 잡는다. DB 사용자 이름은 `erd_ci`로 스키마 이름(`erd`)과 다르게 둔다(같으면 검색 경로 덕분에 스키마 지정 누락이 드러나지 않는다). 의존성 없는 Node 스크립트이며 `BASE_URL`로 대상을 정해 배포 후 확인에도 쓴다 | `scripts/smoke-test.mjs` |
| 통합 테스트 DB | Testcontainers 2.0.5, PostgreSQL `postgres:18` (운영 compose와 같은 버전, CI 러너의 Docker 사용). 버전은 `pom.xml`의 `testcontainers.version` 속성으로 Spring Boot 관리 버전을 덮어씀 | `src/test/java/com/example/ERD_generator/support/AbstractIntegrationTest.java` |
| 통합 테스트 Redis | Testcontainers, `redis:8.2-alpine` (운영 compose와 같은 버전) | `src/test/java/com/example/ERD_generator/support/AbstractIntegrationTest.java` |
| 테스트 설정 | 테스트용 datasource 설정. 스키마는 운영과 같이 Flyway 마이그레이션(`src/main/resources/db/migration`)으로 만들고 Hibernate는 검사만 한다(`ddl-auto=validate`). 테스트 컨텍스트가 뜰 때마다 스키마를 지우고 처음부터 다시 적용한다(clean → migrate, clean은 테스트 설정에서만 허용). 엔티티와 마이그레이션이 다르면 통합 테스트가 시작 단계에서 실패한다 | `src/test/resources/application.properties`, `src/test/java/com/example/ERD_generator/support/AbstractIntegrationTest.java` |
| 테스트 분류 | JUnit 태그 `unit` / `integration` (2.4) | `src/test/java/com/example/ERD_generator/support/UnitTest.java`, `IntegrationTest.java` |
| 빌드 도구 | Maven 3.9.12 (Wrapper 3.3.4). CI도 wrapper를 사용 | `.mvn/wrapper/maven-wrapper.properties` |

CI에 포함되지 않는 것:
- 프론트엔드 테스트 (`frontend`의 vitest). 프론트엔드 **빌드** 오류는 `ci-docker`의 이미지 빌드에서 드러난다 (빌드 결과 `static/dist`는 git에 없고 이미지 빌드 때 만든다)

## 2. 작업 흐름과 통과 기준

### 2.1 작업 흐름
- `main`에 직접 push하지 않는다. 기능·수정마다 브랜치를 만들고 PR로 merge한다. 2.2.0부터 `pre-push` hook이 main 직접 push를 막는다 (3장).
- 브랜치 생성, 커밋, push, PR 생성은 Claude가 하고, merge는 사용자가 PR을 검토한 뒤 한다 (2026-12-07부터). `main`에는 merge commit으로 들어간다 (5.3).

### 2.2 merge 조건
- PR은 **`ci-unit`, `ci-integration`, `ci-secrets`, `ci-docker` workflow가 모두 통과**하고, **최신 `main`과 맞춘 상태**일 때만 merge한다.
  - `ci-secrets`는 3.0.0부터 merge 조건이다. 실패하면 값을 지우고 환경변수로 옮긴 뒤 커밋을 다시 만든다. 이미 push한 커밋에 실제 비밀값이 들어갔다면 그 값은 노출된 것으로 보고 바꾼다(기록을 다시 써도 GitHub에 예전 커밋이 남는다).
  - `ci-docker`는 4.0.0부터 merge 조건이다. 보고용으로 시작해 승격 기준(연속 5개 PR에서 외부 요인 실패 0회, 캐시 적용 시 실행 시간 중앙값 5분 이하)을 충족했다(#20~#24, 이후 실행 약 1~4분). 외부 요인(이미지 다운로드, 캐시)으로 실패하면 원인을 확인한 뒤 재실행한다.
  - 최신 `main`과 맞추는 이유: PR의 CI는 "PR + 그때의 main"을 검사한다. 그 사이 다른 PR이 merge되면 두 변경이 합쳐진 조합은 검사되지 않은 채 main에 들어가고, main은 곧 운영 배포 후보다. PR 화면의 "Update branch"로 맞추면 CI가 다시 돈다.
  - 1.x의 단일 workflow("Java CI with Maven") 기준은 2.0.0에서 폐지했다.
- 이 조건은 `main` 브랜치 보호로 강제한다 (저장소 공개로 사용 가능, 설정은 5.3에 기록).
  - 필수 검사: `unit / test`, `integration / test`, `gitleaks`, `docker` (각 workflow의 job 이름)
  - 최신 main과 맞춘 뒤 merge(`strict`), PR 필수(승인 0명, 혼자 하는 프로젝트), 관리자에게도 적용, force push·삭제 금지
  - Claude가 merge 관련 요청을 받으면 먼저 `gh pr checks <PR번호>`로 통과 여부를 확인하고 보고한다.

### 2.3 테스트 생략 금지
- CI에서는 테스트를 건너뛰거나(`-DskipTests`, `@Disabled`) 지워서 통과시키지 않는다.
- **예외 (뼈대 테스트)**: 나중에 구현할 기능을 위해 이름과 `@DisplayName`만 만들어 두고 본문이 비어 있는 테스트는 `@Disabled("뼈대: 구현 예정")`를 붙인다.
  - 이유: 본문이 비어 있는 테스트는 아무것도 검증하지 않으면서 "통과"로 집계되어 테스트 수와 신뢰도를 부풀린다. `@Disabled`를 붙이면 "건너뜀(skipped)"으로 집계되어 구현되지 않았다는 사실이 결과에 드러난다.
  - 대상은 본문이 비어 있는 테스트뿐이다. 실패하는 테스트나 검증 내용이 있는 테스트를 감추는 데 쓰지 않는다.
  - 사유 문자열은 정확히 `"뼈대: 구현 예정"`으로 쓴다. `grep -rn '@Disabled("뼈대' src/test`로 목록을 찾을 수 있게 하기 위함이다.
  - 본문을 구현하면 같은 변경에서 `@Disabled`를 지운다.
  - 다른 이유의 `@Disabled`는 여전히 금지다.
- **예외**: Docker 이미지 빌드(`Dockerfile`)에서는 테스트 생략(`-DskipTests`)을 허용한다. 이미지는 CI에서 테스트를 통과한 코드로 만들기 때문이다.

### 2.4 테스트 분류
- 모든 테스트 클래스에는 실행할 workflow를 정하는 JUnit 태그가 있어야 한다.
  - `@UnitTest` (`unit`): Spring 컨텍스트와 DB 없이 실행되는 테스트
  - `@IntegrationTest` (`integration`): Spring 컨텍스트를 띄우거나 DB를 쓰는 테스트. `AbstractIntegrationTest`를 상속하면 자동으로 붙는다 (`@Inherited`)
- 태그가 없는 테스트는 어느 workflow에서도 실행되지 않으면서 CI는 통과로 보인다. 이를 막기 위해 `support/TestTagCoverageTest`(unit)가 태그 없는 테스트 클래스를 찾으면 실패한다.
- 새 테스트 유형(예: contract)을 추가할 때는 태그 애너테이션과 그 태그를 실행하는 workflow를 같은 PR에서 함께 추가한다 (MINOR).

## 3. 로컬 사전 검증

### 현재
- 커밋을 제안하기 전에 CI와 같은 범위를 로컬에서 실행하고 결과를 보고한다.
  - 백엔드: `bash ./mvnw -B clean package` (통합 테스트에 Docker 필요)
    - `clean`을 빼지 않는다. `target/`에 남은 이전 컴파일 결과로 삭제·이동한 테스트가 실행되면 CI와 결과가 달라진다. CI는 매번 새 러너에서 실행하므로 영향이 없다.
    - 한쪽만 확인할 때: `bash ./mvnw -B clean test -Dgroups=unit` (Docker 불필요), `bash ./mvnw -B clean test -Dgroups=integration`
  - 프론트엔드를 바꿨다면: `frontend`에서 `npm test`

### git hooks (2.2.0부터)
- hook은 `.githooks/`에서 관리한다. 저장소를 클론한 뒤 **한 번** 아래를 실행해 연결한다. 이 설정은 git에 올라가지 않으므로 클론마다 해야 한다.
  ```bash
  git config core.hooksPath .githooks
  ```
- `pre-commit`: 이번 커밋에 들어갈 변경(staged)에서 비밀값을 찾는다 (`gitleaks git --pre-commit --staged`).
  - 비밀값은 git에 한 번 들어가면 이력에 남으므로, push 전이 아니라 커밋 전에 막는다.
  - gitleaks가 없으면 커밋을 중단한다. 검사 없이 지나가는 일을 막기 위해서다.
  - 설치 (WSL/Linux x64, v8.30.1):
    ```bash
    curl -sSL -o /tmp/gitleaks.tar.gz https://github.com/gitleaks/gitleaks/releases/download/v8.30.1/gitleaks_8.30.1_linux_x64.tar.gz
    tar -xzf /tmp/gitleaks.tar.gz -C ~/.local/bin gitleaks
    gitleaks version
    ```
  - 설정은 `.gitleaks.toml`(3.0.0). 기본 규칙에 `config-file-literal-secret` 규칙을 더했다: 설정 파일(`.properties`, `.yml`/`.yaml`, `.env*`, `.conf`, `.template`)에서 이름에 password·secret·token·key가 들어간 값이 `${...}`·`$(...)`가 아닌 실제 문자열이면 잡는다. 기본 규칙은 형식이 정해진 토큰·키만 잡아 평범한 비밀번호를 놓친다.
    - 예외: `test-only-`로 시작하는 값(테스트 전용 값은 이 접두어로 짓는다), `.env.example`의 `change_me`, 기록에서 지운 자리 `REMOVED`, 값이 정확히 `read`·`write`·`none`인 경우(workflow 권한 `id-token: write`가 키 이름 때문에 걸려 4.2.0에서 추가. 권한 수준 값이라 비밀값일 수 없다).
    - 비밀번호는 설정 파일에 적지 않고 환경변수로 넣는다. 로컬 전용 값이 필요하면 `.gitignore`에 있는 `application-local.properties`에 둔다. 개발용 비밀번호는 개인 비밀번호와 다르게 쓴다.
  - 오탐으로 보이면 커밋을 멈추고, 예외로 등록할지(`.gitleaks.toml`) 사용자가 정한다.
  - 이미 공개된 JWT 기본 키와 관리자 비밀번호 기본값은 예외로 등록하지 않는다. 그 줄을 고칠 때 걸리면 기본값을 없애라는 신호로 본다 (노션 "다음 할 일" 보안 항목).
- `pre-push`
  - push 대상이 `main`이면 중단한다. GitHub 브랜치 보호(2.2)도 거부하지만, 테스트를 돌리기 전에 로컬에서 먼저 막는다.
  - 브랜치를 push할 때 컴파일과 단위 테스트(`bash ./mvnw -B -q clean test -Dgroups=unit`, 로컬 약 15초)를 실행하고, 실패하면 중단한다. 통합 테스트는 Docker가 필요하고 오래 걸리므로 PR CI에 맡긴다.
  - 태그 push와 원격 브랜치 삭제는 코드가 바뀌지 않으므로 테스트하지 않는다.
- `--no-verify`로 hook을 건너뛰는 것은 긴급할 때만 한다. 건너뛰었다면 PR 본문에 이유를 적는다.
- hook은 우회할 수 있으므로(`--no-verify`, GitHub 웹 편집) CI의 `ci-secrets`가 같은 설정으로 한 번 더 검사한다 (1장).

## 4. push 후 확인과 실패 대응
- push 또는 PR 생성 후 `gh run list`(또는 `gh pr checks`)로 CI 결과를 확인하고 보고한다.
- CI가 실패하면 Claude는 **원인 분석과 보고까지만** 한다.
  - `gh run view <run-id> --log-failed`로 실패 로그를 확인하고, 실패한 단계·테스트·원인을 보고한다.
  - 재사용 workflow를 호출하는 job은 `gh run view --log`가 빈 출력을 낼 수 있다. 이때는 `gh api repos/<owner>/<repo>/actions/jobs/<job-id>/logs`로 읽는다 (job ID는 `gh pr checks`의 링크 끝 번호).
  - 수정 계획은 사용자가 먼저 세운다. Claude는 사용자가 요청할 때만 수정 계획을 제시하거나 수정한다.

## 5. 변경 규칙과 버전 관리

### 5.1 변경 단위
- CI 변경 하나는 PR 하나로 한다. 그 PR 안에서 workflow 등 설정 파일과 이 문서를 함께 고친다.
- `.github/workflows/*` 변경은 의존성 변경(CLAUDE.md 1.3)과 같은 수준으로 사전 승인을 받는다.

### 5.2 버전 규칙 (Semantic Versioning)
| 구분 | 언제 올리는가 | 예 |
|---|---|---|
| MAJOR | ① merge 조건 변경 ② 기존 workflow의 이름 변경·분리·통합 | ① 필수 테스트 추가·제거 (예: E2E를 merge 필수로 지정) ② 단일 workflow를 유형별로 분리 |
| MINOR | 확장 (기존 workflow 이름과 merge 조건은 유지) | 새 workflow 추가, 테스트 유형 추가 |
| PATCH | 동작 범위가 같은 수정 | Action 버전 갱신, 오류 수정 |

### 5.3 확장과 롤백
- **확장**: 새 버전으로 PR을 만들어 merge한다. merge 후 그 커밋에 `ci-vX.Y.Z` 태그를 단다 (태그 생성은 사용자가 한다).
- **롤백**: 되돌릴 버전의 PR merge 커밋을 `git revert`하는 PR을 만든다. 문서와 workflow가 함께 이전 상태로 돌아간다.
- **롤백 시 버전 번호**
  - 버전은 앞으로만 증가한다. 이전 번호를 다시 쓰지 않고, 이미 붙인 태그는 옮기거나 지우지 않는다.
  - revert PR은 되돌리는 변경과 같은 등급을 올린다 (MINOR를 되돌리면 MINOR, MAJOR면 MAJOR, PATCH면 PATCH).
  - 여러 버전을 한 번에 되돌리면 그중 가장 높은 등급을 올린다.
  - 변경 이력에 `revert: X.Y.Z 되돌림 (내용은 A.B.C와 동일)`로 적는다.
  - 예: `2.1.0`(load workflow 추가)을 되돌리면 → `2.2.0`, 이력에 "revert: 2.1.0 되돌림 (내용은 2.0.0과 동일)"
- git 밖의 설정(GitHub 저장소 설정, Secrets 등)은 revert로 돌아가지 않으므로, 바꿨다면 이 문서에 기록하고 롤백 시 수동으로 되돌린다.
  - 2026-11-20: PR merge 후 원격 브랜치 자동 삭제 (`delete_branch_on_merge=true`). 되돌리기: `gh api -X PATCH repos/<owner>/<repo> -F delete_branch_on_merge=false`
    - 2026-12-01 새 저장소로 옮기며 꺼졌고, 4.0.0에서 다시 켰다. PR 화면에 "Update branch" 버튼을 항상 보여 주는 `allow_update_branch=true`도 함께 켰다. 되돌리기: 같은 명령에 `-F allow_update_branch=false`
  - 2026-12-01 (3.0.0, 공개 전환): `main` 브랜치 보호. 필수 검사 `unit / test`·`integration / test`·`gitleaks`, PR 필수(승인 0명), 관리자 포함, force push·삭제 금지
  - 2026-12-03 (4.2.0): 환경 `production`(필수 승인자 본인, 자기 승인 허용, 배포 브랜치 `main`만), 환경 변수 `AWS_REGION`·`PRODUCTION_URL`, 환경 Secrets `SMOKE_EMAIL`·`SMOKE_PASSWORD`·`AWS_DEPLOY_ROLE_ARN`·`DEPLOY_INSTANCE_ID`(4.2.1에서 식별자 두 개를 변수에서 Secrets로)(저장소 단위의 같은 Secrets는 지움). AWS: OIDC 공급자, 역할 `erd-draw-github-deploy`, SSM 문서 `erd-draw-deploy`(`docs/DEPLOY.md` 9장). 되돌리기: `gh api -X DELETE repos/<owner>/<repo>/environments/production`, AWS는 9.6
  - 2026-12-02 (4.0.0): 필수 검사에 `docker` 추가, 최신 main과 맞춘 뒤 merge(`strict=true`). 되돌리기: `gh api -X PATCH repos/<owner>/<repo>/branches/main/protection/required_status_checks -F strict=false -f 'contexts[]=unit / test' -f 'contexts[]=integration / test' -f 'contexts[]=gitleaks'`
  - 2026-12-08 (4.2.2): merge 방식은 merge commit만 허용(squash·rebase merge 끔), merge 커밋 제목은 PR 제목, 본문은 PR 본문(`allow_squash_merge=false`, `allow_rebase_merge=false`, `merge_commit_title=PR_TITLE`, `merge_commit_message=PR_BODY`). 뒤처진 브랜치는 PR 화면의 "Update with rebase"로 맞춘다(기본값 merge는 `Merge branch 'main' into ...` 커밋을 만든다). 선형 이력 강제는 merge commit과 함께 쓸 수 없어 켜지 않는다. 되돌리기: `gh api -X PATCH repos/<owner>/<repo> -F allow_squash_merge=true -F allow_rebase_merge=true -f merge_commit_title=MERGE_MESSAGE -f merge_commit_message=PR_TITLE`

### 5.4 외부 Action
- 공식(`actions/*`)이거나 유지보수가 확인된 Action만 사용한다.
- 버전(태그 또는 커밋 SHA)을 고정한다.
- 새 workflow를 만들 때는 사용하는 Action의 최신 주 버전을 확인해 갱신한다.

### 5.5 시크릿
- 비밀값은 GitHub Secrets로만 다루고, workflow 파일·로그·이 문서에 남기지 않는다.

## 6. 향후 계획

| 예정 버전 | 내용 |
|---|---|
| 미정 | contract 테스트 workflow (2.0.0 계획에서 이동. 현재 contract 테스트가 없음. 추가 시 2.4에 따라 태그와 workflow를 함께 추가) |
| 미정 | E2E 테스트 (Playwright) |
| 미정 | 프론트엔드 테스트(vitest)의 CI 포함 여부 |
| 미정 | 러너 부하 테스트 `ci-load` (2026-11-19 보류: 러너는 측정값이 흔들려 절대 기준을 믿을 수 없고, 지금은 성능 요구사항이 없음. 다시 할 때는 같은 job에서 main과 PR을 비교하는 방식) |
| 미정 (2.0.0 이후) | 뮤테이션 테스트 (PIT): 테스트가 실제로 코드를 검증하는지 측정해 "가짜 통과" 테스트를 찾는다. 단위 테스트와 도메인 패키지만 대상, 수동·주 1회 정기 실행, 보고 전용 (merge 조건 아님). 새 workflow 추가이므로 MINOR, `pom.xml` 플러그인 추가는 CLAUDE.md 1.3 승인 필요 |
