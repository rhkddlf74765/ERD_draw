# CI 정책

> **CI 정책 버전: 1.0.5** (2026-11-18)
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
| 1.0.5 | 2026-11-18 | 2.3에 뼈대 테스트 `@Disabled("뼈대: 구현 예정")` 예외 추가 | - |

## 1. 현재 CI 구성

| 항목 | 내용 | 실제 파일 |
|---|---|---|
| 워크플로 | "Java CI with Maven" (단일 workflow) | `.github/workflows/maven.yml` |
| 실행 조건 | `main` 브랜치 push, `main` 대상 pull request | 같은 파일 `on:` |
| 실행 환경 | `ubuntu-latest`, JDK 21 (temurin, `actions/setup-java@v4`, maven 캐시) | 같은 파일 `steps:` |
| 실행 명령 | `mvn -B package --file pom.xml` (단위 + 통합 테스트 모두 실행) | 같은 파일 |
| 통합 테스트 DB | Testcontainers PostgreSQL `postgres:15-alpine` (CI 러너의 Docker 사용) | `src/test/java/com/example/ERD_generator/support/AbstractIntegrationTest.java` |
| 테스트 설정 | 테스트용 datasource 설정 | `src/test/resources/application.properties` |
| Docker 레이어 캐시 | `jpribyl/action-docker-layer-caching@v0.1.1` (`continue-on-error: true`) | `.github/workflows/maven.yml` |
| 빌드 도구 | Maven 3.9.12 (Wrapper 3.3.4). 단, CI는 현재 wrapper가 아닌 러너의 `mvn`을 사용 | `.mvn/wrapper/maven-wrapper.properties` |

CI에 포함되지 않는 것:
- 프론트엔드 테스트 (`frontend`의 vitest)
- Docker 이미지 빌드 (`Dockerfile`: 프론트엔드 빌드 `node:24.13.0-alpine` → 백엔드 빌드 `eclipse-temurin:21-jdk` → 실행 `eclipse-temurin:21-jre`). 프론트엔드 빌드 결과(`static/dist`)는 git에 없고 이미지 빌드 때 만든다. 따라서 프론트엔드 빌드 오류는 PR CI에서 드러나지 않는다.

## 2. 작업 흐름과 통과 기준

### 2.1 작업 흐름
- `main`에 직접 push하지 않는다. 기능·수정마다 브랜치를 만들고 PR로 merge한다.
- 브랜치 생성, 커밋, push, merge는 사용자가 한다 (CLAUDE.md 1.4). Claude는 브랜치 이름과 커밋 메시지를 제안한다.

### 2.2 merge 조건
- PR은 **unit 테스트와 integration 테스트가 모두 통과**했을 때만 merge한다.
  - 1.x: 두 테스트가 단일 workflow "Java CI with Maven"에서 함께 실행되므로, 이 workflow의 통과가 merge 조건이다.
  - 2.0.0부터: `ci-unit`과 `ci-integration` workflow의 통과가 merge 조건이다. 단일 workflow 기준은 2.0.0에서 폐지한다.
- GitHub 무료 플랜의 private 저장소는 브랜치 보호(필수 체크, 직접 push 금지)를 강제할 수 없다. 따라서 이 조건은 규칙으로 지킨다.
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

## 3. 로컬 사전 검증

### 현재
- 커밋을 제안하기 전에 CI와 같은 범위를 로컬에서 실행하고 결과를 보고한다.
  - 백엔드: `bash ./mvnw -B clean package` (통합 테스트에 Docker 필요)
    - `clean`을 빼지 않는다. `target/`에 남은 이전 컴파일 결과로 삭제·이동한 테스트가 실행되면 CI와 결과가 달라진다. CI는 매번 새 러너에서 실행하므로 영향이 없다.
  - 프론트엔드를 바꿨다면: `frontend`에서 `npm test`

### 예정 (v2.2.0)
- git hook을 `.githooks/`에서 관리하고 `git config core.hooksPath .githooks`로 연결한다.
  - `pre-commit`: staged 변경에 대한 시크릿 검사 (gitleaks)
  - `pre-push`: 컴파일 + 단위 테스트, `main`으로의 직접 push 차단

## 4. push 후 확인과 실패 대응
- push 또는 PR 생성 후 `gh run list`(또는 `gh pr checks`)로 CI 결과를 확인하고 보고한다.
- CI가 실패하면 Claude는 **원인 분석과 보고까지만** 한다.
  - `gh run view <run-id> --log-failed`로 실패 로그를 확인하고, 실패한 단계·테스트·원인을 보고한다.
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

### 5.4 외부 Action
- 공식(`actions/*`)이거나 유지보수가 확인된 Action만 사용한다.
- 버전(태그 또는 커밋 SHA)을 고정한다.
- 새 workflow를 만들 때는 사용하는 Action의 최신 주 버전을 확인해 갱신한다.

### 5.5 시크릿
- 비밀값은 GitHub Secrets로만 다루고, workflow 파일·로그·이 문서에 남기지 않는다.

## 6. 향후 계획

| 예정 버전 | 내용 |
|---|---|
| 2.0.0 | 테스트 유형별 workflow 분리: unit / integration / contract. 공통 재사용 workflow(`_maven-test.yml`), JUnit `@Tag` 기반 분류, `./mvnw` 사용, `actions/setup-java` 최신 주 버전, Docker 레이어 캐시 Action(`jpribyl/action-docker-layer-caching`) 제거, `maven.yml` 삭제 |
| 2.1.0 | load test workflow 자리 마련 (수동 실행 전용) |
| 2.2.0 | git hooks (`pre-commit` 시크릿 검사, `pre-push` 컴파일 + 단위 테스트 + main 직접 push 차단) |
| 미정 | E2E 테스트 (Playwright) |
| 미정 | 프론트엔드 테스트(vitest)의 CI 포함 여부 |
| 미정 | Docker 이미지 빌드 검증의 CI 포함 여부 (1.0.4부터 프론트엔드 빌드도 이미지 빌드에서만 실행되므로 우선 검토) |
| 미정 (2.0.0 이후) | 뮤테이션 테스트 (PIT): 테스트가 실제로 코드를 검증하는지 측정해 "가짜 통과" 테스트를 찾는다. 단위 테스트와 도메인 패키지만 대상, 수동·주 1회 정기 실행, 보고 전용 (merge 조건 아님). 새 workflow 추가이므로 MINOR, `pom.xml` 플러그인 추가는 CLAUDE.md 1.3 승인 필요 |
