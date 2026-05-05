package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceResponse;
import com.example.ERD_generator.user.WorkSpace;
import com.example.ERD_generator.user.WorkSpaceLine;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkSpaceControllerResponseTest {

    @Test
    @DisplayName("workspace response는 중복 line number를 하나로 합쳐서 반환한다")
    void workspaceResponse_deduplicatesLinesByLineNumber() {
        WorkSpace workSpace = new WorkSpace("Workspace A", false);
        workSpace.addLine(new WorkSpaceLine(0, "Entity A", 0));
        workSpace.addLine(new WorkSpaceLine(0, "Entity A", 0));
        workSpace.addLine(new WorkSpaceLine(1, "Entity B", 0));

        WorkSpaceResponse response = WorkSpaceResponse.from(workSpace, List.of());

        assertThat(response.lines()).hasSize(2);
        assertThat(response.lines().get(0).lineNumber()).isEqualTo(0);
        assertThat(response.lines().get(0).content()).isEqualTo("Entity A");
        assertThat(response.lines().get(1).lineNumber()).isEqualTo(1);
        assertThat(response.lines().get(1).content()).isEqualTo("Entity B");
    }
}
