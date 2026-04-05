package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.*;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class SqlGenerator {
    public SqlScript generate(SqlGenerationContext context) {
        SchemaTable table = context.table();
        SqlDialect dialect = context.dialect();

        SqlScript script = new SqlScript(dialect.quoteIdentifier(table.getTableName()));

        for (SchemaColumn column : table.getColumns()) {
            script.addColumnDefinition(buildColumnDefinition(table, column, dialect));
        }

        if (table.getPrimaryKeyGroup() != null && table.hasPrimaryKey()) {
            script.addTableConstraint(buildPrimaryKeyConstraint(table.getPrimaryKeyGroup(), dialect));
        }

        for (CompositeColumnGroup group : table.getCompositeColumnGroups()) {
            script.addTableConstraint(buildCompositeUniqueConstraint(group, dialect));
        }

        for (ForeignKeyColumnGroup group : table.getForeignKeyColumnGroups()) {
            script.addPostStatement(buildForeignKeyStatement(table, group, dialect));
        }

        return script;
    }

    private String buildColumnDefinition(SchemaTable table, SchemaColumn column, SqlDialect dialect) {
        String columnType = dialect.mapType(column.getType());

        StringBuilder sb = new StringBuilder();
        sb.append(dialect.quoteIdentifier(column.getName()))
                .append(" ")
                .append(columnType);

        String defaultLiteral = extractDefaultValue(column);
        if (defaultLiteral != null) {
            sb.append(" DEFAULT ")
                    .append(dialect.formatDefaultValue(columnType, defaultLiteral));
        }

        if (column.hasConstraint(ConstraintType.NOT_NULL)) {
            sb.append(" NOT NULL");
        }

        if (shouldRenderSingleColumnUnique(table, column)) {
            sb.append(" UNIQUE");
        }

        return sb.toString();
    }

    private boolean shouldRenderSingleColumnUnique(SchemaTable table, SchemaColumn column) {
        if (!column.hasConstraint(ConstraintType.UNIQUE_KEY)) {
            return false;
        }

        boolean inCompositeUnique = table.getCompositeColumnGroups().stream()
                .flatMap(group -> group.getMembers().stream())
                .map(CompositeColumnMember::getColumn)
                .anyMatch(memberColumn -> Objects.equals(memberColumn, column));

        return !inCompositeUnique;
    }

    private String buildPrimaryKeyConstraint(PrimaryKeyGroup pkGroup, SqlDialect dialect) {
        List<String> columnNames = pkGroup.getMembers().stream()
                .sorted(Comparator.comparingInt(PrimaryKeyColumnMember::getPosition))
                .map(PrimaryKeyColumnMember::getColumn)
                .map(SchemaColumn::getName)
                .map(dialect::quoteIdentifier)
                .toList();

        return "CONSTRAINT " + dialect.quoteIdentifier(pkGroup.getGroupName())
                + " PRIMARY KEY (" + String.join(", ", columnNames) + ")";
    }

    private String buildCompositeUniqueConstraint(CompositeColumnGroup group, SqlDialect dialect) {
        List<String> columnNames = group.getMembers().stream()
                .sorted(Comparator.comparingInt(CompositeColumnMember::getPosition))
                .map(CompositeColumnMember::getColumn)
                .map(SchemaColumn::getName)
                .map(dialect::quoteIdentifier)
                .toList();

        return "CONSTRAINT " + dialect.quoteIdentifier(group.getGroupName())
                + " UNIQUE (" + String.join(", ", columnNames) + ")";
    }

    private String buildForeignKeyStatement(SchemaTable ownerTable, ForeignKeyColumnGroup fkGroup, SqlDialect dialect) {
        List<ForeignKeyColumnMember> members = fkGroup.getMembers().stream()
                .sorted(Comparator.comparingInt(ForeignKeyColumnMember::getPosition))
                .toList();

        String localColumns = members.stream()
                .map(ForeignKeyColumnMember::getLocalColumn)
                .map(SchemaColumn::getName)
                .map(dialect::quoteIdentifier)
                .collect(Collectors.joining(", "));

        String referencedColumns = members.stream()
                .map(ForeignKeyColumnMember::getReferencedColumn)
                .map(SchemaColumn::getName)
                .map(dialect::quoteIdentifier)
                .collect(Collectors.joining(", "));

        return "ALTER TABLE " + dialect.quoteIdentifier(ownerTable.getTableName())
                + " ADD CONSTRAINT " + dialect.quoteIdentifier(fkGroup.getGroupName())
                + " FOREIGN KEY (" + localColumns + ")"
                + " REFERENCES " + dialect.quoteIdentifier(fkGroup.getReferencedTable().getTableName())
                + " (" + referencedColumns + ");";
    }

    private String extractDefaultValue(SchemaColumn column) {
        for (Constraint constraint : column.getConstraints()) {
            if (constraint.getType() == ConstraintType.DEFAULT) {
                return constraint.getValue();
            }
        }
        return null;
    }
}
