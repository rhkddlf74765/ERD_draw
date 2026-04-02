//package com.example.ERD_generator.application.Transformer.rel2Sql;
//
//
//import com.example.ERD_generator.application.Transformer.Transformer;
//import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;
//import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
//import com.example.ERD_generator.relationalModel.domain.SchemaTable;
//import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;
//
//import java.util.List;
//
//public class RtoSTransformer implements Transformer<SqlGenerationContext, SqlScript> {
//
//    @Override
//    public SqlScript transform(SqlGenerationContext sqlGenerationContext) {
//
//        SchemaTable targetTable = sqlGenerationContext.table();;
//        SqlDialect dialect = sqlGenerationContext.dialect();
//
//        Objects.requireNonNull(relationalRepository);
//
//        // 1) CREATE TABLE들 생성
//        List<SchemaTable> schemaTables = new ArrayList<>(relationalRepository.getTables());
//        schemaTables.sort(Comparator.comparing(SchemaTable::getTableName, String.CASE_INSENSITIVE_ORDER));
//
//        List<String> createTableStmts = new ArrayList<>();
//        List<String> alterFkStmts = new ArrayList<>();
//        List<String> indexStmts = new ArrayList<>();
//
//        for (SchemaTable schemaTable : schemaTables) {
//            createTableStmts.add(buildCreateTable(relationalRepository, schemaTable, alterFkStmts, indexStmts));
//        }
//
//        // 2) 결과 합치기 (원하면 BEGIN/COMMIT, schema 등 추가 가능)
//        List<String> all = new ArrayList<>();
//        all.addAll(createTableStmts);
//        all.addAll(alterFkStmts);
//        all.addAll(indexStmts);
//
//    //    return all.stream()
//    //            .filter(s -> s != null && !s.isBlank())
//    //            .collect(Collectors.joining("\n\n")) + "\n";
//        }
//
//        private String buildCreateTable(RelationalRepository repo,
//                                        SchemaTable schemaTable,
//                                        List<String> alterFkStmtsOut,
//                                        List<String> indexStmtsOut) {
//
//            String tableName = dialect.quoteIdentifier(schemaTable.getTableName());
//
//            // 컬럼 정의 + 테이블 레벨 PK/UNIQUE 수집
//            List<String> colDefs = new ArrayList<>();
//            List<String> pkCols = new ArrayList<>();
//            List<List<String>> uniqueGroups = new ArrayList<>(); // (확장용) 복합 unique를 넣고 싶으면 여기에
//
//            for (SchemaColumn col : schemaTable.getSchemaColumns()) {
//                String colName = dialect.quoteIdentifier(col.getName());
//                String sqlType = dialect.mapType(col.getType());
//                StringBuilder colDef = new StringBuilder();
//                colDef.append(colName).append(" ").append(sqlType);
//
//                boolean notNull = false;
//                boolean unique = false;
//                boolean pk = false;
//                String defaultValue = null;
//
//                for (Constraint c : col.getConstraints()) {
//                    ConstraintType ct = c.getType();
//
//                    if (ct == ConstraintType.PRIMARY_KEY) pk = true;
//                    else if (ct == ConstraintType.UNIQUE_KEY) unique = true;
//                    else if (ct == ConstraintType.NOT_NULL) notNull = true;
//                    else if (ct == ConstraintType.DEFAULT) {
//                        // value 리스트가 ["0"] 또는 ["true"] 또는 ["'none'"] 이런 식이라고 가정
//                        if (c.getValue() != null && !c.getValue().isEmpty()) {
//                            defaultValue = c.getValue().get(0);
//                        }
//                    } else if (ct == ConstraintType.FOREIGN_KEY) {
//                        // FK는 CREATE TABLE 밖에서 ALTER로 붙임
//                        alterFkStmtsOut.add(buildAlterAddFk(repo, schemaTable, col, c));
//                        // FK 컬럼에 인덱스(권장) - 필요 없으면 제거
//                        indexStmtsOut.add(buildIndexForFk(schemaTable, col));
//                    }
//                }
//
//                if (defaultValue != null) {
//                    String formatted = dialect.formatDefaultValue(sqlType, defaultValue);
//                    if (formatted != null) colDef.append(" DEFAULT ").append(formatted);
//                }
//                if (notNull) colDef.append(" NOT NULL");
//                if (unique) colDef.append(" UNIQUE"); // 단일 컬럼 유니크
//
//                colDefs.add(colDef.toString());
//
//                if (pk) pkCols.add(colName);
//            }
//
//            StringBuilder ddl = new StringBuilder();
//            ddl.append("CREATE TABLE ").append(tableName).append(" (\n");
//
//            // 컬럼들
//            for (int i = 0; i < colDefs.size(); i++) {
//                ddl.append("  ").append(colDefs.get(i));
//                ddl.append(i == colDefs.size() - 1 && pkCols.isEmpty() && uniqueGroups.isEmpty() ? "\n" : ",\n");
//            }
//
//            // 테이블 PK
//            if (!pkCols.isEmpty()) {
//                ddl.append("  PRIMARY KEY (").append(String.join(", ", pkCols)).append(")");
//                ddl.append(uniqueGroups.isEmpty() ? "\n" : ",\n");
//            }
//
//            // (확장) 복합 UNIQUE
//            for (int i = 0; i < uniqueGroups.size(); i++) {
//                ddl.append("  UNIQUE (").append(String.join(", ", uniqueGroups.get(i))).append(")");
//                ddl.append(i == uniqueGroups.size() - 1 ? "\n" : ",\n");
//            }
//
//            ddl.append(");");
//            return ddl.toString();
//        }
//
//        private String buildAlterAddFk(RelationalRepository repo, SchemaTable schemaTable, SchemaColumn fkCol, Constraint fkConstraint) {
//            // fkConstraint.getValue() = [refTableUUID, refColumnUUID] 가정
//            if (fkConstraint.getValue() == null || fkConstraint.getValue().size() < 2) {
//                throw new IllegalStateException("FOREIGN_KEY constraint value must include [refTableId, refColumnId]");
//            }
//
//            UUID refTableId = UUID.fromString(fkConstraint.getValue().get(0));
//            UUID refColumnId = UUID.fromString(fkConstraint.getValue().get(1));
//
//            SchemaTable refSchemaTable = repo.getTable(refTableId);
//    //        SchemaColumn refSchemaColumn = refSchemaTable.getColumn(refColumnId);
//            SchemaColumn refSchemaColumn = refSchemaTable.getColumn(0L);
//
//            String tableName = dialect.quoteIdentifier(schemaTable.getTableName());
//            String fkColumnName = dialect.quoteIdentifier(fkCol.getName());
//            String refTableName = dialect.quoteIdentifier(refSchemaTable.getTableName());
//            String refColumnName = dialect.quoteIdentifier(refSchemaColumn.getName());
//
//            // 제약 이름 규칙 (원하면 네 규칙으로 교체)
//            // 예: fk_{table}_{column}
//            String constraintName = dialect.quoteIdentifier(
//                    "fk_" + schemaTable.getTableName().toLowerCase(Locale.ROOT) + "_" + fkCol.getName().toLowerCase(Locale.ROOT)
//            );
//
//            return "ALTER TABLE " + tableName +
//                    " ADD CONSTRAINT " + constraintName +
//                    " FOREIGN KEY (" + fkColumnName + ")" +
//                    " REFERENCES " + refTableName + " (" + refColumnName + ");";
//        }
//
//        private String buildIndexForFk(SchemaTable schemaTable, SchemaColumn fkCol) {
//            String tableNameRaw = schemaTable.getTableName().toLowerCase(Locale.ROOT);
//            String colRaw = fkCol.getName().toLowerCase(Locale.ROOT);
//
//            String indexName = dialect.quoteIdentifier("idx_" + tableNameRaw + "_" + colRaw);
//            String tableName = dialect.quoteIdentifier(schemaTable.getTableName());
//            String colName = dialect.quoteIdentifier(fkCol.getName());
//
//            return "CREATE INDEX " + indexName + " ON " + tableName + " (" + colName + ");";
//        }
//}
