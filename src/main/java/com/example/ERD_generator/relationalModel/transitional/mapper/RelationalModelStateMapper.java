package com.example.ERD_generator.relationalModel.transitional.mapper;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.DefaultConstraint;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnMember;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnMember;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.transitional.state.RelationalColumnState;
import com.example.ERD_generator.relationalModel.transitional.state.RelationalColumnTypeState;
import com.example.ERD_generator.relationalModel.transitional.state.RelationalTableState;
import com.example.ERD_generator.relationalModel.transitional.state.RelationalTypeFamily;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.ColumnConstraintState;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.DefaultValueConstraintState;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.DefaultValueTypeState;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.ForeignKeyConstraintState;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.NotNullConstraintState;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.PrimaryKeyConstraintState;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.TableConstraintState;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.UniqueConstraintState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class RelationalModelStateMapper {

    public List<RelationalTableState> toStates(
            List<SchemaTable> tables
    ) {
        Objects.requireNonNull(
                tables,
                "tables must not be null."
        );

        return tables.stream()
                .map(this::toState)
                .toList();
    }

    public RelationalTableState toState(
            SchemaTable table
    ) {
        Objects.requireNonNull(
                table,
                "SchemaTable must not be null."
        );

        List<RelationalColumnState> columns =
                table.getColumns()
                        .stream()
                        .map(this::toColumnState)
                        .toList();

        List<TableConstraintState> constraints =
                toTableConstraintStates(table);

        return new RelationalTableState(
                table.getTableName(),
                columns,
                constraints
        );
    }

    private RelationalColumnState toColumnState(
            SchemaColumn column
    ) {
        RelationalColumnTypeState type =
                toColumnTypeState(
                        column.getType()
                );

        List<ColumnConstraintState> constraints =
                column.getConstraints()
                        .stream()
                        .map(constraint ->
                                toColumnConstraintState(
                                        constraint,
                                        type.family()
                                )
                        )
                        .filter(Objects::nonNull)
                        .toList();

        return new RelationalColumnState(
                column.getName(),
                type,
                constraints
        );
    }

    private RelationalColumnTypeState toColumnTypeState(
            AttributeType type
    ) {
        RelationalTypeFamily family =
                switch (type) {
                    case INT ->
                            RelationalTypeFamily.INTEGER;

                    case VARCHAR ->
                            RelationalTypeFamily.VARCHAR;

                    case BIGINT ->
                            RelationalTypeFamily.BIGINT;

                    case FLOAT ->
                            RelationalTypeFamily.FLOAT;

                    case DOUBLE ->
                            RelationalTypeFamily.DOUBLE;

                    case DATE ->
                            RelationalTypeFamily.DATE;

                    case TIME ->
                            RelationalTypeFamily.TIME;

                    case DATETIME ->
                            RelationalTypeFamily.DATETIME;

                    case TIMEZONE ->
                            RelationalTypeFamily.TIMEZONE;

                    case TIMESTAMP ->
                            RelationalTypeFamily.TIMESTAMP;

                    case BOOLEAN ->
                            RelationalTypeFamily.BOOLEAN;
                };

        return RelationalColumnTypeState.of(
                family
        );
    }

    private ColumnConstraintState toColumnConstraintState(
            Constraint constraint,
            RelationalTypeFamily columnType
    ) {
        if (constraint instanceof DefaultConstraint defaultConstraint) {
            return toDefaultValueState(
                    defaultConstraint,
                    columnType
            );
        }

        if (constraint.getType()
                == ConstraintType.NOT_NULL) {

            return new NotNullConstraintState();
        }

        return null;
    }

    private DefaultValueConstraintState toDefaultValueState(
            DefaultConstraint constraint,
            RelationalTypeFamily columnType
    ) {
        String value =
                extractDefaultValue(
                        constraint
                );

        String normalized =
                value.trim();

        if (normalized.equalsIgnoreCase("NULL")) {
            return new DefaultValueConstraintState(
                    DefaultValueTypeState.NULL,
                    null
            );
        }

        if (normalized.equalsIgnoreCase("CURRENT_DATE")) {
            return new DefaultValueConstraintState(
                    DefaultValueTypeState.CURRENT_DATE,
                    null
            );
        }

        if (normalized.equalsIgnoreCase("CURRENT_TIMESTAMP")) {
            return new DefaultValueConstraintState(
                    DefaultValueTypeState.CURRENT_TIMESTAMP,
                    null
            );
        }

        if (columnType == RelationalTypeFamily.BOOLEAN) {
            return new DefaultValueConstraintState(
                    DefaultValueTypeState.BOOLEAN,
                    normalized.toLowerCase(Locale.ROOT)
            );
        }

        if (columnType.isNumeric()) {
            return new DefaultValueConstraintState(
                    DefaultValueTypeState.NUMBER,
                    normalized
            );
        }

        return new DefaultValueConstraintState(
                DefaultValueTypeState.STRING,
                value
        );
    }

    private String extractDefaultValue(
            DefaultConstraint constraint
    ) {
        String value =
                constraint.getValue();

        if (value == null) {

            throw new IllegalStateException(
                    "DefaultConstraint must have exactly one value."
            );
        }

        return value;
    }

    private List<TableConstraintState> toTableConstraintStates(
            SchemaTable table
    ) {
        List<TableConstraintState> constraints =
                new ArrayList<>();

        addPrimaryKey(
                table,
                constraints
        );

        addSingleUniqueConstraints(
                table,
                constraints
        );

        addCompositeUniqueConstraints(
                table,
                constraints
        );

        addForeignKeys(
                table,
                constraints
        );

        return List.copyOf(
                constraints
        );
    }

    private void addPrimaryKey(
            SchemaTable table,
            List<TableConstraintState> constraints
    ) {
        if (!table.hasPrimaryKey()) {
            return;
        }

        List<String> columns =
                table.getPrimaryKeys()
                        .stream()
                        .map(SchemaColumn::getName)
                        .toList();

        constraints.add(
                new PrimaryKeyConstraintState(
                        columns
                )
        );
    }

    private void addSingleUniqueConstraints(
            SchemaTable table,
            List<TableConstraintState> constraints
    ) {
        table.getColumns()
                .stream()
                .filter(column ->
                        column.hasConstraint(
                                ConstraintType.UNIQUE_KEY
                        )
                )
                .map(column ->
                        new UniqueConstraintState(
                                List.of(
                                        column.getName()
                                )
                        )
                )
                .forEach(
                        constraints::add
                );
    }

    private void addCompositeUniqueConstraints(
            SchemaTable table,
            List<TableConstraintState> constraints
    ) {
        table.getCompositeColumnGroups()
                .stream()
                .map(this::toCompositeUniqueState)
                .forEach(
                        constraints::add
                );
    }

    private UniqueConstraintState toCompositeUniqueState(
            CompositeColumnGroup group
    ) {
        List<String> columns =
                group.getMembers()
                        .stream()
                        .sorted(
                                Comparator.comparingInt(
                                        CompositeColumnMember::getPosition
                                )
                        )
                        .map(
                                CompositeColumnMember::getColumn
                        )
                        .map(
                                SchemaColumn::getName
                        )
                        .toList();

        return new UniqueConstraintState(
                columns
        );
    }

    private void addForeignKeys(
            SchemaTable table,
            List<TableConstraintState> constraints
    ) {
        table.getForeignKeyColumnGroups()
                .stream()
                .map(this::toForeignKeyState)
                .forEach(
                        constraints::add
                );
    }

    private ForeignKeyConstraintState toForeignKeyState(
            ForeignKeyColumnGroup group
    ) {
        List<ForeignKeyColumnMember> members =
                group.getMembers()
                        .stream()
                        .sorted(
                                Comparator.comparingInt(
                                        ForeignKeyColumnMember::getPosition
                                )
                        )
                        .toList();

        List<String> localColumns =
                members.stream()
                        .map(
                                ForeignKeyColumnMember::getLocalColumn
                        )
                        .map(
                                SchemaColumn::getName
                        )
                        .toList();

        List<String> referencedColumns =
                members.stream()
                        .map(
                                ForeignKeyColumnMember::getReferencedColumn
                        )
                        .map(
                                SchemaColumn::getName
                        )
                        .toList();

        SchemaTable referencedTable =
                Objects.requireNonNull(
                        group.getReferencedTable(),
                        "Foreign key referencedTable must not be null."
                );

        return new ForeignKeyConstraintState(
                localColumns,
                referencedTable.getTableName(),
                referencedColumns
        );
    }
}
