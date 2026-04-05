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
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RelationshipLinkerTest {

    private RelationshipLinker linker;
    private final Long userId = 1L;

    @BeforeEach
    void setUp() {
        linker = new RelationshipLinker();
    }

    private SchemaTable createTableWithPrimaryKey(String tableName, String pkName) {
        SchemaTable table = new SchemaTable(tableName, userId);

        SchemaColumn pk = new SchemaColumn(pkName, AttributeType.INT);
        table.addColumn(pk);

        PrimaryKeyGroup pkGroup = new PrimaryKeyGroup("PK_" + tableName);
        table.setPrimaryKeyGroup(pkGroup);
        pkGroup.addColumn(pk);

        return table;
    }

    @Test
    @DisplayName("식별 관계(IDENTIFY): 부모 PK가 자식 FK로 추가되고 동시에 자식 PK가 된다")
    void link_identifyingPolicy_singleDominant() {
        SchemaTable dominant = createTableWithPrimaryKey("Parent", "id");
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
        assertThat(subordinate.getColumns().get(0).getName()).isEqualTo("Parent.id");

        assertThat(subordinate.getForeignKeyColumnGroups()).hasSize(1);
        ForeignKeyColumnGroup fkGroup = subordinate.getForeignKeyColumnGroups().get(0);
        assertThat(fkGroup.getReferencedTable()).isEqualTo(dominant);
        assertThat(fkGroup.getMembers()).hasSize(1);
        assertThat(fkGroup.getMembers().get(0).getLocalColumn().getName()).isEqualTo("Parent.id");
        assertThat(fkGroup.getMembers().get(0).getReferencedColumn().getName()).isEqualTo("id");

        assertThat(subordinate.hasPrimaryKey()).isTrue();
        assertThat(subordinate.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("Parent.id");
    }

    @Test
    @DisplayName("식별 관계(IDENTIFY): 여러 dominant의 PK는 하나의 PK 그룹으로 합쳐지고 FK 그룹은 dominant별로 생성된다")
    void link_identifyingPolicy_multipleDominants() {
        SchemaTable dominantA = createTableWithPrimaryKey("ParentA", "id");
        SchemaTable dominantB = createTableWithPrimaryKey("ParentB", "code");
        SchemaTable subordinate = new SchemaTable("Child", userId);

        KeySpec keySpec = new KeySpec(
                List.of("ParentA", "ParentB"),
                "Child",
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.IDENTIFY,
                new KeySpecConstraint(true, false)
        );

        linker.link(subordinate, List.of(dominantA, dominantB), keySpec);

        assertThat(subordinate.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactly("ParentA.id", "ParentB.code");

        assertThat(subordinate.getForeignKeyColumnGroups()).hasSize(2);

        assertThat(subordinate.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("ParentA.id", "ParentB.code");
    }

    @Test
    @DisplayName("비식별 복합 관계(NON_IDENTIFY_COMPOSITE): 기존 PK가 없으면 FK 컬럼 전체가 PK가 된다")
    void link_nonIdentifyCompositePolicy() {
        SchemaTable dominant = createTableWithPrimaryKey("Parent", "id");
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
        assertThat(subordinate.getColumns().get(0).getName()).isEqualTo("Parent.id");

        assertThat(subordinate.hasPrimaryKey()).isTrue();
        assertThat(subordinate.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("Parent.id");

        assertThat(subordinate.getForeignKeyColumnGroups()).hasSize(1);
    }

    @Test
    @DisplayName("비식별 독립 관계(NON_IDENTIFY_INDEPENDENT): 자식 PK가 없으면 예외 발생")
    void link_nonIdentifyIndependentPolicy_withoutPrimaryKey_throws() {
        SchemaTable dominant = createTableWithPrimaryKey("Parent", "id");
        SchemaTable subordinate = new SchemaTable("Child", userId);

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
    @DisplayName("비식별 독립 관계(NON_IDENTIFY_INDEPENDENT): 단일 FK + 1:1이면 FK 컬럼에 UNIQUE가 부여된다")
    void link_nonIdentifyIndependentPolicy_singleFk_uniqueConstraintAddedToColumn() {
        SchemaTable dominant = createTableWithPrimaryKey("Parent", "id");
        SchemaTable subordinate = createTableWithPrimaryKey("Child", "child_id");

        KeySpec keySpec = new KeySpec(
                List.of("Parent"),
                "Child",
                RelationMappingType.ONE_TO_ONE,
                KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT,
                new KeySpecConstraint(true, false)
        );

        linker.link(subordinate, List.of(dominant), keySpec);

        assertThat(subordinate.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactly("child_id", "Parent.id");

        SchemaColumn fkColumn = subordinate.getColumnByName("Parent.id");
        assertThat(fkColumn).isNotNull();
        assertThat(fkColumn.hasConstraint(ConstraintType.UNIQUE_KEY)).isTrue();

        assertThat(subordinate.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("child_id");

        assertThat(subordinate.getCompositeColumnGroups()).isEmpty();
    }

    @Test
    @DisplayName("비식별 독립 관계(NON_IDENTIFY_INDEPENDENT): 여러 FK + 1:1이면 하나의 Composite 그룹으로 UNIQUE가 구성된다")
    void link_nonIdentifyIndependentPolicy_multipleFk_uniqueCompositeGroupCreated() {
        SchemaTable dominantA = createTableWithPrimaryKey("ParentA", "id");
        SchemaTable dominantB = createTableWithPrimaryKey("ParentB", "code");
        SchemaTable subordinate = createTableWithPrimaryKey("Child", "child_id");

        KeySpec keySpec = new KeySpec(
                List.of("ParentA", "ParentB"),
                "Child",
                RelationMappingType.ONE_TO_ONE,
                KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT,
                new KeySpecConstraint(true, false)
        );

        linker.link(subordinate, List.of(dominantA, dominantB), keySpec);

        assertThat(subordinate.getForeignKeyColumnGroups()).hasSize(2);
        assertThat(subordinate.getCompositeColumnGroups()).hasSize(1);

        CompositeColumnGroup compositeGroup = subordinate.getCompositeColumnGroups().get(0);
        assertThat(compositeGroup.getMembers())
                .extracting(member -> member.getColumn().getName())
                .containsExactly("ParentA.id", "ParentB.code");

        assertThat(subordinate.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("child_id");
    }
}