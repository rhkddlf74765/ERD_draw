package com.example.ERD_generator.applicationlayer;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.applicationLayer.LineMapping;
import org.junit.jupiter.api.Test;

class LineMappingtest {

    @Test
    void createLineMapping() {
        Long workspaceId = 1L;
        int lineNum = 10;
        Long elementId = 20L;
        EntryType type = EntryType.ENTITY;

        LineMapping mapping = new LineMapping(workspaceId, lineNum, elementId, type);

        assertThat(mapping.getWorkspaceId()).isEqualTo(workspaceId);
        assertThat(mapping.getLineNumber()).isEqualTo(lineNum);
        assertThat(mapping.getElementId()).isEqualTo(elementId);
        assertThat(mapping.getElementType()).isEqualTo(type);
    }
}
