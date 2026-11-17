# CLAUDE.md

이 파일의 규칙은 이 프로젝트의 모든 작업에 적용된다. 규칙과 사용자의 요청이 충돌하면 진행하기 전에 사용자에게 묻는다.

## 1. 작업 방식

### 1.1 코드를 바꾸기 전에 계획을 먼저 말하고 승인을 받는다
- 코드를 수정하거나 파일을 만들기 전에 아래 형식으로 계획을 제시하고, 사용자가 승인할 때까지 수정하지 않는다.
- 파일 읽기, 검색, 테스트 실행처럼 아무것도 바꾸지 않는 작업은 승인 없이 해도 된다.
- 계획과 다르게 진행해야 할 상황이 생기면 작업을 멈추고, 바뀐 계획을 다시 제시해 승인을 받는다.

계획 형식:

```
## 계획
### 목표
- 이번 작업으로 달라지는 것 (한두 문장)

### 바꿀 파일
| 파일 | 변경 내용 | 이유 |
|---|---|---|
| src/main/java/.../OrderService.java | 주문 취소 메서드 추가 | 취소 요구사항 반영 |

### 추가/수정할 테스트
- OrderTest: "배송이 시작된 주문은 취소할 수 없다"
- OrderServiceTest: "주문을 취소하면 재고가 복구된다"

### 확인이 필요한 점
- (모호하거나 사용자가 결정해야 할 부분. 없으면 "없음")
```

### 1.2 사용자가 모든 코드를 직접 검토한다
- 한 번의 변경은 사용자가 한 번에 읽고 이해할 수 있는 크기로 유지한다. 기준: 기능 하나, 파일 5개 이하, diff 200줄 안팎.
- 작업이 이보다 크면 계획 단계에서 여러 단계로 나누어 제시하고, 한 단계가 끝날 때마다 멈추고 검토를 기다린다.
- 요청받지 않은 리팩터링, 이름 변경, 포맷 정리, 주석 수정은 하지 않는다. 필요해 보이면 따로 제안만 한다.
- 각 단계가 끝나면 아래 내용을 보고한다.
  - 바꾼 파일 목록과 파일별 변경 요약
  - 실행한 테스트와 결과
  - 검토할 때 특히 봐야 할 부분 (판단이 들어간 곳, 확신이 없는 곳)

### 1.3 의존성 추가나 버전 변경은 먼저 묻는다
- pom.xml 또는 package.json에 라이브러리를 추가, 삭제, 버전 변경하기 전에 반드시 묻는다.
- 물을 때는 아래 내용을 함께 제시한다.
  - 라이브러리 이름과 버전
  - 필요한 이유
  - 추가하지 않고 해결하는 방법이 있는지 (있다면 그 방법의 단점)
- Java, Maven(Wrapper 포함), Spring Boot, Node 버전 등 빌드 환경 설정도 같은 규칙을 따른다.

**현재 빌드 환경**
| 항목 | 값 | 정의 위치 |
|---|---|---|
| 빌드 도구 | Maven 3.9.12 (Maven Wrapper 3.3.4) | `.mvn/wrapper/maven-wrapper.properties` |
| Java | 21 | `pom.xml` `<java.version>` |
| Spring Boot | 3.5.9 (`spring-boot-starter-parent`) | `pom.xml` |
| 프론트엔드 | Vite 7, React 19, Vitest 4 | `frontend/package.json` |
| Node (Docker 이미지 빌드) | 24.13.0 (`node:24.13.0-alpine`) | `Dockerfile` frontend 단계 |

- 빌드·테스트: `bash ./mvnw clean test` (`mvnw`에 실행 권한이 없어서 `bash`로 실행)
- 패키징: `bash ./mvnw clean package`
- `clean`을 빼지 않는다. `target/`에 남은 이전 컴파일 결과 때문에 삭제하거나 옮긴 테스트가 계속 실행될 수 있다.
- 프론트엔드: `frontend`에서 `npm run build`(결과는 `src/main/resources/static/dist`로 출력, git에 커밋하지 않음), `npm test`
- 로컬에서 `mvnw`로 서버를 띄우기 전에 `frontend`에서 `npm run build`를 먼저 한다. 하지 않으면 화면 JS가 없다. Docker 이미지는 빌드 시 자동으로 만든다.

