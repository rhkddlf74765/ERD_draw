package com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("라인 저장 요청")
class UpsertLineRequestTest {

    @Test
    @DisplayName("record exposes upsert line request values")
    void record_exposesValues() {
        UpsertLineRequest request = new UpsertLineRequest("line-1", 2, "entity User", 1);

        assertThat(request.lineId()).isEqualTo("line-1");
        assertThat(request.lineNumber()).isEqualTo(2);
        assertThat(request.content()).isEqualTo("entity User");
        assertThat(request.indent()).isEqualTo(1);
    }

    @Test
    @DisplayName("hasSameContent compares content after trimming both values")
    void hasSameContent_comparesTrimmedValues() {
        UpsertLineRequest request = new UpsertLineRequest("line-1", 2, "  entity User  ", 1);

        assertThat(request.hasSameContent("entity User")).isTrue();
        assertThat(request.hasSameContent("entity Account")).isFalse();
    }

    @Test
    @DisplayName("hasSameContent treats null content as blank")
    void hasSameContent_treatsNullAsBlank() {
        UpsertLineRequest request = new UpsertLineRequest("line-1", 2, null, 1);

        assertThat(request.hasSameContent("   ")).isTrue();
    }
}
