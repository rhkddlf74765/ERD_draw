package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.support.TestWorkspaces;
import org.junit.jupiter.api.BeforeEach;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.LineContent;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.WorkSpaceLineSliceRow;
import com.example.ERD_generator.user.workSpace.workSpaceLine.sortkey.SortKey;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@DisplayName("워크스페이스 라인 저장소 (DB 연동)")
class WorkSpaceLineRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private WorkSpaceLineRepository repository;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    private Long workspaceId;

    private Long otherWorkspaceId;

    /**
     * 줄이 속할 작업 공간 두 개를 만든다. 다른 작업 공간의 줄이 섞이지 않는지 보려고 하나를 더 둔다.
     */
    @BeforeEach
    void setUp() {
        workspaceId = TestWorkspaces.create(entityManager);
        otherWorkspaceId = TestWorkspaces.create(entityManager);
    }

    @Test
    @DisplayName("countByWorkSpaceId counts only lines in requested workspace")
    void countByWorkSpaceId_countsOnlyRequestedWorkspace() {
        saveLine(workspaceId, "a", 0L, 0);
        saveLine(workspaceId, "b", 1024L, 0);
        saveLine(otherWorkspaceId, "c", 0L, 0);

        assertThat(repository.countByWorkSpaceId(workspaceId)).isEqualTo(2L);
        assertThat(repository.countByWorkSpaceId(otherWorkspaceId)).isEqualTo(1L);
    }

    @Test
    @DisplayName("findByWorkSpaceIdAndLineId finds a line only in requested workspace")
    void findByWorkSpaceIdAndLineId_findsLineOnlyInRequestedWorkspace() {
        WorkSpaceLine line = saveLine(workspaceId, "entity User", 0L, 0);

        assertThat(repository.findByWorkSpaceIdAndLineId(workspaceId, line.getLineId())).contains(line);
        assertThat(repository.findByWorkSpaceIdAndLineId(otherWorkspaceId, line.getLineId())).isEmpty();
    }

    @Test
    @DisplayName("findNextLine returns first line after sort key")
    void findNextLine_returnsFirstLineAfterSortKey() {
        saveLine(workspaceId, "first", 0L, 0);
        WorkSpaceLine expected = saveLine(workspaceId, "second", 1024L, 0);
        saveLine(workspaceId, "third", 2048L, 0);
        saveLine(otherWorkspaceId, "foreign", 512L, 0);

        assertThat(repository.findNextLine(workspaceId, 0L))
                .map(WorkSpaceLine::getLineId)
                .contains(expected.getLineId());
    }

    @Test
    @DisplayName("findAllByWorkSpaceIdOrderBySortKeyAsc returns ordered workspace lines")
    void findAllByWorkSpaceIdOrderBySortKeyAsc_returnsOrderedLines() {
        WorkSpaceLine second = saveLine(workspaceId, "second", 1024L, 0);
        WorkSpaceLine first = saveLine(workspaceId, "first", 0L, 0);
        saveLine(otherWorkspaceId, "foreign", 512L, 0);

        assertThat(repository.findAllByWorkSpaceIdOrderBySortKeyAsc(workspaceId))
                .extracting(WorkSpaceLine::getLineId)
                .containsExactly(first.getLineId(), second.getLineId());
    }

    @Test
    @DisplayName("findFirstByWorkSpaceIdOrderBySortKeyDesc returns max sort key line")
    void findFirstByWorkSpaceIdOrderBySortKeyDesc_returnsMaxSortKeyLine() {
        saveLine(workspaceId, "first", 0L, 0);
        WorkSpaceLine last = saveLine(workspaceId, "last", 2048L, 0);

        assertThat(repository.findFirstByWorkSpaceIdOrderBySortKeyDesc(workspaceId))
                .map(WorkSpaceLine::getLineId)
                .contains(last.getLineId());
    }

    @Test
    @DisplayName("countByWorkSpaceIdAndLineIdIn counts matching ids in requested workspace")
    void countByWorkSpaceIdAndLineIdIn_countsMatchingIds() {
        WorkSpaceLine first = saveLine(workspaceId, "first", 0L, 0);
        WorkSpaceLine second = saveLine(workspaceId, "second", 1024L, 0);
        WorkSpaceLine foreign = saveLine(otherWorkspaceId, "foreign", 0L, 0);

        long count = repository.countByWorkSpaceIdAndLineIdIn(
                workspaceId,
                List.of(first.getLineId(), second.getLineId(), foreign.getLineId())
        );

        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("deleteByWorkSpaceIdAndLineIdIn deletes only matching workspace lines")
    void deleteByWorkSpaceIdAndLineIdIn_deletesOnlyMatchingWorkspaceLines() {
        WorkSpaceLine first = saveLine(workspaceId, "first", 0L, 0);
        WorkSpaceLine second = saveLine(workspaceId, "second", 1024L, 0);
        WorkSpaceLine foreign = saveLine(otherWorkspaceId, "foreign", 0L, 0);

        repository.deleteByWorkSpaceIdAndLineIdIn(workspaceId, List.of(first.getLineId(), foreign.getLineId()));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findByWorkSpaceIdAndLineId(workspaceId, first.getLineId())).isEmpty();
        assertThat(repository.findByWorkSpaceIdAndLineId(workspaceId, second.getLineId()))
                .map(WorkSpaceLine::getLineId)
                .contains(second.getLineId());
        assertThat(repository.findByWorkSpaceIdAndLineId(otherWorkspaceId, foreign.getLineId()))
                .map(WorkSpaceLine::getLineId)
                .contains(foreign.getLineId());
    }

    @Test
    @DisplayName("findAllByWorkSpaceIdAndElementIds returns bound lines ordered by sort key")
    void findAllByWorkSpaceIdAndElementIds_returnsBoundLinesOrderedBySortKey() {
        EntityType firstElement = saveEntity("User", workspaceId);
        EntityType secondElement = saveEntity("Order", workspaceId);
        WorkSpaceLine second = saveBoundLine(workspaceId, "second", 1024L, secondElement);
        WorkSpaceLine first = saveBoundLine(workspaceId, "first", 0L, firstElement);
        saveLine(workspaceId, "unbound", 2048L, 0);

        assertThat(repository.findAllByWorkSpaceIdAndElementIds(
                workspaceId,
                List.of(firstElement.getId(), secondElement.getId())
        )).extracting(WorkSpaceLine::getLineId)
                .containsExactly(first.getLineId(), second.getLineId());
    }

    @Test
    @DisplayName("findParentCandidatesBefore returns nearest bound line before sort key")
    void findParentCandidatesBefore_returnsNearestBoundLineBeforeSortKey() {
        EntityType firstElement = saveEntity("User", workspaceId);
        EntityType secondElement = saveEntity("Order", workspaceId);
        saveLine(workspaceId, "unbound", 0L, 0);
        saveBoundLine(workspaceId, "first", 1024L, firstElement);
        WorkSpaceLine nearest = saveBoundLine(workspaceId, "nearest", 2048L, secondElement);
        saveBoundLine(workspaceId, "after", 4096L, saveEntity("Payment", workspaceId));

        List<WorkSpaceLine> candidates = repository.findParentCandidatesBefore(
                workspaceId,
                3072L,
                PageRequest.of(0, 1)
        );

        assertThat(candidates)
                .extracting(WorkSpaceLine::getLineId)
                .containsExactly(nearest.getLineId());
    }

    @Test
    @DisplayName("findSliceRowsByWorkSpaceId returns DTO slice ordered by sort key")
    void findSliceRowsByWorkSpaceId_returnsDtoSliceOrderedBySortKey() {
        saveLine(workspaceId, "second", 1024L, 1);
        saveLine(workspaceId, "first", 0L, 0);
        saveLine(workspaceId, "third", 2048L, 2);
        saveLine(otherWorkspaceId, "foreign", 0L, 0);

        Slice<WorkSpaceLineSliceRow> slice = repository.findSliceRowsByWorkSpaceId(
                workspaceId,
                PageRequest.of(0, 2)
        );

        assertThat(slice.getContent())
                .extracting(WorkSpaceLineSliceRow::content)
                .containsExactly("first", "second");
        assertThat(slice.hasNext()).isTrue();
        assertThat(slice.getNumberOfElements()).isEqualTo(2);
    }

    private WorkSpaceLine saveLine(Long workspaceId, String content, long sortKey, int indent) {
        WorkSpaceLine line = WorkSpaceLine.create(
                workspaceId,
                LineContent.of(content, indent),
                SortKey.of(sortKey)
        );
        WorkSpaceLine saved = repository.saveAndFlush(line);
        entityManager.clear();
        return repository.findByWorkSpaceIdAndLineId(workspaceId, saved.getLineId()).orElseThrow();
    }

    private WorkSpaceLine saveBoundLine(Long workspaceId, String content, long sortKey, EntityType entityType) {
        WorkSpaceLine line = WorkSpaceLine.create(
                workspaceId,
                LineContent.of(content, 0),
                SortKey.of(sortKey)
        );
        line.bind(entityType.getId(), entityType.getEntryType());
        WorkSpaceLine saved = repository.saveAndFlush(line);
        entityManager.clear();
        return repository.findByWorkSpaceIdAndLineId(workspaceId, saved.getLineId()).orElseThrow();
    }

    private EntityType saveEntity(String name, Long workspaceId) {
        EntityType entityType = new EntityType(name, workspaceId);
        entityManager.persist(entityType);
        entityManager.flush();
        return entityType;
    }
}
