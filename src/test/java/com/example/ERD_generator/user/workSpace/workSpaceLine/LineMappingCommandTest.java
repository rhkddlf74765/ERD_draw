package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("라인 매핑 명령")
class LineMappingCommandTest {

    @Test
    @DisplayName("record exposes workspace, content, line number and current element id")
    void record_exposesValues() {
        LineMappingCommand command = new LineMappingCommand(1L, "entity User", 3, 10L);

        assertThat(command.workspaceId()).isEqualTo(1L);
        assertThat(command.content()).isEqualTo("entity User");
        assertThat(command.lineNumber()).isEqualTo(3);
        assertThat(command.currentElementId()).isEqualTo(10L);
    }
}
