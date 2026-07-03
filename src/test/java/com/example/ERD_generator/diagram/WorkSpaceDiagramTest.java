package com.example.ERD_generator.diagram;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.ErdDiagram;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorkSpaceDiagramTest {

    @Test
    @DisplayName("create binds diagram to workspace id")
    void create_bindsDiagramToWorkspaceId() {
        ErdDiagram diagram = ErdDiagram.create(99L);

        assertThat(diagram.getWorkspaceId()).isEqualTo(99L);
        assertThat(diagram.getDiagramData().getNodes()).isEmpty();
        assertThat(diagram.getDiagramData().getEdges()).isEmpty();
    }

    @Test
    @DisplayName("create rejects null workspace id")
    void create_rejectsNullWorkspaceId() {
        assertThatThrownBy(() -> ErdDiagram.create(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("setDiagramData remains a placeholder")
    void setDiagramData_remainsPlaceholder() {
        ErdDiagram diagram = ErdDiagram.create(99L);

        assertThatThrownBy(() -> diagram.setDiagramData(DiagramData.empty()))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
