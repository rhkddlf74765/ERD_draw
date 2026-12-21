package com.example.ERD_generator.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.support.UnitTest;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("답장 이메일")
class ContactEmailTest {

    @Test
    @DisplayName("앞뒤 공백을 지운 주소를 남긴다")
    void stripsSurroundingSpaces() {
        // when
        Optional<ContactEmail> email = ContactEmail.from("  user@example.com ");

        // then
        assertThat(email).map(ContactEmail::value).contains("user@example.com");
    }

    @Test
    @DisplayName("비어 있으면 적지 않은 것으로 본다")
    void treatsBlankAsAbsent() {
        // when
        Optional<ContactEmail> email = ContactEmail.from(" ");

        // then
        assertThat(email).isEmpty();
    }

    @Test
    @DisplayName("형식이 맞지 않으면 거부한다")
    void rejectsInvalidFormat() {
        // when & then
        assertThatThrownBy(() -> ContactEmail.from("not-an-email"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Please enter a valid email address");
    }

    @Test
    @DisplayName("254자를 넘으면 형식이 맞아도 거부한다")
    void rejectsTooLong() {
        // given
        String raw = "a".repeat(ContactEmail.MAX_LENGTH) + "@example.com";

        // when & then
        assertThatThrownBy(() -> ContactEmail.from(raw))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
