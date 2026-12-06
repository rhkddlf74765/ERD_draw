package com.example.ERD_generator.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@UnitTest
@DisplayName("로그인 뒤 돌아갈 경로")
class ReturnPathTest {

    @Nested
    @DisplayName("받는 값")
    class Accepted {

        @ParameterizedTest
        @ValueSource(strings = {"/", "/index", "/workspace/select?start=practice", "/index?practice=start"})
        @DisplayName("같은 사이트의 화면 경로는 쿼리까지 그대로 쓴다")
        void keepsSameSitePath(String raw) {
            // given & when
            ReturnPath path = ReturnPath.of(raw);

            // then
            assertThat(path.value()).isEqualTo(raw);
        }
    }

    @Nested
    @DisplayName("받지 않는 값")
    class Rejected {

        @ParameterizedTest
        @ValueSource(strings = {"https://evil.example", "//evil.example", "/\\\\evil.example", "evil.example"})
        @DisplayName("다른 사이트로 해석될 수 있는 주소는 기본 경로로 바꾼다")
        void rejectsOtherSites(String raw) {
            // given & when
            ReturnPath path = ReturnPath.of(raw);

            // then
            assertThat(path.value()).isEqualTo(ReturnPath.DEFAULT_PATH);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @DisplayName("값이 없으면 기본 경로를 쓴다")
        void defaultsWhenMissing(String raw) {
            // given & when
            ReturnPath path = ReturnPath.of(raw);

            // then
            assertThat(path.value()).isEqualTo(ReturnPath.DEFAULT_PATH);
        }

        @ParameterizedTest
        @ValueSource(strings = {"/index\r\nSet-Cookie: x=1", "/index?{x}"})
        @DisplayName("제어 문자나 중괄호가 있으면 기본 경로로 바꾼다")
        void rejectsControlCharsAndBraces(String raw) {
            // given & when
            ReturnPath path = ReturnPath.of(raw);

            // then
            assertThat(path.value()).isEqualTo(ReturnPath.DEFAULT_PATH);
        }

        @ParameterizedTest
        @ValueSource(strings = {"/login", "/login?error", "/signup", "/api/auth/me"})
        @DisplayName("로그인·회원가입 화면이나 API는 기본 경로로 바꾼다")
        void rejectsAuthPagesAndApi(String raw) {
            // given & when
            ReturnPath path = ReturnPath.of(raw);

            // then
            assertThat(path.value()).isEqualTo(ReturnPath.DEFAULT_PATH);
        }
    }

    @Test
    @DisplayName("쿼리 파라미터 값으로 넣을 때 &와 =를 인코딩한다")
    void encodesForQueryParam() {
        // given
        ReturnPath path = ReturnPath.of("/index?a=1&b=2");

        // when
        String encoded = path.encoded();

        // then
        assertThat(encoded).isEqualTo("/index?a%3D1%26b%3D2");
    }
}
