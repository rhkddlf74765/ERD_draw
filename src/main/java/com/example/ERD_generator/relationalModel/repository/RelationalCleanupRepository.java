package com.example.ERD_generator.relationalModel.repository;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RelationalCleanupRepository extends JpaRepository<SchemaTable, Long> {

    @Modifying
    @Query(value = """
            delete from foreign_key_column_member
            where group_id in (
                select id
                from foreign_key_column_group
                where table_id in (
                    select id
                    from schema_table
                    where workspace_id = :workspaceId
                )
            )
            """, nativeQuery = true)
    void deleteForeignKeyMembersByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Modifying
    @Query(value = """
            delete from primary_key_column_member
            where group_id in (
                select id
                from primary_key_group
                where table_id in (
                    select id
                    from schema_table
                    where workspace_id = :workspaceId
                )
            )
            """, nativeQuery = true)
    void deletePrimaryKeyMembersByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Modifying
    @Query(value = """
            delete from composite_column_member
            where group_id in (
                select id
                from composite_column_group
                where table_id in (
                    select id
                    from schema_table
                    where workspace_id = :workspaceId
                )
            )
            """, nativeQuery = true)
    void deleteCompositeMembersByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Modifying
    @Query(value = """
            delete from attribute_constraint
            where column_id in (
                select id
                from schema_column
                where table_id in (
                    select id
                    from schema_table
                    where workspace_id = :workspaceId
                )
            )
            """, nativeQuery = true)
    void deleteColumnConstraintsByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Modifying
    @Query(value = """
            delete from foreign_key_column_group
            where table_id in (
                select id
                from schema_table
                where workspace_id = :workspaceId
            )
            """, nativeQuery = true)
    void deleteForeignKeyGroupsByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Modifying
    @Query(value = """
            delete from primary_key_group
            where table_id in (
                select id
                from schema_table
                where workspace_id = :workspaceId
            )
            """, nativeQuery = true)
    void deletePrimaryKeyGroupsByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Modifying
    @Query(value = """
            delete from composite_column_group
            where table_id in (
                select id
                from schema_table
                where workspace_id = :workspaceId
            )
            """, nativeQuery = true)
    void deleteCompositeGroupsByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Modifying
    @Query(value = """
            delete from schema_column
            where table_id in (
                select id
                from schema_table
                where workspace_id = :workspaceId
            )
            """, nativeQuery = true)
    void deleteColumnsByWorkspaceId(@Param("workspaceId") Long workspaceId);

    @Modifying
    @Query(value = """
            delete from schema_table
            where workspace_id = :workspaceId
            """, nativeQuery = true)
    void deleteTablesByWorkspaceId(@Param("workspaceId") Long workspaceId);
}
