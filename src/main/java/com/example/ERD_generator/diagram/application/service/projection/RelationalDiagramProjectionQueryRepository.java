package com.example.ERD_generator.diagram.application.service.projection;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RelationalDiagramProjectionQueryRepository
        extends Repository<SchemaTable, Long> {

    @Query("""
            select new com.example.ERD_generator.diagram.application.service.projection.RelationalDiagramTableRow(
                table.id,
                table.tableName
            )
            from SchemaTable table
            where table.workspaceId = :workspaceId
            order by table.tableName asc, table.id asc
            """)
    List<RelationalDiagramTableRow> findTables(@Param("workspaceId") Long workspaceId);

    @Query("""
            select new com.example.ERD_generator.diagram.application.service.projection.RelationalDiagramColumnRow(
                table.id,
                column.id,
                column.name,
                column.type,
                exists (
                    select 1
                    from PrimaryKeyColumnMember pkMember
                    where pkMember.column = column
                ),
                exists (
                    select 1
                    from ForeignKeyColumnMember fkMember
                    where fkMember.localColumn = column
                ),
                not exists (
                    select 1
                    from SchemaColumn constrainedColumn
                    join constrainedColumn.constraints c
                    where constrainedColumn = column
                      and c.type = com.example.ERD_generator.common.type.ConstraintType.NOT_NULL
                )
            )
            from SchemaTable table
            join table.columns column
            where table.workspaceId = :workspaceId
            order by table.tableName asc, column.name asc, column.id asc
            """)
    List<RelationalDiagramColumnRow> findColumns(@Param("workspaceId") Long workspaceId);

    @Query("""
            select distinct new com.example.ERD_generator.diagram.application.service.projection.RelationalDiagramForeignKeyRow(
                owner.id,
                referenced.id,
                fkGroup.groupName
            )
            from SchemaTable owner
            join owner.foreignKeyColumnGroups fkGroup
            join fkGroup.referencedTable referenced
            where owner.workspaceId = :workspaceId
            order by owner.id asc, referenced.id asc, fkGroup.groupName asc
            """)
    List<RelationalDiagramForeignKeyRow> findForeignKeys(@Param("workspaceId") Long workspaceId);
}
