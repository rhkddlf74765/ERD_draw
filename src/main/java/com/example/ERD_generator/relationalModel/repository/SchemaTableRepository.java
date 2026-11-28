package com.example.ERD_generator.relationalModel.repository;

import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import jakarta.persistence.QueryHint;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SchemaTableRepository extends JpaRepository<SchemaTable, Long> {

    /**
     * 외부 테이블 로딩용.
     * ContextLoader가 그대로 사용 중인 메서드 이름을 유지한다.
     *
     * 목적:
     * - 기존 컬럼 중복 체크를 위해 columns 필요
     * - dominant.getPrimaryKeys() 호출을 위해 primaryKeyGroup + members + member.column 필요
     *
     * 조회 전 자동 flush를 하지 않는다(FlushMode.COMMIT). 관계형 모델 재생성은 엔티티·관계마다 이 조회를 하는데,
     * 자동 flush는 그때마다 영속성 컨텍스트 전체를 검사해 재생성 시간이 줄 수의 제곱에 가깝게 늘었다(800줄 1.6초 중 절반).
     * flush하지 않아도 결과는 같다. 테이블은 IDENTITY라 저장 즉시 INSERT되어 조건으로 찾을 수 있고,
     * 이미 영속성 컨텍스트에 있는 테이블은 같은 객체로 돌아와 아직 flush되지 않은 컬럼도 메모리에서 보인다.
     *
     * @param tableNames  찾을 테이블 이름
     * @param workspaceId 작업 공간 id
     * @return 이름이 일치하는 테이블(컬럼 포함)
     */
    @EntityGraph(attributePaths = {
            "columns"
    })
    @QueryHints(@QueryHint(name = HibernateHints.HINT_FLUSH_MODE, value = "COMMIT"))
    @Query("""
            select distinct t
            from SchemaTable t
            where t.workspaceId = :workspaceId
              and t.tableName in :tableNames
            """)
    List<SchemaTable> findByTableNameAndWorkspaceIdIn(@Param("tableNames") Collection<String> tableNames,
                                                      @Param("workspaceId") Long workspaceId);

    /**
     * 테이블 상세 조회용.
     * 컬럼 + PK/FK/Composite 그룹까지 한 번에 가져온다.
     *
     * 주의:
     * 여러 컬렉션을 동시에 fetch하는 구조는 Hibernate 환경에 따라
     * cartesian product가 커질 수 있으므로, 정말 상세 조회가 필요한 경우에만 사용한다.
     */
    @EntityGraph(attributePaths = {
            "columns",
            "primaryKeyGroup",
            "primaryKeyGroup.members",
            "primaryKeyGroup.members.column",
            "foreignKeyColumnGroups",
            "foreignKeyColumnGroups.members",
            "foreignKeyColumnGroups.members.localColumn",
            "foreignKeyColumnGroups.members.referencedColumn",
            "foreignKeyColumnGroups.referencedTable",
            "compositeColumnGroups",
            "compositeColumnGroups.members",
            "compositeColumnGroups.members.column"
    })
    @Query("""
            select distinct t
            from SchemaTable t
            where t.id = :tableId
              and t.workspaceId = :workspaceId
            """)
    Optional<SchemaTable> findByIdAndWorkspaceIdWithColumns(@Param("tableId") Long tableId, @Param("workspaceId") Long workspaceId);

    /**
     * PK 컬럼 조회.
     * 이제 PK는 constraint bundle이 아니라 primaryKeyGroup.members를 통해 관리된다.
     */
    @Query("""
            select m.column
            from SchemaTable t
            join t.primaryKeyGroup pk
            join pk.members m
            where t.id = :tableId
              and t.workspaceId = :workspaceId
            order by m.position asc
            """)
    List<SchemaColumn> findPrimaryKeysByTableId(@Param("tableId") Long tableId, @Param("workspaceId") Long workspaceId);

    /**
     * 사용자의 모든 테이블 기본 그래프 조회.
     * columns + primaryKeyGroup 정도만 우선 가져온다.
     * FK/Composite까지 모두 같이 가져오는 메서드는 상세 조회용으로 분리한다.
     */
    @EntityGraph(attributePaths = {
            "columns",
            "primaryKeyGroup",
            "primaryKeyGroup.members",
            "primaryKeyGroup.members.column"
    })
    @Query("""
            select distinct t
            from SchemaTable t
            where t.workspaceId = :workspaceId
            """)
    List<SchemaTable> findAllByWorkspaceIdWithPrimaryKeys(@Param("workspaceId") Long workspaceId);

    @EntityGraph(attributePaths = {
            "columns",
            "columns.constraints",
            "primaryKeyGroup",
            "primaryKeyGroup.members",
            "primaryKeyGroup.members.column",
            "foreignKeyColumnGroups",
            "foreignKeyColumnGroups.members",
            "foreignKeyColumnGroups.members.localColumn",
            "foreignKeyColumnGroups.members.referencedColumn",
            "foreignKeyColumnGroups.referencedTable",
            "foreignKeyColumnGroups.referencedTable.columns",
            "foreignKeyColumnGroups.referencedTable.primaryKeyGroup",
            "foreignKeyColumnGroups.referencedTable.primaryKeyGroup.members",
            "foreignKeyColumnGroups.referencedTable.primaryKeyGroup.members.column",
            "compositeColumnGroups",
            "compositeColumnGroups.members",
            "compositeColumnGroups.members.column"
    })
    @Query("""
            select distinct t
            from SchemaTable t
            where t.workspaceId = :workspaceId
            """)
    List<SchemaTable> findAllByWorkspaceIdWithDetails(@Param("workspaceId") Long workspaceId);

    List<SchemaTable> findAllByWorkspaceId(Long workspaceId);

    void deleteAllByWorkspaceId(Long workspaceId);

    /**
     * 단순 존재 확인/기본 조회용
     */
    Optional<SchemaTable> findByIdAndWorkspaceId(Long id, Long workspaceId);

    Optional<SchemaTable> findByTableNameAndWorkspaceId(String tableName, Long workspaceId);

}
