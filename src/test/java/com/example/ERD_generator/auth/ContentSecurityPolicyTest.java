package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("콘텐츠 보안 정책")
class ContentSecurityPolicyTest {

    @Test
    @DisplayName("헤더 값은 자원 출처를 자기 사이트로 제한하고 플러그인과 iframe 삽입을 금지한다")
    void headerValueRestrictsSourcesToSelf() {
        // when
        String headerValue = ContentSecurityPolicy.headerValue();

        // then
        assertThat(headerValue).isEqualTo(
                "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self'; "
                        + "connect-src 'self'; object-src 'none'; base-uri 'self'; "
                        + "form-action 'self'; frame-ancestors 'none'"
        );
    }
}
