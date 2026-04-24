# ERD Editor Frontend

기존의 순수 HTML/CSS/JavaScript 구조를 유지하면서 아래 기능을 포함한 프론트엔드 골격입니다.

## 포함된 기능
- 자체 로그인 페이지 (`login.html`)
- 자체 회원가입 페이지 (`signup.html`)
- 프로젝트별 워크스페이스 (`index.html`)
- DSL 입력 라인 편집
  - `Tab`: 들여쓰기
  - `Shift + Tab`: 들여쓰기 취소
  - `Enter`: 현재 줄 확정 및 다음 줄 이동
- 다이어그램 캔버스 렌더링
- 상단 설정 바 UI
  - 보기
  - 설정
  - 프로젝트 창
  - 저장
  - 불러오기
  - 사용자 계정
- 계정별 다중 프로젝트 관리
  - 현재 버전은 `localStorage` 기반으로 동작
- 서버 미연결 시 로컬 미리보기(fallback diagram)

## 파일 구조
- `index.html`: 메인 편집 화면
- `login.html`: 로그인 페이지
- `signup.html`: 회원가입 페이지
- `css/style.css`: 전체 스타일
- `js/auth.js`: 로그인/회원가입/세션 관리
- `js/api.js`: 백엔드 API 호출
- `js/projectStore.js`: 프로젝트 저장/불러오기
- `js/diagram.js`: 캔버스 다이어그램 렌더러
- `js/app.js`: 메인 워크스페이스 로직

## 현재 API 가정
`js/api.js` 기준으로 아래 엔드포인트를 가정했습니다.

- `POST /api/users/{userId}/lines`
- `PATCH /api/users/{userId}/lines/{lineNumber}`
- `DELETE /api/users/{userId}/lines/{lineNumber}`
- `POST /api/users/{userId}/draw`

필요하면 `js/api.js`만 수정해서 서버 명세에 맞출 수 있습니다.

## 인증 처리 방식
현재는 빠른 화면 확인을 위해 `js/auth.js`에서 `USE_REMOTE_AUTH = false` 로 두었습니다.
즉, 로그인/회원가입은 우선 로컬 저장소 기반으로 동작합니다.

백엔드 인증 API를 연결하려면 `USE_REMOTE_AUTH = true` 로 바꾸고 `/api/auth/login`, `/api/auth/signup` 응답 형식을 맞추면 됩니다.