### 1.4 git은 기본적으로 읽기만 한다
- 허용: `git status`, `git diff`, `git log`, `git show`, `git blame`
- 사용자가 직접 하는 것을 기본으로 함: `commit`, `push`, `pull`, `checkout`, `switch`, `branch` 생성·삭제, `merge`, `rebase`, `reset`, `restore`, `stash`, `tag`
- 사용자가 명시적으로 요청한 경우에만 위 명령을 직접 실행한다. 요청받은 명령 외의 git 명령을 이어서 실행하지 않는다.
- `push --force`, `reset --hard`처럼 되돌리기 어려운 명령은 요청을 받았더라도 실행 직전에 무엇이 사라지는지 설명하고 한 번 더 확인받는다.
- 작업이 끝나면 아래 형식으로 커밋 메시지를 제안한다.

```
<type>: <무엇을 했는지 한 줄 요약>

- 변경 내용 1
- 변경 내용 2
```

  - type: `feat`(기능), `fix`(버그 수정), `refactor`(동작 변화 없는 구조 개선), `test`(테스트), `docs`(문서), `chore`(빌드·설정)
  - 요약과 본문은 한국어로 작성한다.
  - 변경이 여러 성격을 섞고 있으면 커밋을 나누는 방법도 함께 제안한다.

### 1.5 CI 관련 작업은 CI 정책 문서를 먼저 읽는다
- 아래 작업을 하기 전에는 반드시 `docs/CI_POLICY.md`를 먼저 읽고, 그 다음에 문서가 가리키는 실제 파일을 확인한다.
  - `.github/workflows/*` 생성·수정·삭제
  - `pom.xml`의 빌드 플러그인, 테스트 설정 변경
  - `Dockerfile`, `deploy/compose*.yaml` 등 빌드·배포 설정 변경
  - 커밋을 제안하기 전 검증, push 후 CI 결과 확인
  - CI 실패 원인 분석과 수정
- 정책과 다르게 해야 할 상황이면 진행하지 말고 사용자에게 묻는다.
- CI 설정을 바꾸면 `docs/CI_POLICY.md`도 같은 변경 안에서 함께 고쳐, 문서와 실제 설정이 항상 일치하게 한다.

## 2. 코딩 규칙

### 2.1 삼항 연산자 남용 금지
- 허용: 조건 하나로 단순한 값 하나를 고르는 경우
  ```java
  String label = isActive ? "활성" : "비활성";
  ```
- 금지:
  - 중첩된 삼항 연산자 (`a ? b : c ? d : e`)
  - 피연산자 안에서 메서드 호출로 상태를 바꾸는 경우 (부수 효과)
  - 조건이나 결과가 길어서 한 줄을 넘기는 경우
  - `return` 문에서 분기마다 다른 로직을 실행하는 경우
- 위에 해당하면 `if`/`else`, 조기 반환(early return), 또는 의미 있는 이름의 메서드로 분리한다.

### 2.2 객체 지향 설계와 Aggregate 패턴
**객체 지향 원칙**
- 데이터와 그 데이터를 다루는 로직은 같은 객체에 둔다. 서비스가 getter로 값을 꺼내 계산하고 setter로 되돌려 넣는 구조를 만들지 않는다.
  ```java
  // 금지
  order.setStatus(OrderStatus.CANCELED);
  // 권장
  order.cancel();
  ```
- 엔티티에 public setter를 만들지 않는다. 상태 변경은 의도가 드러나는 이름의 메서드로 한다.
- 객체 생성은 생성자나 정적 팩토리 메서드에서 하고, 생성 시점에 유효성을 검증한다. 유효하지 않은 상태의 객체가 만들어질 수 없게 한다.
- 원시 타입으로 표현하기 애매한 개념(금액, 이메일, 기간 등)은 값 객체(Value Object)로 만든다.

**Aggregate 패턴**
- 함께 일관성을 지켜야 하는 객체들을 하나의 Aggregate로 묶고, 그 중 하나를 Aggregate Root로 정한다.
- Aggregate 내부 객체는 반드시 Root를 통해서만 생성·수정한다. 외부에서 내부 객체를 직접 꺼내 수정하지 않는다.
- 비즈니스 규칙(불변식)은 Root가 검증한다. 서비스 계층에 규칙 검증을 흩어 두지 않는다.
- 다른 Aggregate는 객체가 아니라 ID로 참조한다.
- Repository는 Aggregate Root 단위로만 만든다. 내부 객체용 Repository를 만들지 않는다.
- 하나의 트랜잭션에서는 원칙적으로 하나의 Aggregate만 수정한다. 여러 Aggregate를 함께 바꿔야 하면 계획 단계에서 이유를 설명하고 승인받는다.
- 새 Aggregate의 경계를 정하거나 기존 경계를 바꿀 때는 계획에 그 이유를 적는다.

