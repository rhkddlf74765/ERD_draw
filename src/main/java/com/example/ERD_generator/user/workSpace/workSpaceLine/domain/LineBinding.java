package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

    @Column(name = "schema_element_id")
    private Long schemaElementId;

    @Enumerated(EnumType.STRING)
    @Column(name = "schema_element_type")
    private EntryType elementType;

    /**
     * 스키마 요소 연결 상태를 생성한다.
     *
     * @param schemaElementId 연결된 스키마 요소 id, 연결이 없으면 null
     * @param elementType 연결된 스키마 요소 타입, 연결이 없으면 EMPTY_SLOT
     */
    private LineBinding(Long schemaElementId, EntryType elementType) {
        this.schemaElementId = schemaElementId;
        this.elementType = elementType;
    }

    /**
     * 스키마 요소와 연결되지 않은 상태를 만든다.
     *
     * @return 비어 있는 라인 바인딩
     */
    public static LineBinding empty() {
        return new LineBinding(null, EntryType.EMPTY_SLOT);
    }

    /**
     * 스키마 요소와 연결된 상태를 만든다.
     *
     * @param schemaElementId 연결할 스키마 요소 id
     * @param elementType 연결할 스키마 요소 타입
     * @return 스키마 요소가 연결된 라인 바인딩
     */
    public static LineBinding bind(Long schemaElementId, EntryType elementType) {

        if (schemaElementId == null) {
            throw new IllegalArgumentException("schemaElementId is null");
        }
        if (elementType == null || elementType == EntryType.EMPTY_SLOT) {
            throw new IllegalArgumentException("invalid elementType");
        }

        return new LineBinding(schemaElementId, elementType);
    }

    /**
     * 스키마 요소가 연결되어 있는지 확인한다.
     *
     * @return 연결 여부
     */
    public boolean isBound() {
        return schemaElementId != null;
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
