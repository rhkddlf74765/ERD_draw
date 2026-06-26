package com.example.ERD_generator.application.Transformer.erd2rel.pipeline;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecConstraint;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.ConstraintBundle;
import com.example.ERD_generator.relationalModel.domain.ConstraintColumn;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * RelationshipType을 relational model로 매핑하기 위해 fk를 생성하고 테이블 간에 연결시켜준다.
 */
@Component
public class RelationshipLinker {

    public void link(SchemaTable subordinate, List<SchemaTable> dominants, KeySpec keySpec) {

        // 새로 만들게 된 FK 컬럼 리스트
        List<SchemaColumn> newlyAddedFkColumns = new ArrayList<>();

        // 실제 fk 관련 컬럼 생성
        for (SchemaTable dominant : dominants) {
            List<SchemaColumn> fkColumnsForThisDominant =
                    createAndAttachForeignKeyGroup(subordinate, dominant, keySpec.keySpecConstraint());
            newlyAddedFkColumns.addAll(fkColumnsForThisDominant);
        }

        applyKeyPolicy(subordinate, newlyAddedFkColumns, keySpec);
    }

    private void applyKeyPolicy(SchemaTable subordinate, List<SchemaColumn> newlyAddedFkColumns, KeySpec keySpec) {

        KeyIdentifyingPolicy policy = keySpec.keyIdentifyingPolicy();
        // 식별 관계: 생성한 FK를 그대로 PK로 이용
        if (policy == KeyIdentifyingPolicy.IDENTIFY) {
            applyIdentifyingPolicy(subordinate, newlyAddedFkColumns);
        }
        else if (policy == KeyIdentifyingPolicy.NON_IDENTIFY_COMPOSITE) {
            // FK들로 복합PK 생성 후 저장
            // 별도의 PK가 존재하지 않음
            applyNonIdentifyCompositePolicy(subordinate, newlyAddedFkColumns, keySpec.subordinatePrimaryKeyColumnNames());
        }
        else if (policy == KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT){
            applyNonIdentifyIndependentPolicy(subordinate, newlyAddedFkColumns, keySpec.mappingType());
        }
        else {
            throw new IllegalArgumentException("Unsupported key identifying policy: " + policy);
        }
    }

    private List<SchemaColumn> createAndAttachForeignKeyGroup(SchemaTable subordinate, SchemaTable dominant, KeySpecConstraint keySpecConstraint) {

        if (!dominant.hasPrimaryKey()) {
                throw new IllegalStateException("참조 대상 테이블에 PK가 없음: " + dominant.getTableName());
            }

        ForeignKeyColumnGroup fkGroup =
                new ForeignKeyColumnGroup(createForeignKeyGroupName(subordinate, dominant), dominant);

        subordinate.addForeignKeyColumnGroup(fkGroup);

        List<SchemaColumn> createdColumns = new ArrayList<>();

        for (SchemaColumn pkColumn : dominant.getPrimaryKeys()) {
            // subordinate에 추가하기 위한 새로운 FK 컬럼 생성
            SchemaColumn fkColumn = createFkColumn(dominant, pkColumn, keySpecConstraint);

            // 실제 컬럼을 테이블에 추가한다
            subordinate.addColumn(fkColumn);

            // 테이블에 컬럼 추가
            fkGroup.addColumnPair(fkColumn, pkColumn);
            createdColumns.add(fkColumn);
        }
        return createdColumns;
    }

    private String createForeignKeyGroupName(SchemaTable subordinate, SchemaTable dominant) {
        return "FK_"+subordinate.getTableName()+"_"+dominant.getTableName();
    }

    /**
     * 식별 관계 매핑 지원
     * <p> 기존 PK + 새 FK 컬럼들을 합쳐 최종 PK를 다시 구성한다.
     * @param subordinate
     * @param fkColumns
     */
    private void applyIdentifyingPolicy(SchemaTable subordinate, List<SchemaColumn> fkColumns) {

        /**
         * 자식 테이블에 PK가 존재하지 않았다면 복합 FK가 그대로 PK가 된다.
         * 자식 테이블에 PK가 이미 존재했다면, 복합 FK와 기존 PK를 합쳐서 새로운 복합 PK를 만든다.
         */
        PrimaryKeyGroup pkGroup = subordinate.getPrimaryKeyGroup();

        if (pkGroup == null) {
            pkGroup = new PrimaryKeyGroup("PK_"+subordinate.getTableName());
            subordinate.setPrimaryKeyGroup(pkGroup);
        }

        for (SchemaColumn fkColumn : distinctByColumnName(fkColumns)) {
            pkGroup.addColumn(fkColumn);

        }
//        // 자식 테이블이 기존에 가지고 있던 PK들
//        List<SchemaColumn> combined = new ArrayList<>(subordinate.getPrimaryKeys());
//        // 새로 만든 FK 컬럼
//        combined.addAll(fkColumns);
//
//        rebuildPrimaryKeyGroup(subordinate, combined);

    }

