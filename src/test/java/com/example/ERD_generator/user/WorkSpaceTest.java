package com.example.ERD_generator.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorkSpaceTest {

    @Test
    @DisplayName("initializeDiagrams creates and binds diagrams")
    void initializeDiagrams_createsAndBindsDiagrams() {
        WorkSpace workSpace = new WorkSpace("Workspace A", false);

        workSpace.initializeDiagrams();

        assertThat(workSpace.getErdDiagram()).isNotNull();
        assertThat(workSpace.getRelationalDiagram()).isNotNull();
        assertThat(workSpace.getErdDiagram().getWorkspace()).isSameAs(workSpace);
        assertThat(workSpace.getRelationalDiagram().getWorkspace()).isSameAs(workSpace);
    }

    @Test
    @DisplayName("replaceLines reuses existing lines and updates content")
    void replaceLines_reusesExistingLines() {
        WorkSpace workSpace = new WorkSpace("Workspace A", false);
        WorkSpaceLine existing = new WorkSpaceLine(0, "Entity A", 0);
        workSpace.addLine(existing);

        workSpace.replaceLines(List.of(new WorkSpaceLine(0, "Entity B", 2)));

        assertThat(workSpace.getLines()).hasSize(1);
        assertThat(workSpace.getLines().getFirst()).isSameAs(existing);
        assertThat(existing.getContent()).isEqualTo("Entity B");
        assertThat(existing.getIndent()).isEqualTo(2);
        assertThat(existing.getWorkSpace()).isSameAs(workSpace);
    }

    @Test
    @DisplayName("replaceLines appends additional lines in line order")
    void replaceLines_appendsAdditionalLines() {
        WorkSpace workSpace = new WorkSpace("Workspace A", false);
        workSpace.addLine(new WorkSpaceLine(0, "Entity A", 0));

        workSpace.replaceLines(List.of(
                new WorkSpaceLine(0, "Entity A", 0),
                new WorkSpaceLine(1, "Entity B", 1)
        ));

        assertThat(workSpace.getLines())
                .extracting(WorkSpaceLine::getLineNumber, WorkSpaceLine::getContent, WorkSpaceLine::getIndent)
                .containsExactly(
                        Tuple.tuple(0, "Entity A", 0),
                        Tuple.tuple(1, "Entity B", 1)
                );
        assertThat(workSpace.getLines()).allMatch(line -> line.getWorkSpace() == workSpace);
    }

    @Test
    @DisplayName("replaceLines clears lines when input is empty")
    void replaceLines_emptyInput_clearsLines() {
        WorkSpace workSpace = new WorkSpace("Workspace A", false);
        workSpace.addLine(new WorkSpaceLine(0, "Entity A", 0));

        workSpace.replaceLines(List.of());

        assertThat(workSpace.getLines()).isEmpty();
    }
}
