package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.support.IntegrationTest;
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
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.test.context.TestPropertySource;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@IntegrationTest
@DisplayName("워크스페이스 라인 저장소 (DB 연동)")
class WorkSpaceLineRepositoryTest {

    @Autowired
    private WorkSpaceLineRepository repository;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @Test
    @DisplayName("countByWorkSpaceId counts only lines in requested workspace")
    void countByWorkSpaceId_countsOnlyRequestedWorkspace() {
        saveLine(1L, "a", 0L, 0);
        saveLine(1L, "b", 1024L, 0);
        saveLine(2L, "c", 0L, 0);

        assertThat(repository.countByWorkSpaceId(1L)).isEqualTo(2L);
        assertThat(repository.countByWorkSpaceId(2L)).isEqualTo(1L);
    }

    @Test
    @DisplayName("findByWorkSpaceIdAndLineId finds a line only in requested workspace")
    void findByWorkSpaceIdAndLineId_findsLineOnlyInRequestedWorkspace() {
        WorkSpaceLine line = saveLine(1L, "entity User", 0L, 0);

        assertThat(repository.findByWorkSpaceIdAndLineId(1L, line.getLineId())).contains(line);
        assertThat(repository.findByWorkSpaceIdAndLineId(2L, line.getLineId())).isEmpty();
    }

    @Test
    @DisplayName("findNextLine returns first line after sort key")
    void findNextLine_returnsFirstLineAfterSortKey() {
        saveLine(1L, "first", 0L, 0);
        WorkSpaceLine expected = saveLine(1L, "second", 1024L, 0);
        saveLine(1L, "third", 2048L, 0);
        saveLine(2L, "foreign", 512L, 0);

        assertThat(repository.findNextLine(1L, 0L))
                .map(WorkSpaceLine::getLineId)
                .contains(expected.getLineId());
    }

    @Test
    @DisplayName("findAllByWorkSpaceIdOrderBySortKeyAsc returns ordered workspace lines")
    void findAllByWorkSpaceIdOrderBySortKeyAsc_returnsOrderedLines() {
        WorkSpaceLine second = saveLine(1L, "second", 1024L, 0);
        WorkSpaceLine first = saveLine(1L, "first", 0L, 0);
        saveLine(2L, "foreign", 512L, 0);

        assertThat(repository.findAllByWorkSpaceIdOrderBySortKeyAsc(1L))
                .extracting(WorkSpaceLine::getLineId)
                .containsExactly(first.getLineId(), second.getLineId());
    }

    @Test
    @DisplayName("findFirstByWorkSpaceIdOrderBySortKeyDesc returns max sort key line")
    void findFirstByWorkSpaceIdOrderBySortKeyDesc_returnsMaxSortKeyLine() {
        saveLine(1L, "first", 0L, 0);
        WorkSpaceLine last = saveLine(1L, "last", 2048L, 0);

        assertThat(repository.findFirstByWorkSpaceIdOrderBySortKeyDesc(1L))
                .map(WorkSpaceLine::getLineId)
                .contains(last.getLineId());
    }

    @Test
    @DisplayName("countByWorkSpaceIdAndLineIdIn counts matching ids in requested workspace")
    void countByWorkSpaceIdAndLineIdIn_countsMatchingIds() {
        WorkSpaceLine first = saveLine(1L, "first", 0L, 0);
        WorkSpaceLine second = saveLine(1L, "second", 1024L, 0);
        WorkSpaceLine foreign = saveLine(2L, "foreign", 0L, 0);

        long count = repository.countByWorkSpaceIdAndLineIdIn(
                1L,
                List.of(first.getLineId(), second.getLineId(), foreign.getLineId())
        );

        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("deleteByWorkSpaceIdAndLineIdIn deletes only matching workspace lines")
    void deleteByWorkSpaceIdAndLineIdIn_deletesOnlyMatchingWorkspaceLines() {
        WorkSpaceLine first = saveLine(1L, "first", 0L, 0);
        WorkSpaceLine second = saveLine(1L, "second", 1024L, 0);
        WorkSpaceLine foreign = saveLine(2L, "foreign", 0L, 0);

        repository.deleteByWorkSpaceIdAndLineIdIn(1L, List.of(first.getLineId(), foreign.getLineId()));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findByWorkSpaceIdAndLineId(1L, first.getLineId())).isEmpty();
        assertThat(repository.findByWorkSpaceIdAndLineId(1L, second.getLineId()))
                .map(WorkSpaceLine::getLineId)
                .contains(second.getLineId());
        assertThat(repository.findByWorkSpaceIdAndLineId(2L, foreign.getLineId()))
                .map(WorkSpaceLine::getLineId)
                .contains(foreign.getLineId());
    }

    @Test
    @DisplayName("findAllByWorkSpaceIdAndElementIds returns bound lines ordered by sort key")
    void findAllByWorkSpaceIdAndElementIds_returnsBoundLinesOrderedBySortKey() {
        EntityType firstElement = saveEntity("User", 1L);
        EntityType secondElement = saveEntity("Order", 1L);
        WorkSpaceLine second = saveBoundLine(1L, "second", 1024L, secondElement);
        WorkSpaceLine first = saveBoundLine(1L, "first", 0L, firstElement);
        saveLine(1L, "unbound", 2048L, 0);

        assertThat(repository.findAllByWorkSpaceIdAndElementIds(
                1L,
                List.of(firstElement.getId(), secondElement.getId())
        )).extracting(WorkSpaceLine::getLineId)
                .containsExactly(first.getLineId(), second.getLineId());
    }

    @Test
    @DisplayName("findParentCandidatesBefore returns nearest bound line before sort key")
    void findParentCandidatesBefore_returnsNearestBoundLineBeforeSortKey() {
        EntityType firstElement = saveEntity("User", 1L);
        EntityType secondElement = saveEntity("Order", 1L);
        saveLine(1L, "unbound", 0L, 0);
        saveBoundLine(1L, "first", 1024L, firstElement);
        WorkSpaceLine nearest = saveBoundLine(1L, "nearest", 2048L, secondElement);
        saveBoundLine(1L, "after", 4096L, saveEntity("Payment", 1L));

        List<WorkSpaceLine> candidates = repository.findParentCandidatesBefore(
                1L,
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
        saveLine(1L, "second", 1024L, 1);
        saveLine(1L, "first", 0L, 0);
        saveLine(1L, "third", 2048L, 2);
        saveLine(2L, "foreign", 0L, 0);

        Slice<WorkSpaceLineSliceRow> slice = repository.findSliceRowsByWorkSpaceId(
                1L,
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
