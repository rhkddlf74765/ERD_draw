package com.example.ERD_generator.user.workSpace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.LineContent;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.LineGapSortKeyPolicy;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKey;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKeyPolicy;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorkSpaceTest {

    private final SortKeyPolicy sortKeyPolicy = new LineGapSortKeyPolicy();

    @Test
    @DisplayName("create initializes diagrams and one blank line")
    void create_initializesDiagramsAndBlankLine() {
        WorkSpace workSpace = WorkSpace.create("Workspace A", sortKeyPolicy);

        assertThat(workSpace.getErdDiagram()).isNotNull();
        assertThat(workSpace.getRelationalDiagram()).isNotNull();
        assertThat(workSpace.getOrderedLines()).hasSize(1);

        WorkSpaceLine initialLine = workSpace.getOrderedLines().getFirst();
        assertThat(initialLine.getWorkSpace()).isSameAs(workSpace);
        assertThat(initialLine.isBlank()).isTrue();
        assertThat(initialLine.isUnbound()).isTrue();
        assertThat(initialLine.getSortKey().getValue()).isZero();
    }

    @Test
    @DisplayName("findLineByLineId returns matching line")
    void findLineByLineId_returnsMatchingLine() {
        WorkSpace workSpace = emptyWorkspace();
        WorkSpaceLine first = line(workSpace, "entity A", 0, 0L);
        WorkSpaceLine second = line(workSpace, "entity B", 1, 1024L);

        workSpace.addLine(first);
        workSpace.addLine(second);

        assertThat(workSpace.findLineByLineId(second.getLineId())).isSameAs(second);
    }

    @Test
    @DisplayName("findLineByLineId throws when line does not exist")
    void findLineByLineId_throwsWhenMissing() {
        WorkSpace workSpace = emptyWorkspace();

        assertThatThrownBy(() -> workSpace.findLineByLineId("missing-line-id"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("findNextLine returns the next line by sort key")
    void findNextLine_returnsNextLineBySortKey() {
        WorkSpace workSpace = emptyWorkspace();
        WorkSpaceLine first = line(workSpace, "entity A", 0, 0L);
        WorkSpaceLine second = line(workSpace, "entity B", 0, 1024L);
        WorkSpaceLine third = line(workSpace, "entity C", 0, 2048L);

        workSpace.addLine(second);
        workSpace.addLine(third);
        workSpace.addLine(first);

        assertThat(workSpace.findNextLine(first)).isSameAs(second);
        assertThat(workSpace.findNextLine(second)).isSameAs(third);
        assertThat(workSpace.findNextLine(third)).isNull();
    }

    @Test
    @DisplayName("findNextLine rejects null target")
    void findNextLine_rejectsNullTarget() {
        WorkSpace workSpace = emptyWorkspace();

        assertThatThrownBy(() -> workSpace.findNextLine(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("getOrderedLines returns lines sorted by sort key")
    void getOrderedLines_returnsLinesSortedBySortKey() {
        WorkSpace workSpace = emptyWorkspace();
        WorkSpaceLine last = line(workSpace, "entity C", 2, 2048L);
        WorkSpaceLine first = line(workSpace, "entity A", 0, 0L);
        WorkSpaceLine middle = line(workSpace, "entity B", 1, 1024L);

        workSpace.addLine(last);
        workSpace.addLine(first);
        workSpace.addLine(middle);

        assertThat(workSpace.getOrderedLines())
                .extracting(
                        line -> line.getLineContent().getContent(),
                        line -> line.getLineContent().getIndent(),
                        line -> line.getSortKey().getValue()
                )
                .containsExactly(
                        Tuple.tuple("entity A", 0, 0L),
                        Tuple.tuple("entity B", 1, 1024L),
                        Tuple.tuple("entity C", 2, 2048L)
                );
    }

    @Test
    @DisplayName("rebalanceLines reassigns sequential sort keys in current order")
    void rebalanceLines_reassignsSequentialSortKeysInCurrentOrder() {
        WorkSpace workSpace = emptyWorkspace();
        WorkSpaceLine first = line(workSpace, "entity A", 0, 500L);
        WorkSpaceLine second = line(workSpace, "entity B", 1, 900L);
        WorkSpaceLine third = line(workSpace, "entity C", 2, 3000L);

        workSpace.addLine(third);
        workSpace.addLine(first);
        workSpace.addLine(second);

        workSpace.rebalanceLines(sortKeyPolicy);

        assertThat(workSpace.getOrderedLines())
                .extracting(
                        line -> line.getLineContent().getContent(),
                        line -> line.getSortKey().getValue()
                )
                .containsExactly(
                        Tuple.tuple("entity A", 0L),
                        Tuple.tuple("entity B", 1024L),
                        Tuple.tuple("entity C", 2048L)
                );
    }

    @Test
    @DisplayName("deleteLine removes only the requested line")
    void deleteLine_removesOnlyRequestedLine() {
        WorkSpace workSpace = emptyWorkspace();
        WorkSpaceLine first = line(workSpace, "entity A", 0, 0L);
        WorkSpaceLine second = line(workSpace, "entity B", 0, 1024L);

        workSpace.addLine(first);
        workSpace.addLine(second);

        workSpace.deleteLine(first);

        assertThat(workSpace.getOrderedLines()).containsExactly(second);
    }

    private WorkSpace emptyWorkspace() {
        WorkSpace workSpace = WorkSpace.create("Workspace A", sortKeyPolicy);
        workSpace.deleteLine(workSpace.getOrderedLines().getFirst());
        return workSpace;
    }

    private WorkSpaceLine line(WorkSpace workSpace, String content, int indent, long sortKeyValue) {
        return WorkSpaceLine.create(
                workSpace,
                LineContent.of(content, indent),
                SortKey.of(sortKeyValue)
        );
    }
}
