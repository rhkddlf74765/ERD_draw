package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * RelationshipType을 relational model로 매핑하기 위해 fk를 생성하고 테이블 간에 연결시켜준다.
 */
@Component
public class RelationshipLinker {

    public void link(SchemaTable subordinate, List<SchemaTable> dominants, KeySpec keySpec) {

        // 실제 fk 관련 컬럼 생성
        for (SchemaTable dominant : dominants) {
            List<SchemaColumn> pkColumns = dominant.getPrimaryKeys();
            for (SchemaColumn pkColumn : pkColumns) {
                SchemaColumn fkColumn = createFkColumn(dominant, pkColumn, keySpec.keySpecConstraint());
                subordinate.addColumn(fkColumn);
            }
        }

    }

    private SchemaColumn createFkColumn(SchemaTable dominant, SchemaColumn pkColumn, KeySpecConstraint constraint) {
        if (pkColumn == null) {
            throw new NullPointerException("column not found");
        }

        // FK 컬럼의 이름을 설정한 후 컬럼 객체를 생성한다.
        String fkName = fkNameCreator(dominant.getTableName(), pkColumn.getName());
        SchemaColumn fk = new SchemaColumn(fkName, pkColumn.getType());

        // FK 컬럼에 제약 조건들을 추가한다.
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
