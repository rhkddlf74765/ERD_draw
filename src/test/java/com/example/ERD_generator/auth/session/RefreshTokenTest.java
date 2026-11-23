package com.example.ERD_generator.auth.session;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("Refresh 토큰")
class RefreshTokenTest {

    @Test
    @DisplayName("생성한 토큰의 원문을 다시 해석하면 같은 세션과 해시를 얻는다")
    void parsesGeneratedToken() {
        // given
        RefreshToken token = RefreshToken.generate();

        // when
        RefreshToken parsed = RefreshToken.parse(token.value()).orElseThrow();

        // then
        assertThat(parsed.sessionId()).isEqualTo(token.sessionId());
        assertThat(parsed.hash()).isEqualTo(token.hash());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "not-a-token",
            "11111111-1111-1111-1111-111111111111",
            "11111111-1111-1111-1111-111111111111.short",
            "11111111-1111-1111-1111-111111111111.AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA!",
            "../../etc.AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
    })
    @DisplayName("형식이 맞지 않는 값은 토큰으로 해석하지 않는다")
    void rejectsMalformedValue(String value) {
        // when & then
        assertThat(RefreshToken.parse(value)).isEmpty();
    }

    @Test
    @DisplayName("다음 토큰은 세션이 같고 난수와 해시가 다르다")
    void nextKeepsSessionAndChangesSecret() {
        // given
        RefreshToken token = RefreshToken.generate();

        // when
        RefreshToken next = token.next();

        // then
        assertThat(next.sessionId()).isEqualTo(token.sessionId());
        assertThat(next.hash()).isNotEqualTo(token.hash());
    }

    @Test
    @DisplayName("해시에는 토큰 원문이 포함되지 않는다")
    void hashDoesNotContainSecret() {
        // given
        RefreshToken token = RefreshToken.generate();
        String secret = token.value().substring(token.sessionId().length() + 1);

        // when
        String hash = token.hash();

        // then
        assertThat(hash).hasSize(64).doesNotContain(secret);
    }

    @Test
    @DisplayName("문자열로 출력해도 토큰 난수가 드러나지 않는다")
    void toStringHidesSecret() {
        // given
        RefreshToken token = RefreshToken.generate();
        String secret = token.value().substring(token.sessionId().length() + 1);

        // when
        String printed = token.toString();

        // then
        assertThat(printed).doesNotContain(secret);
    }
}
