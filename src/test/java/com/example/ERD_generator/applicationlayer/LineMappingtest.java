package com.example.ERD_generator.applicationlayer;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.applicationLayer.LineMapping;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

public class LineMappingtest {

    @Test
    @DisplayName("LineMapping 엔티티 생성 및 데이터 검증")
    void createLineMapping() {
        // given
        Long userId = 1L;
        int lineNum = 5;
        Long elementId = 100L;
        EntryType type = EntryType.ENTITY;

        // when
        LineMapping mapping = new LineMapping(userId, lineNum, elementId, type);

        // then
        assertThat(mapping.getUserId()).isEqualTo(userId);
        assertThat(mapping.getLineNumber()).isEqualTo(lineNum);
        assertThat(mapping.getElementId()).isEqualTo(elementId);
        assertThat(mapping.getElementType()).isEqualTo(type);
    }
}
