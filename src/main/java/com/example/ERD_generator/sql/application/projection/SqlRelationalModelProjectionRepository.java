package com.example.ERD_generator.sql.application.projection;

import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface SqlRelationalModelProjectionRepository
        extends Repository<SchemaTable, Long> {

    @Query("""
            select new com.example.ERD_generator.sql.application.projection.SqlTableRow(
                table.id,
                table.tableName
            )
            from SchemaTable table
            where table.workspaceId = :workspaceId
            order by table.tableName asc, table.id asc
            """)
    List<SqlTableRow> findTables(@Param("workspaceId") Long workspaceId);

    @Query("""
            select new com.example.ERD_generator.sql.application.projection.SqlColumnRow(
                table.id,
                column.id,
                column.name,
                column.type
            )
            from SchemaTable table
            join table.columns column
            where table.workspaceId = :workspaceId
            order by table.tableName asc, column.name asc, column.id asc
            """)
    List<SqlColumnRow> findColumns(@Param("workspaceId") Long workspaceId);

    @Query("""
            select new com.example.ERD_generator.sql.application.projection.SqlColumnConstraintRow(
                column.id,
                constraint.type
            )
            from SchemaTable table
            join table.columns column
            join column.constraints constraint
            where table.workspaceId = :workspaceId
              and constraint.type in :types
            """)
    List<SqlColumnConstraintRow> findColumnFlagConstraints(
            @Param("workspaceId") Long workspaceId,
            @Param("types") Collection<ConstraintType> types
    );

    @Query("""
            select new com.example.ERD_generator.sql.application.projection.SqlColumnConstraintRow(
                column.id,
                constraint.type,
                treat(constraint as DefaultConstraint).value
            )
            from SchemaTable table
            join table.columns column
            join column.constraints constraint
            where table.workspaceId = :workspaceId
              and constraint.type = com.example.ERD_generator.common.type.ConstraintType.DEFAULT
            """)
    List<SqlColumnConstraintRow> findDefaultConstraints(@Param("workspaceId") Long workspaceId);

    @Query("""
            select new com.example.ERD_generator.sql.application.projection.SqlPrimaryKeyRow(
                table.id,
                member.column.name,
                member.position
            )
            from SchemaTable table
            join table.primaryKeyGroup primaryKey
            join primaryKey.members member
            where table.workspaceId = :workspaceId
            order by table.id asc, member.position asc
            """)
    List<SqlPrimaryKeyRow> findPrimaryKeys(@Param("workspaceId") Long workspaceId);

    @Query("""
            select new com.example.ERD_generator.sql.application.projection.SqlForeignKeyRow(
                table.id,
                fkGroup.id,
                member.localColumn.name,
                referenced.tableName,
                member.referencedColumn.name,
                member.position
            )
            from SchemaTable table
            join table.foreignKeyColumnGroups fkGroup
            join fkGroup.members member
            join fkGroup.referencedTable referenced
            where table.workspaceId = :workspaceId
            order by table.id asc, fkGroup.id asc, member.position asc
            """)
    List<SqlForeignKeyRow> findForeignKeys(@Param("workspaceId") Long workspaceId);

    @Query("""
            select new com.example.ERD_generator.sql.application.projection.SqlCompositeUniqueRow(
                table.id,
                compositeGroup.id,
                member.column.name,
                member.position
            )
            from SchemaTable table
            join table.compositeColumnGroups compositeGroup
            join compositeGroup.members member
            where table.workspaceId = :workspaceId
            order by table.id asc, compositeGroup.id asc, member.position asc
            """)
    List<SqlCompositeUniqueRow> findCompositeUniques(@Param("workspaceId") Long workspaceId);
}
