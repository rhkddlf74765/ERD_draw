package com.example.ERD_generator.sql.application;

import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.snapshot.ColumnSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.ColumnTypeSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.RelationalModelSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.RelationalTypeFamily;
import com.example.ERD_generator.relationalModel.snapshot.TableSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.ColumnConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.DefaultValueConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.DefaultValueTypeSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.ForeignKeyConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.NotNullConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.PrimaryKeyConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.UniqueConstraintSnapshot;
import com.example.ERD_generator.sql.application.projection.SqlColumnConstraintRow;
import com.example.ERD_generator.sql.application.projection.SqlColumnRow;
import com.example.ERD_generator.sql.application.projection.SqlCompositeUniqueRow;
import com.example.ERD_generator.sql.application.projection.SqlForeignKeyRow;
import com.example.ERD_generator.sql.application.projection.SqlPrimaryKeyRow;
import com.example.ERD_generator.sql.application.projection.SqlRelationalModelProjectionRepository;
import com.example.ERD_generator.sql.application.projection.SqlTableRow;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SqlRelationalModelSnapshotQueryService {

    private static final Collection<ConstraintType> SQL_COLUMN_CONSTRAINT_TYPES =
            List.of(
                    ConstraintType.NOT_NULL,
                    ConstraintType.UNIQUE_KEY
            );

    private final SqlRelationalModelProjectionRepository repository;

    public RelationalModelSnapshot loadSnapshot(Long workspaceId) {
        List<SqlTableRow> tables =
                repository.findTables(workspaceId);

        Map<Long, List<SqlColumnRow>> columnsByTableId =
                repository.findColumns(workspaceId)
                        .stream()
                        .collect(Collectors.groupingBy(SqlColumnRow::tableId));

        Map<Long, List<SqlColumnConstraintRow>> constraintsByColumnId =
                loadColumnConstraints(workspaceId)
                        .collect(Collectors.groupingBy(SqlColumnConstraintRow::columnId));

        Map<Long, List<SqlPrimaryKeyRow>> primaryKeysByTableId =
                repository.findPrimaryKeys(workspaceId)
                        .stream()
                        .collect(Collectors.groupingBy(SqlPrimaryKeyRow::tableId));

        Map<Long, List<SqlForeignKeyRow>> foreignKeysByTableId =
                repository.findForeignKeys(workspaceId)
                        .stream()
                        .collect(Collectors.groupingBy(SqlForeignKeyRow::tableId));

        Map<Long, List<SqlCompositeUniqueRow>> compositeUniquesByTableId =
                repository.findCompositeUniques(workspaceId)
                        .stream()
                        .collect(Collectors.groupingBy(SqlCompositeUniqueRow::tableId));

        List<TableSnapshot> tableSnapshots =
                tables.stream()
                        .map(table -> toTableSnapshot(
                                table,
                                columnsByTableId.getOrDefault(table.tableId(), List.of()),
                                constraintsByColumnId,
                                primaryKeysByTableId.getOrDefault(table.tableId(), List.of()),
                                foreignKeysByTableId.getOrDefault(table.tableId(), List.of()),
                                compositeUniquesByTableId.getOrDefault(table.tableId(), List.of())
                        ))
                        .toList();

        return new RelationalModelSnapshot(tableSnapshots);
    }

    private Stream<SqlColumnConstraintRow> loadColumnConstraints(
            Long workspaceId
    ) {
        return Stream.concat(
                repository.findColumnFlagConstraints(
                                workspaceId,
                                SQL_COLUMN_CONSTRAINT_TYPES
                        )
                        .stream(),
                repository.findDefaultConstraints(workspaceId)
                        .stream()
        );
    }

    private TableSnapshot toTableSnapshot(
            SqlTableRow table,
            List<SqlColumnRow> columns,
            Map<Long, List<SqlColumnConstraintRow>> constraintsByColumnId,
            List<SqlPrimaryKeyRow> primaryKeys,
            List<SqlForeignKeyRow> foreignKeys,
            List<SqlCompositeUniqueRow> compositeUniques
    ) {
        List<ColumnSnapshot> columnSnapshots =
                columns.stream()
                        .map(column -> toColumnSnapshot(
                                column,
                                constraintsByColumnId.getOrDefault(column.columnId(), List.of())
                        ))
                        .toList();

        List<TableConstraintSnapshot> tableConstraints =
                new ArrayList<>();

        addPrimaryKey(tableConstraints, primaryKeys);
        addSingleUniqueConstraints(tableConstraints, columns, constraintsByColumnId);
        addCompositeUniqueConstraints(tableConstraints, compositeUniques);
        addForeignKeys(tableConstraints, foreignKeys);

        return new TableSnapshot(
                table.tableName(),
                columnSnapshots,
                tableConstraints
        );
    }

    private ColumnSnapshot toColumnSnapshot(
            SqlColumnRow column,
            List<SqlColumnConstraintRow> constraints
    ) {
        return new ColumnSnapshot(
                column.columnName(),
                toColumnTypeSnapshot(column.columnType()),
                constraints.stream()
                        .map(row -> toColumnConstraintSnapshot(row, column.columnType()))
                        .filter(Objects::nonNull)
                        .toList()
        );
    }

    private ColumnConstraintSnapshot toColumnConstraintSnapshot(
            SqlColumnConstraintRow row,
            AttributeType columnType
    ) {
        if (row.constraintType() == ConstraintType.NOT_NULL) {
            return new NotNullConstraintSnapshot();
        }

        if (row.constraintType() == ConstraintType.DEFAULT) {
            return new DefaultValueConstraintSnapshot(
                    resolveDefaultValueType(row.value(), columnType),
                    row.value()
            );
        }

        return null;
    }

    private ColumnTypeSnapshot toColumnTypeSnapshot(AttributeType type) {
        return new ColumnTypeSnapshot(
                toRelationalTypeFamily(type),
                null,
                null,
                null
        );
    }

    private RelationalTypeFamily toRelationalTypeFamily(AttributeType type) {
        return switch (type) {
            case INT -> RelationalTypeFamily.INTEGER;
            case VARCHAR -> RelationalTypeFamily.VARCHAR;
            case BIGINT -> RelationalTypeFamily.BIGINT;
            case FLOAT -> RelationalTypeFamily.FLOAT;
            case DOUBLE -> RelationalTypeFamily.DOUBLE;
            case DATE -> RelationalTypeFamily.DATE;
            case TIME -> RelationalTypeFamily.TIME;
            case DATETIME -> RelationalTypeFamily.DATETIME;
            case TIMEZONE -> RelationalTypeFamily.TIMEZONE;
            case TIMESTAMP -> RelationalTypeFamily.TIMESTAMP;
            case BOOLEAN -> RelationalTypeFamily.BOOLEAN;
        };
    }

    private DefaultValueTypeSnapshot resolveDefaultValueType(
            String value,
            AttributeType columnType
    ) {
        if (value == null || value.equalsIgnoreCase("NULL")) {
            return DefaultValueTypeSnapshot.NULL;
        }

        if (value.equalsIgnoreCase("CURRENT_DATE")) {
            return DefaultValueTypeSnapshot.CURRENT_DATE;
        }

        if (value.equalsIgnoreCase("CURRENT_TIMESTAMP")) {
            return DefaultValueTypeSnapshot.CURRENT_TIMESTAMP;
        }

        if (columnType == AttributeType.BOOLEAN) {
            return DefaultValueTypeSnapshot.BOOLEAN;
        }

        if (isNumeric(columnType)) {
            return DefaultValueTypeSnapshot.NUMBER;
        }

        return DefaultValueTypeSnapshot.STRING;
    }

    private boolean isNumeric(AttributeType type) {
        return switch (type) {
            case INT, BIGINT, FLOAT, DOUBLE -> true;
            default -> false;
        };
    }

    private void addPrimaryKey(
            List<TableConstraintSnapshot> constraints,
            List<SqlPrimaryKeyRow> rows
    ) {
        if (rows.isEmpty()) {
            return;
        }

        constraints.add(
                new PrimaryKeyConstraintSnapshot(
                        rows.stream()
                                .sorted(Comparator.comparingInt(SqlPrimaryKeyRow::position))
                                .map(SqlPrimaryKeyRow::columnName)
                                .toList()
                )
        );
    }

    private void addSingleUniqueConstraints(
            List<TableConstraintSnapshot> constraints,
            List<SqlColumnRow> columns,
            Map<Long, List<SqlColumnConstraintRow>> constraintsByColumnId
    ) {
        for (SqlColumnRow column : columns) {
            if (hasUniqueConstraint(column, constraintsByColumnId)) {
                constraints.add(
                        new UniqueConstraintSnapshot(
                                List.of(column.columnName())
                        )
                );
            }
        }
    }

    private boolean hasUniqueConstraint(
            SqlColumnRow column,
            Map<Long, List<SqlColumnConstraintRow>> constraintsByColumnId
    ) {
        return constraintsByColumnId.getOrDefault(column.columnId(), List.of())
                .stream()
                .anyMatch(row -> row.constraintType() == ConstraintType.UNIQUE_KEY);
    }

    private void addCompositeUniqueConstraints(
            List<TableConstraintSnapshot> constraints,
            List<SqlCompositeUniqueRow> rows
    ) {
        Map<Long, List<SqlCompositeUniqueRow>> rowsByGroupId =
                rows.stream()
                        .collect(Collectors.groupingBy(SqlCompositeUniqueRow::groupId));

        for (Long groupId : sortedGroupIds(rowsByGroupId)) {
            List<SqlCompositeUniqueRow> groupRows =
                    rowsByGroupId.get(groupId);

            constraints.add(
                    new UniqueConstraintSnapshot(
                            groupRows.stream()
                                    .sorted(Comparator.comparingInt(SqlCompositeUniqueRow::position))
                                    .map(SqlCompositeUniqueRow::columnName)
                                    .toList()
                    )
            );
        }
    }

    private void addForeignKeys(
            List<TableConstraintSnapshot> constraints,
            List<SqlForeignKeyRow> rows
    ) {
        Map<Long, List<SqlForeignKeyRow>> rowsByGroupId =
                rows.stream()
                        .collect(Collectors.groupingBy(SqlForeignKeyRow::groupId));

        for (Long groupId : sortedGroupIds(rowsByGroupId)) {
            List<SqlForeignKeyRow> groupRows =
                    rowsByGroupId.get(groupId);

            constraints.add(toForeignKeyConstraint(groupRows));
        }
    }

    private ForeignKeyConstraintSnapshot toForeignKeyConstraint(
            List<SqlForeignKeyRow> rows
    ) {
        List<SqlForeignKeyRow> sortedRows =
                rows.stream()
                        .sorted(Comparator.comparingInt(SqlForeignKeyRow::position))
                        .toList();

        return new ForeignKeyConstraintSnapshot(
                sortedRows.stream()
                        .map(SqlForeignKeyRow::localColumnName)
                        .toList(),
                sortedRows.get(0).referencedTableName(),
                sortedRows.stream()
                        .map(SqlForeignKeyRow::referencedColumnName)
                        .toList()
        );
    }

    private <T> List<Long> sortedGroupIds(Map<Long, List<T>> rowsByGroupId) {
        return rowsByGroupId.keySet()
                .stream()
                .sorted()
                .toList();
    }
}
