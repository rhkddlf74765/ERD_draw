package com.example.ERD_generator.controller.docs;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@UnitTest
@DisplayName("문서 그림 파일 확인")
class DocsImagesTest {

    private final DocsImages docsImages = new DocsImages();

    @Test
    @DisplayName("아직 넣지 않은 그림은 없다고 답한다")
    void missingImageDoesNotExist() {
        // when & then
        assertThat(docsImages.exists("not-made-yet.svg")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"../application.properties", "Upper.svg", "image.html", "a/b.svg", ""})
    @DisplayName("그림 파일명 형식이 아니면 찾지 않고 없다고 답한다")
    void rejectsNamesOutsideImageFolder(String fileName) {
        // when & then
        assertThat(docsImages.exists(fileName)).isFalse();
    }
}
