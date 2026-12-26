package com.example.ERD_generator.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("의견 종류")
class FeedbackTypeTest {

    @Test
    @DisplayName("화면이 보내는 소문자 이름을 종류로 바꾼다")
    void parsesLowerCaseName() {
        // when
        FeedbackType type = FeedbackType.from("page");

        // then
        assertThat(type).isEqualTo(FeedbackType.PAGE);
    }

    @Test
    @DisplayName("알 수 없는 종류 이름은 거부한다")
    void rejectsUnknownName() {
        // when & then
        assertThatThrownBy(() -> FeedbackType.from("spam"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
