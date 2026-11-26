package com.example.ERD_generator.application.Transformer.erd2rel.pipeline;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecConstraint;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * RelationshipType을 relational model로 매핑하기 위해 fk를 생성하고 테이블 간에 연결시켜준다.
 */
@Component
public class RelationshipLinker {

    /**
     * subordinate 테이블에 dominant 테이블마다 FK 그룹을 만들고, 명세의 식별 정책에 따라 PK를 구성한다.
     * 같은 테이블이 dominant로 여러 번 오면(재귀 관계, 반복 참여) 순번으로 FK 이름을 구분한다.
     *
     * @param subordinate FK를 받을 테이블
     * @param dominants 참조할 테이블. 관계의 참여 순서와 같고, 같은 테이블이 여러 번 올 수 있다
     * @param keySpec 관계 매핑 명세
     */
    public void link(SchemaTable subordinate, List<SchemaTable> dominants, KeySpec keySpec) {

        // 새로 만들게 된 FK 컬럼 리스트
        List<SchemaColumn> newlyAddedFkColumns = new ArrayList<>();

        Map<String, Integer> totalByTable = countByTableName(dominants);
        Map<String, Integer> seenByTable = new HashMap<>();

        // 실제 fk 관련 컬럼 생성
        for (SchemaTable dominant : dominants) {
            int occurrence = nextOccurrence(dominant, totalByTable, seenByTable);
            String prefix = foreignKeyPrefix(dominant, keySpec, occurrence);
            List<SchemaColumn> fkColumnsForThisDominant =
                    createAndAttachForeignKeyGroup(subordinate, dominant, prefix, keySpec.keySpecConstraint());
            newlyAddedFkColumns.addAll(fkColumnsForThisDominant);
        }

        applyKeyPolicy(subordinate, newlyAddedFkColumns, keySpec);
    }

    /**
     * dominant 테이블 이름별로 몇 번 나오는지 센다.
     *
     * @param dominants 참조할 테이블
     * @return 테이블 이름별 등장 횟수
     */
    private Map<String, Integer> countByTableName(List<SchemaTable> dominants) {
        Map<String, Integer> counts = new HashMap<>();
        for (SchemaTable dominant : dominants) {
            counts.merge(dominant.getTableName(), 1, Integer::sum);
        }
        return counts;
    }

    /**
     * 이 dominant가 같은 테이블 중 몇 번째인지 돌려준다.
     *
     * @param dominant 현재 dominant 테이블
     * @param totalByTable 테이블 이름별 전체 등장 횟수
     * @param seenByTable 지금까지 처리한 테이블 이름별 횟수. 이 메서드가 갱신한다
     * @return 한 번만 나오는 테이블이면 0, 여러 번 나오면 1부터 시작하는 순번
     */
    private int nextOccurrence(SchemaTable dominant, Map<String, Integer> totalByTable, Map<String, Integer> seenByTable) {
        String name = dominant.getTableName();
        int seen = seenByTable.merge(name, 1, Integer::sum);
        if (totalByTable.get(name) == 1) {
            return 0;
        }
        return seen;
    }

    /**
     * FK 컬럼 이름과 FK 그룹 이름의 앞부분을 정한다.
     * <ul>
     *     <li>관계가 아닌 명세(다중값 속성): {@code 참조테이블}</li>
     *     <li>연결 테이블(M:N, N항): {@code 참조테이블}, 같은 테이블이 반복되면 {@code 참조테이블_순번}</li>
     *     <li>엔티티 테이블(1:N, 1:1): {@code 관계이름.참조테이블}. 같은 두 엔티티 사이의 여러 관계와 재귀 관계를 구분한다</li>
     * </ul>
     *
     * @param dominant 참조할 테이블
     * @param keySpec 관계 매핑 명세
     * @param occurrence 같은 테이블 중 순번. 반복되지 않으면 0
     * @return FK 이름의 앞부분
     */
    private String foreignKeyPrefix(SchemaTable dominant, KeySpec keySpec, int occurrence) {
        String dominantName = dominant.getTableName();

        if (keySpec.relationshipName() == null) {
            return dominantName;
        }

        if (keySpec.mappingType().isNeedsJuctionTable()) {
            if (occurrence == 0) {
                return dominantName;
            }
            return dominantName + "_" + occurrence;
        }

        return keySpec.relationshipName() + "." + dominantName;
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

    /**
     * dominant의 PK마다 FK 컬럼을 만들어 subordinate에 추가하고, 하나의 FK 그룹으로 묶는다.
     *
     * @param subordinate FK를 받을 테이블
     * @param dominant 참조할 테이블
     * @param prefix FK 컬럼·그룹 이름의 앞부분 ({@link #foreignKeyPrefix})
     * @param keySpecConstraint FK 컬럼 제약
     * @return 만든 FK 컬럼
     * @throws IllegalStateException dominant에 PK가 없는 경우
     */
    private List<SchemaColumn> createAndAttachForeignKeyGroup(
            SchemaTable subordinate,
            SchemaTable dominant,
            String prefix,
            KeySpecConstraint keySpecConstraint
    ) {

        if (!dominant.hasPrimaryKey()) {
                throw new IllegalStateException("참조 대상 테이블에 PK가 없음: " + dominant.getTableName());
            }

        ForeignKeyColumnGroup fkGroup =
                new ForeignKeyColumnGroup(createForeignKeyGroupName(subordinate, prefix), dominant);

        subordinate.addForeignKeyColumnGroup(fkGroup);

        List<SchemaColumn> createdColumns = new ArrayList<>();

        for (SchemaColumn pkColumn : dominant.getPrimaryKeys()) {
            // subordinate에 추가하기 위한 새로운 FK 컬럼 생성
            SchemaColumn fkColumn = createFkColumn(prefix, pkColumn, keySpecConstraint);

            // 실제 컬럼을 테이블에 추가한다
            subordinate.addColumn(fkColumn);

            // 테이블에 컬럼 추가
            fkGroup.addColumnPair(fkColumn, pkColumn);
            createdColumns.add(fkColumn);
        }
        return createdColumns;
    }

    /**
     * FK 그룹(제약) 이름을 만든다: {@code FK_테이블_앞부분}. 앞부분의 점은 밑줄로 바꾼다.
     *
     * @param subordinate FK를 받을 테이블
     * @param prefix FK 이름의 앞부분
     * @return FK 그룹 이름
     */
    private String createForeignKeyGroupName(SchemaTable subordinate, String prefix) {
        return "FK_" + subordinate.getTableName() + "_" + prefix.replace('.', '_');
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

    /**
     * 참조할 PK 컬럼 하나에 대한 FK 컬럼을 만든다. 이름은 {@code 앞부분.PK이름}이다.
     *
     * @param prefix FK 이름의 앞부분
     * @param referencedPkColumn 참조할 PK 컬럼
     * @param constraint FK 컬럼 제약
     * @return 만든 FK 컬럼 (테이블에는 아직 추가하지 않음)
     * @throws NullPointerException 참조할 PK 컬럼이 없는 경우
     */
    private SchemaColumn createFkColumn(String prefix, SchemaColumn referencedPkColumn, KeySpecConstraint constraint) {
        if (referencedPkColumn == null) {
            throw new NullPointerException("column not found");
        }

        // FK 컬럼의 이름을 설정한 후 컬럼 객체를 생성한다.
        String fkName = fkNameCreator(prefix, referencedPkColumn.getName());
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
