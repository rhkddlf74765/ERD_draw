package com.example.ERD_generator.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("의견 내용")
class FeedbackMessageTest {

    @Test
    @DisplayName("앞뒤 공백을 지운 내용을 남긴다")
    void stripsSurroundingSpaces() {
        // when
        FeedbackMessage message = FeedbackMessage.from("  SQL is empty  ");

        // then
        assertThat(message.valueOr("-")).isEqualTo("SQL is empty");
    }

    @Test
    @DisplayName("공백뿐인 내용은 내용이 없는 것으로 본다")
    void treatsBlankAsAbsent() {
        // when
        FeedbackMessage message = FeedbackMessage.from("   ");

        // then
        assertThat(message.isEmpty()).isTrue();
        assertThat(message.valueOr("(없음)")).isEqualTo("(없음)");
    }

    @Test
    @DisplayName("5000자인 내용은 받는다")
    void acceptsMaxLength() {
        // when
        FeedbackMessage message = FeedbackMessage.from("a".repeat(FeedbackMessage.MAX_LENGTH));

        // then
        assertThat(message.isEmpty()).isFalse();
    }

    @Test
    @DisplayName("5000자를 넘는 내용은 자르지 않고 거부한다")
    void rejectsTooLong() {
        // given
        String raw = "a".repeat(FeedbackMessage.MAX_LENGTH + 1);

        // when & then
        assertThatThrownBy(() -> FeedbackMessage.from(raw))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Message must be at most 5000 characters");
    }
}
