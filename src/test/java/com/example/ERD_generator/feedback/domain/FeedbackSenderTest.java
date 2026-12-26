package com.example.ERD_generator.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("의견을 보낸 사람")
class FeedbackSenderTest {

    @Test
    @DisplayName("로그인한 회원이면 회원 번호를 남긴다")
    void keepsMemberId() {
        // when
        FeedbackSender sender = FeedbackSender.from(3L);

        // then
        assertThat(sender.userIdOr(null)).isEqualTo(3L);
        assertThat(sender.describe()).isEqualTo("회원 #3");
    }

    @Test
    @DisplayName("로그인하지 않았으면 비회원이고 회원 번호가 없다")
    void guestHasNoId() {
        // when
        FeedbackSender sender = FeedbackSender.from(null);

        // then
        assertThat(sender.userIdOr(-1L)).isEqualTo(-1L);
        assertThat(sender.describe()).isEqualTo("비회원");
    }

    @Test
    @DisplayName("같은 회원 번호면 같은 사람으로 본다")
    void equalByUserId() {
        // when & then
        assertThat(FeedbackSender.from(5L)).isEqualTo(FeedbackSender.from(5L));
        assertThat(FeedbackSender.from(null)).isEqualTo(FeedbackSender.restore(null));
        assertThat(FeedbackSender.from(5L)).isNotEqualTo(FeedbackSender.from(6L));
    }
}