    @Deprecated
    private void rebuildPrimaryKeyGroup(SchemaTable table, List<SchemaColumn> pkColumns) {
        List<SchemaColumn> orderedDistinctColumns = distinctByColumnName(pkColumns);

        PrimaryKeyGroup pkGroup = table.getPrimaryKeyGroup();

        if (pkGroup == null) {
            pkGroup = new PrimaryKeyGroup("PK_" + table.getTableName());
            table.setPrimaryKeyGroup(pkGroup);
        } else {
            List<SchemaColumn> existingColumns = new ArrayList<>(table.getPrimaryKeys());
            for (SchemaColumn existingColumn : existingColumns) {
                pkGroup.removeColumn(existingColumn);
            }
        }

        for (SchemaColumn column : orderedDistinctColumns) {
            pkGroup.addColumn(column);
        }
    }

    private void applyNonIdentifyIndependentPolicy(SchemaTable subordinate, List<SchemaColumn> fkColumns, RelationMappingType mappingType) {

        // subordinate table의 pk가 존재하지 않으면 작업 중단하고 사용자에게 PK 생성 요구 메시지 전달
        // 피드백 루프
        // 나중에 구현
        if (!subordinate.hasPrimaryKey()) {
            throw new IllegalArgumentException("Non-identifying policy requires at least one primary key");
        }

        if (mappingType != RelationMappingType.ONE_TO_MANY) {
            applyUniquePolicy(subordinate, fkColumns);
        }
    }

    private void applyUniquePolicy(SchemaTable subordinate, List<SchemaColumn> columns) {
        List<SchemaColumn> uniqueColumns = distinctByColumnName(columns);

        if (uniqueColumns.isEmpty())
            return;

        // 단일 유니크 컬럼으로 추가
        if (uniqueColumns.size() == 1) {
            SchemaColumn column = uniqueColumns.get(0);
            if (!column.hasConstraint(ConstraintType.UNIQUE_KEY)) {
                Constraint unique = ConstraintFactory.createConstraint(ConstraintType.UNIQUE_KEY, null);
                column.addConstraint(unique);
            }
            return;
        }

        // 복합 유니크 컬럼으로 추가
        CompositeColumnGroup uniqueGroup = new CompositeColumnGroup(createCompositeUniqueGroupName(subordinate, uniqueColumns));
        subordinate.addCompositeColumnGroup(uniqueGroup);

        for (SchemaColumn column : uniqueColumns) {
            uniqueGroup.addColumn(column);
        }
    }

    private List<SchemaColumn> distinctByColumnName(List<SchemaColumn> columns) {
        Map<String, SchemaColumn> orderedmap = new LinkedHashMap<>();

        for (SchemaColumn column : columns) {
            orderedmap.putIfAbsent(column.getName(), column);
        }

        return new ArrayList<>(orderedmap.values());
    }

    private String createCompositeUniqueGroupName(SchemaTable subordinate, List<SchemaColumn> uniqueColumns) {
        String joinedNames = uniqueColumns.stream()
                .map(SchemaColumn::getName)
                .reduce((a,b) -> a+"_"+b)
                .orElse("columns");
        return "UQ_"+subordinate.getTableName()+"_"+joinedNames;
    }

    private void applyNonIdentifyCompositePolicy(
            SchemaTable subordinate,
            List<SchemaColumn> fkColumns,
            List<String> subordinatePrimaryKeyColumnNames
    ) {
        // subordinate table의 pk가 존재하면 작업 중단하고 사용자에게 PK 자동 삭제 유무 메시지 전달
        // 피드백 루프
        // 나중에 구현
        if (subordinate.hasPrimaryKey()) {
            throw new IllegalArgumentException("Non-identifying policy does not require any primary keys");
        }

        PrimaryKeyGroup pkGroup = new PrimaryKeyGroup("PK_" + subordinate.getTableName());
        subordinate.setPrimaryKeyGroup(pkGroup);

        for (SchemaColumn fkColumn : distinctByColumnName(fkColumns)) {
            pkGroup.addColumn(fkColumn);
        }

        for (String columnName : subordinatePrimaryKeyColumnNames) {
            SchemaColumn column = subordinate.getColumnByName(columnName);
            if (column == null) {
                throw new IllegalStateException("Primary key column not found in subordinate table: " + columnName);
            }
            pkGroup.addColumn(column);
        }
    }

    private SchemaColumn createFkColumn(SchemaTable dominant, SchemaColumn referencedPkColumn, KeySpecConstraint constraint) {
        if (referencedPkColumn == null) {
            throw new NullPointerException("column not found");
        }

        // FK 컬럼의 이름을 설정한 후 컬럼 객체를 생성한다.
        String fkName = fkNameCreator(dominant.getTableName(), referencedPkColumn.getName());
        SchemaColumn fk = new SchemaColumn(fkName, referencedPkColumn.getType());

        if (constraint.needNotNull()) {
            fk.addConstraint(ConstraintFactory.createConstraint(ConstraintType.NOT_NULL, null));
        }
        if (constraint.needUnique()) {
            fk.addConstraint(ConstraintFactory.createConstraint(ConstraintType.UNIQUE_KEY, null));
        }

        return fk;
    }

    /**
     * 나중에 user policy와 합쳐 별도의 클래스로 생성할 것임
     * @return
     */
    private String fkNameCreator(String dominantPKName, String subordinateName) {
        return dominantPKName + "." + subordinateName;
    }


}
