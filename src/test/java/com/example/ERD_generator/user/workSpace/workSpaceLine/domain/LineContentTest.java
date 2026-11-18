package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("라인 내용")
class LineContentTest {

    @Test
    @DisplayName("of creates line content with content and indent")
    void of_createsLineContent() {
        LineContent lineContent = LineContent.of("entity User", 2);

        assertThat(lineContent.getContent()).isEqualTo("entity User");
        assertThat(lineContent.getIndent()).isEqualTo(2);
        assertThat(lineContent.isBlank()).isFalse();
    }

    @Test
    @DisplayName("isBlank returns true when content is blank")
    void isBlank_returnsTrueWhenContentIsBlank() {
        assertThat(LineContent.of("", 0).isBlank()).isTrue();
        assertThat(LineContent.of("   ", 0).isBlank()).isTrue();
    }

    @Test
    @DisplayName("of rejects null content")
    void of_rejectsNullContent() {
        assertThatThrownBy(() -> LineContent.of(null, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("of rejects negative indent")
    void of_rejectsNegativeIndent() {
        assertThatThrownBy(() -> LineContent.of("entity User", -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("equals compares content and indent")
    void equals_comparesContentAndIndent() {
        LineContent first = LineContent.of("entity User", 1);
        LineContent same = LineContent.of("entity User", 1);
        LineContent differentContent = LineContent.of("entity Order", 1);
        LineContent differentIndent = LineContent.of("entity User", 2);

        assertThat(first).isEqualTo(same);
        assertThat(first).isNotEqualTo(differentContent);
        assertThat(first).isNotEqualTo(differentIndent);
        assertThat(first).isNotEqualTo("entity User");
    }
}
