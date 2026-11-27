package com.example.ERD_generator.controller;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

@UnitTest
@DisplayName("워크스페이스 API 응답")
class WorkSpaceControllerResponseTest {

    @Test
    @DisplayName("workspace response returns workspace metadata and empty line payload")
    void workspaceResponse_returnsWorkspaceMetadataAndEmptyLinePayload() {
        WorkSpace workSpace = WorkSpace.create(new WorkSpaceUpsertRequest("Workspace A", null, List.of()));
        workSpace.setSelected(true);
        ReflectionTestUtils.setField(workSpace, "createdAt", LocalDateTime.now());
        ReflectionTestUtils.setField(workSpace, "updatedAt", LocalDateTime.now());

        WorkSpaceResponse response = WorkSpaceResponse.full(workSpace, List.of());

        assertThat(response.name()).isEqualTo("Workspace A");
        assertThat(response.lines()).isEmpty();
        assertThat(response.selected()).isTrue();
        assertThat(response.sqlDialect()).isEqualTo("POSTGRESQL");
    }
}
