package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import jakarta.persistence.Embeddable;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 에디터 라인과 ERD 스키마 요소 사이의 연결 상태를 표현하는 값 객체이다.
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LineBinding {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schema_element_id")
    private SchemaElement schemaElement;

    /**
     * 스키마 요소 연결 상태를 생성한다.
     *
     * @param schemaElement 연결된 스키마 요소, 연결이 없으면 null
     */
    private LineBinding(SchemaElement schemaElement) {
        this.schemaElement = schemaElement;
    }

    /**
     * 스키마 요소와 연결되지 않은 상태를 만든다.
     *
     * @return 비어 있는 라인 바인딩
     */
    public static LineBinding empty() {
        return new LineBinding(null);
    }

    /**
     * 스키마 요소와 연결된 상태를 만든다.
     *
     * @param schemaElement 연결할 스키마 요소
     * @return 스키마 요소가 연결된 라인 바인딩
     */
    public static LineBinding bind(SchemaElement schemaElement) {

        if (schemaElement == null) {
            throw new IllegalArgumentException("schemaElement is null");
        }

        return new LineBinding(schemaElement);
    }

    /**
     * 스키마 요소가 연결되어 있는지 확인한다.
     *
     * @return 연결 여부
     */
    public boolean isBound() {
        return schemaElement != null;
    }

    /**
     * 스키마 요소가 연결되지 않았는지 확인한다.
     *
     * @return 미연결 여부
     */
    public boolean isUnbound() {
        return !isBound();
    }
}
