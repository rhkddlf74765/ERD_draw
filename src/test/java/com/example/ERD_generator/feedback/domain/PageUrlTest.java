package com.example.ERD_generator.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("의견을 보낸 화면 주소")
class PageUrlTest {

    @Test
    @DisplayName("앞뒤 공백을 지운 주소를 남긴다")
    void stripsSurroundingSpaces() {
        // when
        PageUrl pageUrl = PageUrl.from(" /docs/quick-start ");

        // then
        assertThat(pageUrl.value()).isEqualTo("/docs/quick-start");
    }

    @Test
    @DisplayName("주소가 없거나 공백뿐이면 거부한다")
    void rejectsMissing() {
        // when & then
        assertThatThrownBy(() -> PageUrl.from(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Page URL is required");
    }

    @Test
    @DisplayName("2048자를 넘는 주소는 자르지 않고 거부한다")
    void rejectsTooLong() {
        // given
        String raw = "/" + "a".repeat(PageUrl.MAX_LENGTH);

        // when & then
        assertThatThrownBy(() -> PageUrl.from(raw))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Page URL must be at most 2048 characters");
    }
}
