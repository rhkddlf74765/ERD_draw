package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * 프론트에서 전달되는 내용들을 하나로 묶어주는 클래스
 * 전달되는 최소한의 내용만 담는다.
 * <p>
 *     재사용하지 않고 새 값으로 교체되는 객체
 * </p>
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LineContent {

    @Column(name = "content", nullable = false)
    private String content;

    @Column(name = "indent", nullable = false)
    private int indent;

    private LineContent(String content, int indent) {
        validateContent(content);
        validateIndent(indent);

        this.content = content;
        this.indent = indent;
    }

    public static LineContent of(String content, int indent) {
        return new LineContent(content, indent);
    }

    public boolean isBlank() {
        return content == null || content.isBlank();
    }

    private void validateContent(String content) {
        if (content == null) {
            throw new IllegalArgumentException("라인 내용은 null일 수 없습니다.");
        }
    }

    private void validateIndent(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("들여쓰기는 음수일 수 없습니다.");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LineContent lineContent = (LineContent) o;
        return Objects.equals(content, lineContent.content) && Objects.equals(indent, lineContent.indent);
    }
}
