# 로그 스키마

애플리케이션이 남기는 로그의 형식과 필드를 정의한다. 로그 저장소나 검색 도구를 붙일 때 이 문서의 필드 이름과 타입을 기준으로 삼는다.

## 1. 형식

- 콘솔(표준 출력)에 로그 한 건을 JSON 한 줄로 남긴다. 형식은 [Elastic Common Schema(ECS)](https://www.elastic.co/guide/en/ecs/current/index.html) 8.11이다.
- 설정: `logging.structured.format.console=ecs` (`src/main/resources/application.properties`, 테스트는 `src/test/resources/application.properties`).
- 이름에 점이 든 필드는 중첩 객체로 나온다. 예: `http.response.status_code` → `{"http":{"response":{"status_code":200}}}`.
- 값에 든 줄바꿈과 따옴표는 JSON 인코더가 이스케이프한다. 사용자 입력이 로그 한 건을 여러 건으로 나누거나 가짜 로그를 만들 수 없다.

## 2. 공통 필드

모든 로그에 붙는다.

| 필드 | 타입 | 내용 |
|---|---|---|
| `@timestamp` | 문자열(ISO-8601, UTC) | 로그를 남긴 시각 |
| `log.level` | 문자열 | `ERROR`, `WARN`, `INFO`, `DEBUG`, `TRACE` |
| `log.logger` | 문자열 | 로그를 남긴 클래스 |
| `process.pid` | 숫자 | 프로세스 번호 |
| `process.thread.name` | 문자열 | 스레드 이름 |
| `service.name` | 문자열 | `spring.application.name` 값 |
| `service.version` | 문자열 | 애플리케이션 버전(이미지 빌드 정보). 버전 정보가 없는 실행(테스트 등)에서는 없다 |
| `message` | 문자열 | 로그 메시지 |
| `ecs.version` | 문자열 | ECS 버전 |
| `trace.id` | 문자열(16자 16진수) | 요청마다 발급한 traceId. 요청을 처리하는 스레드의 로그에만 붙는다. 응답 헤더 `X-Trace-Id`와 같은 값이다 |
| `error.type` | 문자열 | 예외를 함께 남긴 경우 예외 클래스 |
| `error.message` | 문자열 | 예외를 함께 남긴 경우 예외 메시지 |
| `error.stack_trace` | 문자열 | 예외를 함께 남긴 경우 스택 트레이스 |

- `trace.id`는 요청 스레드에서만 붙는다. 비동기 작업(의견 메일 발송 등)과 애플리케이션 시작 로그에는 없다.

## 3. 접근 로그

서버로 들어온 요청 하나가 끝날 때 한 건 남긴다(`RequestLogFilter`).

- 대상: 모든 요청. 보안 필터가 막은 요청(401, 403)도 포함한다.
- 제외: 화면을 그리는 정적 파일(`/dist/`, `/public/`, `/css/`, `/js/`, `/docs/images/`, `/favicon`).
- 식별: `message`가 `Request completed`이고 `log.logger`가 `com.example.ERD_generator.log.RequestLogFilter`다.
- 레벨: 상태 코드 5xx는 `ERROR`, 4xx는 `WARN`, 그 밖은 `INFO`.
- 처리 중 예외가 필터 밖으로 나오면 상태 코드를 500으로 남긴다.
- 401, 403처럼 오류 화면(`/error`)으로 다시 처리되는 요청도 접근 로그는 한 건이다. 오류 화면 처리 중의 로그에도 같은 `trace.id`가 붙는다.

### 3.1 모든 요청

| 필드 | 타입 | 내용 |
|---|---|---|
| `http.request.method` | 문자열 | 요청 메서드 |
| `http.route` | 문자열 | 경로 패턴. 실제 값 대신 이름이 남는다(예: `/api/workspaces/{workspaceId}/lines`). 컨트롤러까지 가지 못한 요청(보안 필터가 막음, 없는 경로)은 `UNMATCHED` |
| `http.response.status_code` | 숫자 | 응답 상태 코드 |
| `event.duration` | 숫자(나노초) | 필터에 들어온 뒤 응답 처리가 끝날 때까지 걸린 시간. 오류 화면 처리 시간은 들어가지 않는다 |

### 3.2 본문을 남기는 실패 요청

아래 세 조건을 모두 만족하면 3.1의 필드에 더해 남긴다.

1. 상태 코드가 4xx 또는 5xx다.
2. `/api/workspaces` 아래의 쓰기 요청(POST, PUT, PATCH, DELETE)이다.
3. 요청을 처리한 컨트롤러 메서드에 `@LogBodyOnFailure`가 붙어 있다.

| 필드 | 타입 | 내용 |
|---|---|---|
| `url.path` | 문자열 | 실제 요청 주소(예: `/api/workspaces/12/lines`). 쿼리 문자열은 남기지 않는다 |
| `http.request.body.content` | 문자열 | 요청 본문(UTF-8). 최대 2,000자 |
| `http.request.body.truncated` | 불리언 | 본문이 길이 제한(2,000자 또는 8KB)에 걸려 잘렸으면 `true`. ECS 표준이 아닌 이 프로젝트의 필드다 |

본문을 남기는 API. 기준은 코드의 `@LogBodyOnFailure`이고, `LogBodyOnFailureTargetsTest`가 이 목록과 코드가 같은지 확인한다.

| API | 메서드 |
|---|---|
| `POST /api/workspaces/{workspaceId}/lines` | 줄 입력 |
| `DELETE /api/workspaces/{workspaceId}/lines` | 줄 삭제 |
| `POST /api/workspaces` | 작업 공간 생성 |
| `PUT /api/workspaces/{workspaceId}` | 작업 공간 수정 |
| `PATCH /api/workspaces/{workspaceId}/diagrams/erd/nodes/{nodeId}/position` | ERD 노드 위치 |
| `PATCH /api/workspaces/{workspaceId}/diagrams/erd/canvas/viewport` | ERD 화면 위치 |
| `PATCH /api/workspaces/{workspaceId}/diagrams/relational/nodes/{nodeId}/position` | 관계형 노드 위치 |
| `PATCH /api/workspaces/{workspaceId}/diagrams/relational/nodes/{nodeId}/style` | 관계형 노드 스타일 |
| `PATCH /api/workspaces/{workspaceId}/diagrams/relational/canvas/viewport` | 관계형 화면 위치 |
| `PATCH /api/workspaces/{workspaceId}/diagrams/erd/styles/types/{nodeType}` | ERD 타입 스타일 |
| `POST /api/workspaces/{workspaceId}/diagrams/erd/styles/types/{nodeType}/favorites` | ERD 즐겨찾기 스타일 추가 |

- 다이어그램 전체 저장(`PUT .../diagrams/erd`)은 본문이 커서 길이 제한에 잘리면 재현에 쓸 수 없어 넣지 않았다.
- 보안 필터가 막아 컨트롤러까지 가지 못한 요청은 본문을 읽지 않으므로 이 필드가 없다.
- JSON 형식이 틀려 실패한 요청은 본문을 읽은 뒤 실패하므로 남는다.

## 4. 남기지 않는 값

- 쿼리 문자열, 쿠키, Access·Refresh 토큰
- `@LogBodyOnFailure`가 없는 요청의 본문. 로그인, 가입, 의견 보내기는 본문을 메모리에 복사하지도 않는다
- 비밀번호, 이메일 원문. 로그인 실패 기록은 이메일 대신 계정 지문(`account=`)을 남긴다

`@LogBodyOnFailure`는 비밀번호, 연락처, 자유 서술을 받는 메서드에 붙이지 않는다.

## 5. 아직 필드로 나누지 않은 로그

아래 로그는 값이 `message` 문자열 안에 들어 있다. 필드로 나누는 일은 v0.4.0에서 정한다.

| 로거 | 메시지 예 |
|---|---|
| `auth.SecurityErrorHandler` | `SecurityError code=CSRF_REJECTED status=403 method=POST path=/login` |
| `exception.GlobalExceptionHandler` | `BadRequest: workspace not found`, `DslSyntaxError id=REL-06 \| ...` |
| `log.LoggingAspect` | `[Request] GET / -> ...AuthController.rootPage` |

- `GlobalExceptionHandler`가 예외와 함께 남기는 `error.message`에는 예외 메시지 원문이 들어간다. 사용자 입력이 섞일 수 있다.

## 6. 바꿀 때

- 필드를 추가, 삭제하거나 이름을 바꾸면 같은 변경에서 이 문서도 고친다.
- 필드 이름은 ECS에 있는 이름을 먼저 쓰고, 없을 때만 새 이름을 만든다. 새 이름은 3.2의 `truncated`처럼 표에 "ECS 표준이 아님"을 적는다.
