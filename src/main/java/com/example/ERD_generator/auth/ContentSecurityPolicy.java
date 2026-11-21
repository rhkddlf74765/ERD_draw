package com.example.ERD_generator.auth;

import java.util.List;

/**
 * 브라우저에 보내는 Content-Security-Policy 정책을 한곳에서 관리한다.
 * 지시어를 추가하거나 완화할 때는 어떤 공격을 다시 허용하게 되는지 함께 검토한다.
 */
public final class ContentSecurityPolicy {

    private static final String DIRECTIVE_SEPARATOR = "; ";

    private static final List<String> DIRECTIVES = List.of(
            // 아래에 따로 적지 않은 자원(폰트, 미디어, 워커 등)의 외부 로드를 막는다
            "default-src 'self'",
            // 삽입된 인라인 스크립트와 외부 악성 스크립트의 실행을 막는다
            "script-src 'self'",
            // 삽입된 CSS로 화면을 위조하거나 정보를 빼내는 것을 막는다
            "style-src 'self'",
            // 이미지 주소에 데이터를 실어 외부로 보내는 것을 막는다
            "img-src 'self'",
            // fetch 등으로 데이터를 외부로 보내는 것을 막는다
            "connect-src 'self'",
            // 플러그인 객체를 통한 코드 실행을 막는다
            "object-src 'none'",
            // <base> 삽입으로 상대 경로 스크립트의 출처를 바꾸는 것을 막는다
            "base-uri 'self'",
            // 삽입된 폼이 비밀번호를 외부로 전송하는 것을 막는다
            "form-action 'self'",
            // 다른 사이트의 iframe에 넣어 클릭을 가로채는 클릭재킹을 막는다
            "frame-ancestors 'none'"
    );

    /**
     * 정책은 상수로만 제공하므로 인스턴스를 만들지 못하게 한다.
     */
    private ContentSecurityPolicy() {
    }

    /**
     * 응답의 Content-Security-Policy 헤더에 넣을 값을 만든다.
     *
     * @return 지시어를 세미콜론으로 이은 헤더 값
     */
    public static String headerValue() {
        return String.join(DIRECTIVE_SEPARATOR, DIRECTIVES);
    }
}
