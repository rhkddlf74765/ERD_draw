package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 에디터 한 줄의 문자열 내용과 들여쓰기 깊이를 함께 보관하는 값 객체이다.
 * <p>
 * 문자열 내용은 null일 수 없고, 들여쓰기는 0 이상의 값만 허용한다.
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LineContent {

    @Column(name = "content", nullable = false)
    private String content;

    @Column(name = "indent", nullable = false)
    private int indent;

    /**
     * 유효한 라인 내용을 생성한다.
     *
     * @param content 라인 문자열
     * @param indent 들여쓰기 깊이
     */
    private LineContent(String content, int indent) {
        validateContent(content);
        validateIndent(indent);

        this.content = content;
        this.indent = indent;
    }

    /**
     * 라인 내용 값 객체를 생성한다.
     *
     * @param content 라인 문자열
     * @param indent 들여쓰기 깊이
     * @return 라인 내용 값 객체
     */
    public static LineContent of(String content, int indent) {
        return new LineContent(content, indent);
    }

    /**
     * 라인 문자열이 비어 있거나 공백뿐인지 확인한다.
     *
     * @return 빈 라인 여부
     */
    public boolean isBlank() {
        return content == null || content.isBlank();
    }

    /**
     * 라인 문자열이 null이 아닌지 검증한다.
     *
     * @param content 라인 문자열
     */
    private void validateContent(String content) {
        if (content == null) {
            throw new IllegalArgumentException("Line content must not be null.");
        }
    }

    /**
     * 들여쓰기 깊이가 음수가 아닌지 검증한다.
     *
     * @param indent 들여쓰기 깊이
     */
    private void validateIndent(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("Indent must not be negative.");
        }
    }

    /**
     * 라인 문자열과 들여쓰기 값이 모두 같은지 비교한다.
     *
     * @param o 비교 대상
     * @return 같은 값 객체인지 여부
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LineContent lineContent = (LineContent) o;
        return Objects.equals(content, lineContent.content) && Objects.equals(indent, lineContent.indent);
    }
}
