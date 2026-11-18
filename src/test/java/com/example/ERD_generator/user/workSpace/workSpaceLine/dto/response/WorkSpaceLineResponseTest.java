package com.example.ERD_generator.user.workSpace.workSpaceLine.dto.response;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("워크스페이스 라인 응답")
class WorkSpaceLineResponseTest {

    @Test
    @DisplayName("record exposes line response values")
    void record_exposesValues() {
        WorkSpaceLineResponse response = new WorkSpaceLineResponse(
                "line-1",
                2,
                1024L,
                "entity User",
                1,
                EntryType.ENTITY
        );

        assertThat(response.lineId()).isEqualTo("line-1");
        assertThat(response.lineNumber()).isEqualTo(2);
        assertThat(response.sortKey()).isEqualTo(1024L);
        assertThat(response.content()).isEqualTo("entity User");
        assertThat(response.indent()).isEqualTo(1);
        assertThat(response.elementType()).isEqualTo(EntryType.ENTITY);
    }
}
