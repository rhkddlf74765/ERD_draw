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
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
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
            // dominant의 PK 가져옴
            List<SchemaColumn> pkColumns = dominant.getPrimaryKeys();
            for (SchemaColumn pkColumn : pkColumns) {
                // subordinate에 추가하기 위한 새로운 FK 컬럼 생성
                SchemaColumn fkColumn = createFkColumn(dominant, pkColumn, keySpec.keySpecConstraint());

                // 테이블에 컬럼 추가
                subordinate.addColumn(fkColumn);
                newlyAddedFkColumns.add(fkColumn);
            }
        }

        KeyIdentifyingPolicy policy = keySpec.keyIdentifyingPolicy();

        // 식별 관계: 생성한 FK를 그대로 PK로 이용
        if (policy == KeyIdentifyingPolicy.IDENTIFY) {
            applyIdentifyingPolicy(subordinate, newlyAddedFkColumns);
        }
        else if (policy == KeyIdentifyingPolicy.NON_IDENTIFY_COMPOSITE) {
            // FK들로 복합PK 생성 후 저장
            // 별도의 PK가 존재하지 않음
            applyNonIdentifyCompositePolicy(subordinate, newlyAddedFkColumns);
        }
        else if (policy == KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT){
            applyNonIdentifyIndependentPolicy(subordinate, newlyAddedFkColumns, keySpec.mappingType());
        }
        else {
            throw new IllegalArgumentException("Unsupported key identifying policy: " + policy);
        }



    }

    /**
     * 식별 관계 매핑 지원
     * @param subordinate
     * @param fkColumns
     */
    private void applyIdentifyingPolicy(SchemaTable subordinate, List<SchemaColumn> fkColumns) {

        /**
         * 자식 테이블에 PK가 존재하지 않았다면 복합 FK가 그대로 PK가 된다.
         * 자식 테이블에 PK가 이미 존재했다면, 복합 FK와 기존 PK를 합쳐서 새로운 복합 PK를 만든다.
         */
        // 자식 테이블이 기존에 가지고 있던 PK들
        List<SchemaColumn> existingPks = new ArrayList<>(subordinate.getPrimaryKeys());

        // 기존 PK + 부모로부터 물려받은 FK = 최종 복합 PK 컬럼 목록
        List<SchemaColumn> combinedPks = new ArrayList<>(existingPks);
        combinedPks.addAll(fkColumns);

        AtomicInteger positionCounter = new AtomicInteger(0);

        // Identifying Policy를 Full_identify와 Composite_identify로 나누지 않음
        List<ConstraintColumn> compositePks = combinedPks.stream()
                .map(col -> new ConstraintColumn(col, positionCounter.getAndIncrement()))
                .toList();

        // 자식 테이블에 있던 기존의 PK 테이블 제약조건(Group)을 모두 삭제한다.
        subordinate.getConstraintBundles().removeIf(tc -> tc.hasType(ConstraintType.PRIMARY_KEY));

        // 새로운 테이블 제약조건(Group)을 생성한 후 자식 테이블에 추가
        ConstraintBundle compositePk = new ConstraintBundle(
                "PK_"+subordinate.getTableName(),
                compositePks
        );

        compositePk.addType(ConstraintType.PRIMARY_KEY);
        compositePk.addType(ConstraintType.FOREIGN_KEY);

        subordinate.addTableConstraint(compositePk);
    }

    private void applyNonIdentifyIndependentPolicy(SchemaTable subordinate, List<SchemaColumn> fkColumns, RelationMappingType mappingType) {

        // subordinate table의 pk 반환
        List<SchemaColumn> existingPks = new ArrayList<>(subordinate.getPrimaryKeys());

        // subordinate table의 pk가 존재하지 않으면 작업 중단하고 사용자에게 PK 생성 요구 메시지 전달
        // 피드백 루프
        // 나중에 구현
        if (existingPks.isEmpty()) {
            throw new IllegalArgumentException("Non-identifying policy requires at least one primary key");
        }

        AtomicInteger positionCounter = new AtomicInteger(0);

        // FK를 그대로 묶는다.
        List<ConstraintColumn> compositePks = fkColumns.stream()
                .map(col -> new ConstraintColumn(col, positionCounter.getAndIncrement()))
                .toList();

        // 묶은 bundle을 UNiQUE로 설정
        ConstraintBundle compositePk = new ConstraintBundle(
                "FK_"+subordinate.getTableName(),
                compositePks
        );
        // 1:N에는 Unique를 붙이지 않는다.
        if (mappingType != RelationMappingType.ONE_TO_MANY) {
            compositePk.addType(ConstraintType.UNIQUE_KEY);
        }
        compositePk.addType(ConstraintType.FOREIGN_KEY);

        subordinate.addTableConstraint(compositePk);
    }

    private void applyNonIdentifyCompositePolicy(SchemaTable subordinate, List<SchemaColumn> fkColumns) {
        // subordinate table의 pk 반환
        List<SchemaColumn> existingPks = new ArrayList<>(subordinate.getPrimaryKeys());

        // subordinate table의 pk가 존재하면 작업 중단하고 사용자에게 PK 자동 삭제 유무 메시지 전달
        // 피드백 루프
        // 나중에 구현
        if (!existingPks.isEmpty()) {
            throw new IllegalArgumentException("Non-identifying policy does not require any primary keys");
        }

        AtomicInteger positionCounter = new AtomicInteger(0);

        // FK를 그대로 묶는다.
        List<ConstraintColumn> compositePks = fkColumns.stream()
                .map(col -> new ConstraintColumn(col, positionCounter.getAndIncrement()))
                .toList();

        // 묶은 bundle을 UNiQUE로 설정
        ConstraintBundle compositePk = new ConstraintBundle(
                "FK_"+subordinate.getTableName(),
                compositePks
        );
        compositePk.addType(ConstraintType.PRIMARY_KEY);
        compositePk.addType(ConstraintType.FOREIGN_KEY);

        subordinate.addTableConstraint(compositePk);
    }

    private SchemaColumn createFkColumn(SchemaTable dominant, SchemaColumn pkColumn, KeySpecConstraint constraint) {
        if (pkColumn == null) {
            throw new NullPointerException("column not found");
        }

        // FK 컬럼의 이름을 설정한 후 컬럼 객체를 생성한다.
        String fkName = fkNameCreator(dominant.getTableName(), pkColumn.getName());
        SchemaColumn fk = new SchemaColumn(fkName, pkColumn.getType());

        // FK 컬럼에 제약 조건들을 추가한다.
        // FK 제약 조건 추가
        Constraint con = ConstraintFactory.createConstraint(
                ConstraintType.FOREIGN_KEY,
                List.of(dominant.getId().toString(), pkColumn.getId().toString())
        );

        fk.addConstraint(con);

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
