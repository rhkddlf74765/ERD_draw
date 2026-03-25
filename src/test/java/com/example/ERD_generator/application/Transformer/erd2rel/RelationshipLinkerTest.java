package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecConstraint;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationshipLinker;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.ConstraintBundle;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class RelationshipLinkerTest {

    private RelationshipLinker linker;
    private final Long userId = 1L;

    @BeforeEach
    void setUp() {
        linker = new RelationshipLinker();
    }

    private SchemaTable createDominantTable(String name, Long dominantId, Long pkId, String pkName) {
        SchemaTable dominant = new SchemaTable(name, userId);
        dominant.setId(dominantId);

        SchemaColumn pk = new SchemaColumn(pkName, AttributeType.INT);
        pk.addConstraint(ConstraintFactory.createConstraint(ConstraintType.PRIMARY_KEY, null));

        pk.setId(pkId);
        dominant.addColumn(pk);

//        ConstraintBundle pkConstraint = new ConstraintBundle("PK_" + name, List.of(
//                new ConstraintColumn(pk, 0)
//        ));
//        pkConstraint.addType(ConstraintType.PRIMARY_KEY);
//        dominant.addTableConstraint(pkConstraint);
        
        return dominant;
    }

    @Test
    @DisplayName("식별 관계(IDENTIFY) 매핑 테스트: 부모의 PK가 자식의 복합 PK로 추가된다")
    void linkIdentifyingPolicy() {
        SchemaTable dominant = createDominantTable("Parent", 100L, 10L, "id");
        SchemaTable subordinate = new SchemaTable("Child", userId);

        KeySpec keySpec = new KeySpec(
                List.of("Parent"),
                "Child",
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.IDENTIFY,
                new KeySpecConstraint(true, false)
        );

        linker.link(subordinate, List.of(dominant), keySpec);

        assertThat(subordinate.getColumns()).hasSize(1);
        SchemaColumn fkColumn = subordinate.getColumns().get(0);
        assertThat(fkColumn.getName()).isEqualTo("Parent.id");

        List<ConstraintBundle> constraints = subordinate.getConstraintBundles();
        assertThat(constraints).hasSize(1);
        
        ConstraintBundle pkBundle = constraints.get(0);
        assertThat(pkBundle.hasType(ConstraintType.PRIMARY_KEY)).isTrue();
        assertThat(pkBundle.hasType(ConstraintType.FOREIGN_KEY)).isTrue();
        assertThat(pkBundle.getColumns()).hasSize(1);
        assertThat(pkBundle.getColumns().get(0)).isEqualTo(fkColumn);
    }

    @Test
    @DisplayName("비식별 복합 관계(NON_IDENTIFY_COMPOSITE) 매핑 테스트: 자식의 PK가 없어야 성공")
    void linkNonIdentifyCompositePolicy() {
        SchemaTable dominant = createDominantTable("Parent", 100L, 10L, "id");
        SchemaTable subordinate = new SchemaTable("Child", userId);

        KeySpec keySpec = new KeySpec(
                List.of("Parent"),
                "Child",
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.NON_IDENTIFY_COMPOSITE,
                new KeySpecConstraint(true, false)
        );

        linker.link(subordinate, List.of(dominant), keySpec);

        assertThat(subordinate.getColumns()).hasSize(1);
        
        List<ConstraintBundle> constraints = subordinate.getConstraintBundles();
        assertThat(constraints).hasSize(1);
        
        ConstraintBundle pkBundle = constraints.get(0);
        assertThat(pkBundle.hasType(ConstraintType.PRIMARY_KEY)).isTrue();
        assertThat(pkBundle.hasType(ConstraintType.FOREIGN_KEY)).isTrue();
    }

    @Test
    @DisplayName("비식별 독립 관계(NON_IDENTIFY_INDEPENDENT) 매핑 시 자식에 PK가 없으면 예외 발생")
    void linkNonIdentifyIndependentPolicyWithoutPK() {
        SchemaTable dominant = createDominantTable("Parent", 100L, 10L, "id");
        SchemaTable subordinate = new SchemaTable("Child", userId); // PK 없음

        KeySpec keySpec = new KeySpec(
                List.of("Parent"),
                "Child",
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT,
                new KeySpecConstraint(true, false)
        );

        assertThatThrownBy(() -> linker.link(subordinate, List.of(dominant), keySpec))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Non-identifying policy requires at least one primary key");
    }

    @Test
    @DisplayName("비식별 독립 관계(NON_IDENTIFY_INDEPENDENT) 매핑 테스트: 1:N 이외에는 UNIQUE 부여")
    void linkNonIdentifyIndependentPolicyWithPK() {
        SchemaTable dominant = createDominantTable("Parent", 100L, 10L, "id");
        
        // 자식 테이블 (PK 있음)
        SchemaTable subordinate = createDominantTable("Child", 200L, 20L, "child_id");

        KeySpec keySpec = new KeySpec(
                List.of("Parent"),
                "Child",
                RelationMappingType.ONE_TO_ONE, // 1:N 아님
                KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT,
                new KeySpecConstraint(true, false)
        );

        linker.link(subordinate, List.of(dominant), keySpec);

        // 자식 테이블에는 기존 PK 1개 + 부모 FK 1개
        assertThat(subordinate.getColumns()).hasSize(2);
        
        // 제약조건 검증
        List<ConstraintBundle> constraints = subordinate.getConstraintBundles();
        assertThat(constraints).hasSize(2);

        ConstraintBundle fkBundle = constraints.stream()
                .filter(c -> c.hasType(ConstraintType.FOREIGN_KEY))
                .findFirst()
                .orElseThrow();
                
        // 1:1 관계이므로 UNIQUE 제약이 있어야 함
        assertThat(fkBundle.hasType(ConstraintType.UNIQUE_KEY)).isTrue();
    }
}