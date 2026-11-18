package com.example.ERD_generator.user.workSpace.workSpaceLine.dto;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("워크스페이스 라인 조회 행")
class WorkSpaceLineSliceRowTest {

    @Test
    @DisplayName("record exposes line slice projection values")
    void record_exposesValues() {
        WorkSpaceLineSliceRow row = new WorkSpaceLineSliceRow("line-1", 1024L, "entity User", 1);

        assertThat(row.lineId()).isEqualTo("line-1");
        assertThat(row.sortKey()).isEqualTo(1024L);
        assertThat(row.content()).isEqualTo("entity User");
        assertThat(row.indent()).isEqualTo(1);
    }
}
