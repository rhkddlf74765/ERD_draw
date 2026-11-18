package com.example.ERD_generator.user.workSpace.workSpaceLine.domain;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("워크스페이스 라인")
class WorkSpaceLineTest {

    @Test
    @DisplayName("create initializes line id, workspace id, content, sort key and empty binding")
    void create_initializesLineState() {
        LineContent lineContent = LineContent.of("entity A", 1);
        SortKey sortKey = SortKey.of(1024L);

        WorkSpaceLine line = WorkSpaceLine.create(1L, lineContent, sortKey);

        assertThat(line.getLineId()).isNotBlank();
        assertThat(line.getWorkSpaceId()).isEqualTo(1L);
        assertThat(line.getLineContent()).isEqualTo(lineContent);
        assertThat(line.getSortKey()).isEqualTo(sortKey);
        assertThat(line.isUnbound()).isTrue();
        assertThat(line.isBlank()).isFalse();
        assertThat(line.getContent()).isEqualTo("entity A");
        assertThat(line.getIndent()).isEqualTo(1);
        assertThat(line.getSchemaElementId()).isNull();
        assertThat(line.getElementType()).isEqualTo(EntryType.EMPTY_SLOT);
    }

    @Test
    @DisplayName("blank creates an empty unbound line")
    void blank_createsEmptyLine() {
        WorkSpaceLine line = WorkSpaceLine.blank(1L, SortKey.initial());

        assertThat(line.isBlank()).isTrue();
        assertThat(line.isUnbound()).isTrue();
        assertThat(line.getLineContent().getContent()).isEmpty();
        assertThat(line.getLineContent().getIndent()).isZero();
    }

    @Test
    @DisplayName("create rejects invalid constructor arguments")
    void create_rejectsInvalidArguments() {
        assertThatThrownBy(() -> WorkSpaceLine.create(null, LineContent.of("a", 0), SortKey.initial()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WorkSpaceLine.create(1L, null, SortKey.initial()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WorkSpaceLine.create(1L, LineContent.of("a", 0), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("updateContent replaces line content")
    void updateContent_replacesLineContent() {
        WorkSpaceLine line = WorkSpaceLine.blank(1L, SortKey.initial());
        LineContent updated = LineContent.of("entity B", 2);

        line.updateContent(updated);

        assertThat(line.getLineContent()).isEqualTo(updated);
        assertThat(line.hasSameContent(updated)).isTrue();
        assertThat(line.getContent()).isEqualTo("entity B");
        assertThat(line.getIndent()).isEqualTo(2);
    }

    @Test
    @DisplayName("updateContent rejects null")
    void updateContent_rejectsNull() {
        WorkSpaceLine line = WorkSpaceLine.blank(1L, SortKey.initial());

        assertThatThrownBy(() -> line.updateContent(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("changeSortKey replaces sort key")
    void changeSortKey_replacesSortKey() {
        WorkSpaceLine line = WorkSpaceLine.blank(1L, SortKey.initial());
        SortKey changed = SortKey.of(2048L);

        line.changeSortKey(changed);

        assertThat(line.getSortKey()).isEqualTo(changed);
    }

    @Test
    @DisplayName("changeSortKey rejects null")
    void changeSortKey_rejectsNull() {
        WorkSpaceLine line = WorkSpaceLine.blank(1L, SortKey.initial());

        assertThatThrownBy(() -> line.changeSortKey(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("bind and unbind change binding state")
    void bindAndUnbind_changeBindingState() {
        WorkSpaceLine line = WorkSpaceLine.blank(1L, SortKey.initial());

        line.bind(10L, EntryType.ENTITY);

        assertThat(line.isBound()).isTrue();
        assertThat(line.isUnbound()).isFalse();
        assertThat(line.getSchemaElementId()).isEqualTo(10L);
        assertThat(line.getElementType()).isEqualTo(EntryType.ENTITY);

        line.unbind();

        assertThat(line.isUnbound()).isTrue();
        assertThat(line.getSchemaElementId()).isNull();
        assertThat(line.getElementType()).isEqualTo(EntryType.EMPTY_SLOT);
    }

    @Test
    @DisplayName("bind rejects invalid schema element binding info")
    void bind_rejectsNull() {
        WorkSpaceLine line = WorkSpaceLine.blank(1L, SortKey.initial());

        assertThatThrownBy(() -> line.bind(null, EntryType.ENTITY))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> line.bind(1L, EntryType.EMPTY_SLOT))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
