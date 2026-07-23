package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class WorkSpaceLineCustomRepositoryImpl implements WorkSpaceLineCustomRepository {

    private final JdbcTemplate jdbcTemplate;
    private final EntityManager em;

    @Override
    public void batchUpdateSortKeys(List<WorkSpaceLine> lines) {
        if (lines.isEmpty()) return;

        String sql = "UPDATE workspace_line SET sort_key = ? WHERE id = ?";

        jdbcTemplate.batchUpdate(
                sql,
                lines,
                lines.size(),
                (ps, line) -> {
                    ps.setLong(1, line.getSortKey().getValue());
                    ps.setLong(2, line.getId()); // DB PK
                }
        );
    }

    @Override
    public Optional<WorkSpaceLine> findNextLine(Long workspaceId, Long sortKey) {
        String jpql = """
                select line
                from WorkSpaceLine line
                where line.workSpaceId = :workspaceId
                  and line.sortKey.value > :sortKey
                order by line.sortKey.value asc
                """;

        List<WorkSpaceLine> result = em.createQuery(jpql, WorkSpaceLine.class)
                .setParameter("workspaceId", workspaceId)
                .setParameter("sortKey", sortKey)
                .setFirstResult(0)
                .setMaxResults(1)
                .getResultList();

        return result.stream().findFirst();
    }

    @Override
    public Optional<WorkSpaceLine> findFirstByWorkSpaceIdOrderBySortKeyDesc(Long workspaceId) {
        String jpql = """
                select line
                from WorkSpaceLine line
                where line.workSpaceId = :workspaceId
                order by line.sortKey.value desc
                """;

        List<WorkSpaceLine> result = em.createQuery(jpql, WorkSpaceLine.class)
                .setParameter("workspaceId", workspaceId)
                .setFirstResult(0)
                .setMaxResults(1)
                .getResultList();

        return result.stream().findFirst();
    }

    @Override
    public List<WorkSpaceLine> findParentCandidatesBefore(
            Long workspaceId,
            Long sortKey,
            Collection<EntryType> ownerTypes,
            Pageable pageable
    ) {
        String jpql = """
                select line
                from WorkSpaceLine line
                where line.workSpaceId = :workspaceId
                  and line.sortKey.value < :sortKey
                  and line.lineBinding.schemaElementId is not null
                  and line.lineBinding.elementType in :ownerTypes
                order by line.sortKey.value desc
                """;

        return em.createQuery(jpql, WorkSpaceLine.class)
                .setParameter("workspaceId", workspaceId)
                .setParameter("sortKey", sortKey)
                .setParameter("ownerTypes", ownerTypes)
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();
    }

}
