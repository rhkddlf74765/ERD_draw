package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.ColumnFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.FkFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.BundleConstraintFragment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SqlScript {

    private final String tableName;

    private final List<String> columnDefinitions = new ArrayList<>();

    private final List<String> tableConstraints = new ArrayList<>();

    private final List<String> postStatements = new ArrayList<>();

    public SqlScript(String tableName) {
        this.tableName = tableName;
    }

    public String getTableName() {
        return tableName;
    }

    public void addColumnDefinition(String definition) {
        if (definition != null && !definition.isBlank()) {
            columnDefinitions.add(definition);
        }
    }

    public void addTableConstraint(String constraint) {
        if (constraint != null && !constraint.isBlank()) {
            tableConstraints.add(constraint);
        }
    }

    public void addPostStatement(String statement) {
        if (statement != null && !statement.isBlank()) {
            postStatements.add(statement);
        }
    }

    public List<String> getColumnDefinitions() {
        return columnDefinitions;
    }

    public List<String> getTableConstraints() {
        return tableConstraints;
    }

    public List<String> getPostStatements() {
        return postStatements;
    }

    public String toSql() {
        List<String> createLines = new ArrayList<>();
        createLines.addAll(columnDefinitions);
        createLines.addAll(tableConstraints);

        StringBuilder sb = new StringBuilder();
        sb.append("CREATE TABLE ").append(tableName).append(" (\n");
        sb.append("  ").append(String.join(",\n  ", createLines));
        sb.append("\n);");

        if (!postStatements.isEmpty()) {
            sb.append("\n\n");
            for (int i = 0; i < postStatements.size(); i++) {
                sb.append(postStatements.get(i));
                if (i < postStatements.size() - 1) {
                    sb.append("\n");
                }
            }
        }

        return sb.toString();
    }
}
