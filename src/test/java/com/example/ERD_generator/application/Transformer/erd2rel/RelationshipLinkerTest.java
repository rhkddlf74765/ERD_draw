package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.*;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationshipLinker;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.exception.MissingPrimaryKeyException;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("관계의 관계형 연결 (PK·FK 구성)")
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
    @DisplayName("1:1 비식별 관계에서 부모가 복합 PK이면 FK 그룹은 복합 FK로 생성되고, 현재 구현상 각 FK 컬럼 UNIQUE + 복합 UNIQUE 그룹이 함께 생긴다")
    void link_oneToOneIndependent_withCompositeParentPk() {
        SchemaTable parent = new SchemaTable("Account", userId);

        SchemaColumn tenantId = new SchemaColumn("tenant_id", AttributeType.INT);
        SchemaColumn accountId = new SchemaColumn("account_id", AttributeType.INT);
        parent.addColumn(tenantId);
        parent.addColumn(accountId);

        PrimaryKeyGroup parentPk = new PrimaryKeyGroup("PK_Account");
        parent.setPrimaryKeyGroup(parentPk);
        parentPk.addColumn(tenantId);
        parentPk.addColumn(accountId);

        SchemaTable child = createTableWithPrimaryKey("Profile", "profile_id");

        KeySpec keySpec = new KeySpec(
                List.of("Account"),
                "Profile",
                RelationMappingType.ONE_TO_ONE,
                KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT,
                new KeySpecConstraint(true, true)
        );

        linker.link(child, List.of(parent), keySpec);

        assertThat(child.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactly("profile_id", "Account.tenant_id", "Account.account_id");

        assertThat(child.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("profile_id");

        assertThat(child.getForeignKeyColumnGroups()).hasSize(1);
        ForeignKeyColumnGroup fkGroup = child.getForeignKeyColumnGroups().get(0);

        assertThat(fkGroup.getMembers())
                .extracting(member -> member.getLocalColumn().getName())
                .containsExactly("Account.tenant_id", "Account.account_id");

        SchemaColumn fk1 = child.getColumnByName("Account.tenant_id");
        SchemaColumn fk2 = child.getColumnByName("Account.account_id");

        assertThat(fk1.hasConstraint(ConstraintType.UNIQUE_KEY)).isTrue();
        assertThat(fk2.hasConstraint(ConstraintType.UNIQUE_KEY)).isTrue();

        assertThat(child.getCompositeColumnGroups()).hasSize(1);
        assertThat(child.getCompositeColumnGroups().get(0).getMembers())
                .extracting(member -> member.getColumn().getName())
                .containsExactly("Account.tenant_id", "Account.account_id");
    }

    @Test
    @DisplayName("식별 관계에서 자식이 기존 PK를 가지고 있으면 새 FK가 기존 PK 뒤에 append 된다")
    void link_identifyingPolicy_appendsFkAfterExistingPk() {
        SchemaTable parent = createTableWithPrimaryKey("Order", "order_id");
        SchemaTable child = createTableWithPrimaryKey("OrderItem", "item_seq");

        KeySpec keySpec = new KeySpec(
                List.of("Order"),
                "OrderItem",
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.IDENTIFY,
                new KeySpecConstraint(true, false)
        );

        linker.link(child, List.of(parent), keySpec);

        assertThat(child.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("item_seq", "Order.order_id");

        assertThat(child.getForeignKeyColumnGroups()).hasSize(1);
        assertThat(child.getForeignKeyColumnGroups().get(0).getMembers())
                .extracting(member -> member.getLocalColumn().getName())
                .containsExactly("Order.order_id");
    }


    @Test
    @DisplayName("참조할 엔티티에 PK가 없으면 그 엔티티 이름을 담은 PK 없음 예외가 발생한다")
    void link_dominantWithoutPrimaryKey_throwsMissingPrimaryKey() {
        // given
        SchemaTable dominant = new SchemaTable("Student", userId);
        dominant.addColumn(new SchemaColumn("id", AttributeType.INT));
        SchemaTable subordinate = createTableWithPrimaryKey("Enroll", "seq");
        KeySpec keySpec = new KeySpec(
                List.of("Student"),
                "Enroll",
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT,
                new KeySpecConstraint(true, false)
        );

        // when & then
        assertThatThrownBy(() -> linker.link(subordinate, List.of(dominant), keySpec))
                .isInstanceOf(MissingPrimaryKeyException.class)
                .extracting("entityName")
                .isEqualTo("Student");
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

    @Test
    @DisplayName("multi attribute junction table은 owner FK와 value column을 함께 복합 PK로 가진다")
    void link_multiAttribute_usesOwnerFkAndValueColumnAsCompositePrimaryKey() {
        SchemaTable owner = createTableWithPrimaryKey("User", "user_id");
        SchemaTable subordinate = new SchemaTable("User_phones", userId);
        SchemaColumn valueColumn = new SchemaColumn("phones", AttributeType.VARCHAR);
        subordinate.addColumn(valueColumn);

        KeySpec keySpec = KeySpecFactory.createForMultiAttribute("User", "User_phones", "phones");

        linker.link(subordinate, List.of(owner), keySpec);

        SchemaColumn ownerFkColumn = subordinate.getColumnByName("User.user_id");
        assertThat(ownerFkColumn).isNotNull();
        assertThat(ownerFkColumn.hasConstraint(ConstraintType.NOT_NULL)).isTrue();
        assertThat(ownerFkColumn.hasConstraint(ConstraintType.UNIQUE_KEY)).isFalse();

        assertThat(subordinate.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("User.user_id", "phones");
    }
}
