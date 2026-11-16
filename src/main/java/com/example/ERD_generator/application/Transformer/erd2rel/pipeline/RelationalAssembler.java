package com.example.ERD_generator.application.Transformer.erd2rel.pipeline;


import com.example.ERD_generator.application.Transformer.erd2rel.Assembler;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingContext;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaTableSpec;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.relationalModel.service.RelationalService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class RelationalAssembler implements Assembler<RelationalMappingBlueprint, RelationalMappingResult, RelationalMappingContext> {

    private final RelationshipLinker relationshipLinker;
    private final RelationalService relationalService;
    private final SchemaTableRepository tableRepository;

    @Override
    @Transactional
    public RelationalMappingResult assemble(RelationalMappingBlueprint input, RelationalMappingContext context) {

        Long workspaceId = input.getWorkspaceId();
        List<SchemaTable> newlyCreatedTables = new ArrayList<>();

        // 가변 Registry 생성
        Map<String, SchemaTable> tableRegistry = new HashMap<>(context.externalTables());

        // tableSpec을 참고하여 테이블 객체 생성
        for (SchemaTableSpec tableSpec : input.getTableSpecs()) {

            String tableName = tableSpec.tableName();

            // 테이블이 존재하지 않는 경우에만 새로 생성
            if (!tableRegistry.containsKey(tableName)) {
                SchemaTable newTable = relationalService.createTable(tableName, workspaceId);
                tableRegistry.put(tableName, newTable);

                newlyCreatedTables.add(newTable);
            }

        }

        // 테이블에 컬럼 추가
        input.getColumnSpecs().forEach(colSpec -> {
            String tableName = colSpec.ownerTableName();
            SchemaTable ownerTable = tableRegistry.get(tableName);

            if (ownerTable == null) {
                throw new IllegalStateException("컬럼을 추가할 테이블이 존재하지 않음: "+tableName);
            }

            SchemaColumn column = colSpec.column();
            ownerTable.addColumn(column);

            if (column.hasConstraint(ConstraintType.PRIMARY_KEY)) {
                PrimaryKeyGroup pkGroup = ownerTable.getPrimaryKeyGroup();

                if (pkGroup == null) {
                    pkGroup = new PrimaryKeyGroup("PK_"+ownerTable.getTableName());
                    ownerTable.setPrimaryKeyGroup(pkGroup);
                }

                if (!pkGroup.containsColumn(column)) {
                    pkGroup.addColumn(column);
                }
            }
        });

        // linker에서 테이블 ID를 사용해야 하므로 불가피하게 repository를 통한 DB 저장이 필요함
        tableRepository.saveAll(newlyCreatedTables);

        // 관계 연결
        input.getKeySpec().forEach(keySpec -> {
            SchemaTable subordinate = tableRegistry.get(keySpec.subordinateTableName());
            List<SchemaTable> doms = keySpec.dominantTableName().stream()
                            .map(tableRegistry::get)
                            .toList();
            relationshipLinker.link(subordinate, doms, keySpec);
        });

        // TableConstraint 연결
//        for (TableConstraintSpec tableConstraintSpec : input.getTableConstraintSpecs()) {
//            SchemaTable ownerTable = tableRegistry.get(tableConstraintSpec.targetTableName());
//
//            List<ConstraintColumn> constraintColumns  = new ArrayList<>();
//
//            AtomicInteger positionCounter = new AtomicInteger(0);
//
//            for (String colName : tableConstraintSpec.columnNames()) {
//                ownerTable.getColumns().stream()
//                        .filter(col -> col.getName().equals(colName))
//                        .findFirst()
//                        .ifPresent(c -> {
//                            constraintColumns.add(new ConstraintColumn(c, positionCounter.getAndIncrement()));
//                        });
//            }
//
//            if (!constraintColumns.isEmpty()) {
//                ConstraintBundle constraintBundle = new ConstraintBundle(
//                        tableConstraintSpec.constraintName(),
//                        constraintColumns
//                );
//
//                constraintBundle.addType(ConstraintType.FOREIGN_KEY);
//
//
//                ownerTable.addTableConstraint(constraintBundle);
//            }
//
//        }

        return new RelationalMappingResult(workspaceId, new ArrayList<>(tableRegistry.values()));
    }


}