**계층 역할**
- Controller: 요청·응답 변환과 입력 형식 검증만 한다. 비즈니스 로직을 넣지 않는다.
- Service(Application): 트랜잭션 관리, Repository 호출, 도메인 객체의 메서드 호출 순서 조율만 한다.
- Domain: 비즈니스 규칙과 상태 변경을 담당한다.
- 엔티티를 API 응답으로 직접 반환하지 않는다.

### 2.3 테스트 명세는 한국어로
- 모든 테스트 클래스와 테스트 메서드에 `@DisplayName`을 붙이고 한국어로 작성한다.
- 명세는 구현이 아니라 동작과 결과를 설명한다.
  - 좋음: `"재고보다 많은 수량을 주문하면 예외가 발생한다"`
  - 나쁨: `"placeOrder 메서드 테스트"`, `"성공 케이스"`
- 테스트 본문은 `// given`, `// when`, `// then` 주석으로 구분한다.
- 관련된 테스트는 `@Nested`로 묶고, 묶음에도 한국어 `@DisplayName`을 붙인다.
- 테스트 하나는 하나의 동작만 검증한다.
- 도메인 규칙은 Spring 없이 도메인 단위 테스트로 검증하고, 계층 간 연동은 별도 통합 테스트로 검증한다.

```java
@DisplayName("주문")
class OrderTest {

    @Nested
    @DisplayName("주문 취소")
    class Cancel {

        @Test
        @DisplayName("배송이 시작된 주문은 취소할 수 없다")
        void cannotCancelShippedOrder() {
            // given
            Order order = OrderFixture.shippedOrder();

            // when & then
            assertThatThrownBy(order::cancel)
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
```

### 2.4 모든 메서드에 JavaDoc
- public, protected, private를 가리지 않고 모든 메서드와 생성자에 JavaDoc을 작성한다.
- JavaDoc은 한국어로 작성하고 아래 항목을 포함한다.
  - 첫 문장: 메서드가 무엇을 하는지 한 문장으로
  - 필요하면 이유, 전제 조건, 비즈니스 규칙
  - `@param`: 모든 매개변수
  - `@return`: 반환값이 있으면 그 의미
  - `@throws`: 던질 수 있는 예외와 발생 조건
- 코드를 그대로 읽어 주는 설명은 쓰지 않는다. 메서드 이름만 봐서는 알 수 없는 정보를 쓴다.
- 코드를 수정하면 해당 메서드의 JavaDoc도 함께 고친다. 코드와 JavaDoc이 다르면 안 된다.

```java
/**
 * 주문을 취소하고 상태를 CANCELED로 바꾼다.
 * 결제가 완료된 주문이라도 배송 전이면 취소할 수 있다.
 *
 * @throws IllegalStateException 이미 배송이 시작되었거나 취소된 주문인 경우
 */
public void cancel() { ... }
```

### 2.5 매개변수가 많으면 DTO, 남발은 금지
- 매개변수가 4개 이상이면 DTO(또는 값 객체)로 묶는 것을 검토한다.
- 매개변수가 3개 이하면 DTO를 만들지 않는다.
- 묶을 때는 아래 순서로 판단한다.
  1. 함께 다니는 값이 하나의 도메인 개념이면 값 객체로 만든다. (예: 시작일 + 종료일 → `Period`)
  2. 계층 간 데이터 전달용이면 DTO로 만든다.
- DTO는 Java `record`로 만들고, 로직을 넣지 않는다.
- 금지:
  - 한 번만 쓰이고 그대로 다른 DTO로 옮겨 담기만 하는 중간 DTO
  - 내용이 거의 같은 DTO를 계층마다 중복으로 만드는 것
  - 단지 매개변수 1~2개를 감싸기 위한 DTO
- 새 DTO를 만들 때는 계획에 이름과 필요한 이유를 적는다.
