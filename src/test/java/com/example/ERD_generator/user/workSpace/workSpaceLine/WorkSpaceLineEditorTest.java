package com.example.ERD_generator.user.workSpace.workSpaceLine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.LineContent;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.exception.RebalncingRequiredException;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKey;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKeyPolicy;
import java.util.List;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkSpaceLineEditorTest {

    private static final Long WORKSPACE_ID = 1L;

    @Mock
    private SortKeyPolicy sortKeyPolicy;

    @Mock
    private WorkSpaceLineRepository lineRepository;

    private WorkSpaceLineEditor editor;


    @Test
    @DisplayName("initializeLines creates initial blank line when workspace has no line")
    void initializeLines_createsInitialBlankLine() {
        when(lineRepository.countByWorkSpaceId(WORKSPACE_ID)).thenReturn(0L);
        when(sortKeyPolicy.initialKey()).thenReturn(SortKey.initial());
        when(lineRepository.save(any(WorkSpaceLine.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WorkSpaceLine line = editor.initializeLines(WORKSPACE_ID);

        assertThat(line.getWorkSpaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(line.isBlank()).isTrue();
        assertThat(line.getSortKey().getValue()).isZero();
        verify(lineRepository).save(line);
    }

    @Test
    @DisplayName("initializeLines rejects workspace that already has lines")
    void initializeLines_rejectsWorkspaceThatAlreadyHasLines() {
        when(lineRepository.countByWorkSpaceId(WORKSPACE_ID)).thenReturn(1L);

        assertThatThrownBy(() -> editor.initializeLines(WORKSPACE_ID))
                .isInstanceOf(IllegalStateException.class);

        verify(lineRepository, never()).save(any());
    }

    @Test
    @DisplayName("insertEmptySlotAfter inserts after target when there is no next line")
    void insertEmptySlotAfter_insertsAfterTargetWithoutNextLine() {
        WorkSpaceLine targetLine = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.of(1024L));
        SortKey generatedSortKey = SortKey.of(2048L);
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, targetLine.getLineId()))
                .thenReturn(Optional.of(targetLine));
        when(lineRepository.findNextLine(WORKSPACE_ID, 1024L)).thenReturn(Optional.empty());
        when(sortKeyPolicy.generateBetween(targetLine.getSortKey(), null)).thenReturn(generatedSortKey);
        when(lineRepository.save(any(WorkSpaceLine.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WorkSpaceLine insertedLine = editor.insertEmptySlotAfter(WORKSPACE_ID, targetLine.getLineId());

        assertThat(insertedLine.getWorkSpaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(insertedLine.getSortKey()).isEqualTo(generatedSortKey);
        assertThat(insertedLine.isBlank()).isTrue();
    }

    @Test
    @DisplayName("insertEmptySlotAfter inserts between target and next line")
    void insertEmptySlotAfter_insertsBetweenTargetAndNextLine() {
        WorkSpaceLine targetLine = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.of(0L));
        WorkSpaceLine nextLine = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.of(1024L));
        SortKey generatedSortKey = SortKey.of(512L);
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, targetLine.getLineId()))
                .thenReturn(Optional.of(targetLine));
        when(lineRepository.findNextLine(WORKSPACE_ID, 0L)).thenReturn(Optional.of(nextLine));
        when(sortKeyPolicy.generateBetween(targetLine.getSortKey(), nextLine.getSortKey()))
                .thenReturn(generatedSortKey);
        when(lineRepository.save(any(WorkSpaceLine.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WorkSpaceLine insertedLine = editor.insertEmptySlotAfter(WORKSPACE_ID, targetLine.getLineId());

        assertThat(insertedLine.getSortKey()).isEqualTo(generatedSortKey);
    }

    @Test
    @DisplayName("insertEmptySlotAfter rebalances and retries when sort key gap is exhausted")
    void insertEmptySlotAfter_rebalancesAndRetriesWhenGapIsExhausted() {
        WorkSpaceLine targetLine = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.of(0L));
        WorkSpaceLine nextLine = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.of(1L));
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, targetLine.getLineId()))
                .thenReturn(Optional.of(targetLine));
        when(lineRepository.findNextLine(WORKSPACE_ID, 0L)).thenReturn(Optional.of(nextLine));
        when(lineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(WORKSPACE_ID))
                .thenReturn(List.of(targetLine, nextLine));
        when(sortKeyPolicy.generateRebalancedKeys(2)).thenReturn(List.of(SortKey.of(0L), SortKey.of(1024L)));
        when(sortKeyPolicy.generateBetween(any(SortKey.class), any(SortKey.class)))
                .thenThrow(new RebalncingRequiredException())
                .thenReturn(SortKey.of(512L));
        when(lineRepository.save(any(WorkSpaceLine.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WorkSpaceLine insertedLine = editor.insertEmptySlotAfter(WORKSPACE_ID, targetLine.getLineId());

        assertThat(nextLine.getSortKey().getValue()).isEqualTo(1024L);
        assertThat(insertedLine.getSortKey().getValue()).isEqualTo(512L);
    }

    @Test
    @DisplayName("insertEmptySlotAfter rejects missing target line")
    void insertEmptySlotAfter_rejectsMissingTargetLine() {
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, "missing"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> editor.insertEmptySlotAfter(WORKSPACE_ID, "missing"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("insertEmptySlotAfter accepts target line entity overload")
    void insertEmptySlotAfter_acceptsTargetLineEntityOverload() {
        WorkSpaceLine targetLine = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.of(1024L));
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, targetLine.getLineId()))
                .thenReturn(Optional.of(targetLine));
        when(lineRepository.findNextLine(WORKSPACE_ID, 1024L)).thenReturn(Optional.empty());
        when(sortKeyPolicy.generateBetween(targetLine.getSortKey(), null)).thenReturn(SortKey.of(2048L));
        when(lineRepository.save(any(WorkSpaceLine.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WorkSpaceLine insertedLine = editor.insertEmptySlotAfter(WORKSPACE_ID, targetLine);

        assertThat(insertedLine.getSortKey().getValue()).isEqualTo(2048L);
    }

    @Test
    @DisplayName("insertEmptySlotAfter entity overload rejects null")
    void insertEmptySlotAfter_entityOverloadRejectsNull() {
        assertThatThrownBy(() -> editor.insertEmptySlotAfter(WORKSPACE_ID, (WorkSpaceLine) null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("updateLineContent updates line when content differs")
    void updateLineContent_updatesWhenContentDiffers() {
        WorkSpaceLine line = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.initial());
        LineContent newContent = LineContent.of("entity User", 1);
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, line.getLineId()))
                .thenReturn(Optional.of(line));

        editor.updateLineContent(WORKSPACE_ID, line.getLineId(), newContent);

        assertThat(line.getLineContent()).isEqualTo(newContent);
    }

    @Test
    @DisplayName("updateLineContent does nothing when content is same")
    void updateLineContent_doesNothingWhenContentIsSame() {
        LineContent content = LineContent.of("entity User", 1);
        WorkSpaceLine line = WorkSpaceLine.create(WORKSPACE_ID, content, SortKey.initial());
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, line.getLineId()))
                .thenReturn(Optional.of(line));

        editor.updateLineContent(WORKSPACE_ID, line.getLineId(), content);

        assertThat(line.getLineContent()).isSameAs(content);
    }

    @Test
    @DisplayName("saveLineContent updates managed line content")
    void saveLineContent_updatesLineContent() {
        WorkSpaceLine line = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.initial());

        editor.saveLineContent(line, "entity User", 2);

        assertThat(line.getContent()).isEqualTo("entity User");
        assertThat(line.getIndent()).isEqualTo(2);
    }

    @Test
    @DisplayName("saveLineContent rejects null line")
    void saveLineContent_rejectsNullLine() {
        assertThatThrownBy(() -> editor.saveLineContent(null, "entity User", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("attachSchemaElement binds schema element")
    void attachSchemaElement_bindsSchemaElement() {
        WorkSpaceLine line = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.initial());
        EntityType entityType = new EntityType("User", WORKSPACE_ID);

        editor.attachSchemaElement(line, entityType);

        assertThat(line.getSchemaElement()).isSameAs(entityType);
        assertThat(line.getElementType()).isEqualTo(EntryType.ENTITY);
    }

    @Test
    @DisplayName("detachSchemaElement unbinds line")
    void detachSchemaElement_unbindsLine() {
        WorkSpaceLine line = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.initial());
        line.bind(new EntityType("User", WORKSPACE_ID));

        editor.detachSchemaElement(line);

        assertThat(line.isUnbound()).isTrue();
    }

    @Test
    @DisplayName("attachSchemaElement rejects null line")
    void attachSchemaElement_rejectsNullLine() {
        assertThatThrownBy(() -> editor.attachSchemaElement(null, new EntityType("User", WORKSPACE_ID)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("detachSchemaElement rejects null line")
    void detachSchemaElement_rejectsNullLine() {
        assertThatThrownBy(() -> editor.detachSchemaElement(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("deleteLine deletes target and does not create blank line when lines remain")
    void deleteLine_deletesTargetWhenLinesRemain() {
        WorkSpaceLine line = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.initial());
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, line.getLineId()))
                .thenReturn(Optional.of(line));
        when(lineRepository.countByWorkSpaceId(WORKSPACE_ID)).thenReturn(1L);

        editor.deleteLine(WORKSPACE_ID, line.getLineId());

        verify(lineRepository).delete(line);
        verify(lineRepository).flush();
        verify(lineRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteLine creates blank line when deletion leaves workspace empty")
    void deleteLine_createsBlankLineWhenWorkspaceBecomesEmpty() {
        WorkSpaceLine line = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.initial());
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, line.getLineId()))
                .thenReturn(Optional.of(line));
        when(lineRepository.countByWorkSpaceId(WORKSPACE_ID)).thenReturn(0L);
        when(sortKeyPolicy.initialKey()).thenReturn(SortKey.initial());

        editor.deleteLine(WORKSPACE_ID, line.getLineId());

        ArgumentCaptor<WorkSpaceLine> captor = ArgumentCaptor.forClass(WorkSpaceLine.class);
        verify(lineRepository).save(captor.capture());
        assertThat(captor.getValue().getWorkSpaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(captor.getValue().isBlank()).isTrue();
    }

    @Test
    @DisplayName("deleteLine accepts line entity overload")
    void deleteLine_acceptsLineEntityOverload() {
        WorkSpaceLine line = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.initial());
        when(lineRepository.findByWorkSpaceIdAndLineId(WORKSPACE_ID, line.getLineId()))
                .thenReturn(Optional.of(line));
        when(lineRepository.countByWorkSpaceId(WORKSPACE_ID)).thenReturn(1L);

        editor.deleteLine(line);

        verify(lineRepository).delete(line);
    }

    @Test
    @DisplayName("deleteLine entity overload rejects null")
    void deleteLine_entityOverloadRejectsNull() {
        assertThatThrownBy(() -> editor.deleteLine((WorkSpaceLine) null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("deleteLines returns when input is null or empty")
    void deleteLines_returnsWhenInputIsNullOrEmpty() {
        editor.deleteLines(WORKSPACE_ID, null);
        editor.deleteLines(WORKSPACE_ID, List.of());

        verifyNoInteractions(lineRepository);
    }

    @Test
    @DisplayName("deleteLines ignores null, blank and duplicated line ids")
    void deleteLines_normalizesLineIds() {
        when(lineRepository.countByWorkSpaceIdAndLineIdIn(WORKSPACE_ID, List.of("a", "b"))).thenReturn(2L);
        when(lineRepository.countByWorkSpaceId(WORKSPACE_ID)).thenReturn(3L);

        editor.deleteLines(WORKSPACE_ID, Arrays.asList("a", null, "", " ", "a", "b"));

        verify(lineRepository).deleteByWorkSpaceIdAndLineIdIn(WORKSPACE_ID, List.of("a", "b"));
        verify(lineRepository).flush();
    }

    @Test
    @DisplayName("deleteLines rejects missing or foreign line ids")
    void deleteLines_rejectsMissingOrForeignLineIds() {
        when(lineRepository.countByWorkSpaceIdAndLineIdIn(WORKSPACE_ID, List.of("a", "b"))).thenReturn(1L);

        assertThatThrownBy(() -> editor.deleteLines(WORKSPACE_ID, List.of("a", "b")))
                .isInstanceOf(IllegalArgumentException.class);

        verify(lineRepository, never()).deleteByWorkSpaceIdAndLineIdIn(any(), any());
    }

    @Test
    @DisplayName("deleteLines rejects deleting all lines")
    void deleteLines_rejectsDeletingAllLines() {
        when(lineRepository.countByWorkSpaceIdAndLineIdIn(WORKSPACE_ID, List.of("a", "b"))).thenReturn(2L);
        when(lineRepository.countByWorkSpaceId(WORKSPACE_ID)).thenReturn(2L);

        assertThatThrownBy(() -> editor.deleteLines(WORKSPACE_ID, List.of("a", "b")))
                .isInstanceOf(IllegalArgumentException.class);

        verify(lineRepository, never()).deleteByWorkSpaceIdAndLineIdIn(any(), any());
    }

    @Test
    @DisplayName("rebalanceLines assigns generated sort keys to ordered lines")
    void rebalanceLines_assignsGeneratedSortKeys() {
        WorkSpaceLine first = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.of(100L));
        WorkSpaceLine second = WorkSpaceLine.blank(WORKSPACE_ID, SortKey.of(101L));
        when(lineRepository.findAllByWorkSpaceIdOrderBySortKeyAsc(WORKSPACE_ID))
                .thenReturn(List.of(first, second));
        when(sortKeyPolicy.generateRebalancedKeys(2)).thenReturn(List.of(SortKey.of(0L), SortKey.of(1024L)));

        editor.rebalanceLines(WORKSPACE_ID);

        assertThat(first.getSortKey().getValue()).isZero();
        assertThat(second.getSortKey().getValue()).isEqualTo(1024L);
    }
}
