package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.application.schema.source.*;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramLayoutRearranged;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutResult;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.change.ErdNodeStyleChange;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStylePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ErDiagramAggregateTest {

    private static final Long WORKSPACE_ID = 1L;

    private ErDiagram diagram;

    @BeforeEach
    void setUp() {
        ErDiagramFactory factory =
                new ErDiagramFactory(
                        new ErdNodeStylePolicy()
                );

        diagram = factory.create(
                WORKSPACE_ID
        );
    }

    @Test
    // 엔티티 생성 결과 다이어그램에는 노드 하나가 생성되어야 한다.
    void shouldCreateEntityProjectionWhenSchemaEntityIsCreated() {
        DiagramStructureChanged changed =
                createEntity(
                        100L,
                        "Customer"
                );

        assertThat(changed.addedNodes())
                .singleElement()
                .satisfies(node -> {
                    assertThat(node.name())
                            .isEqualTo("Customer");

                    assertThat(node.type())
                            .isEqualTo(ErdNodeType.ENTITY.name());
                });

        assertThat(changed.connectedEdges())
                .isEmpty();

        assertThat(diagram.nodes())
                .hasSize(1);

        assertThat(diagram.bindingMappings())
                .containsKey(100L);
    }

    @Test
    // attribute 생성 결과 다이어그램에는 노드 한 개와 부모 노드를 잇는 엣지가 하나 생성돼야 한다.
    void shouldCreateAttributeProjectionAndConnectItToOwnerEntity() {
        createEntity(
                100L,
                "Customer"
        );

        DiagramStructureChanged changed =
                createAttribute(
                        200L,
                        100L,
                        "email"
                );

        assertThat(changed.addedNodes())
                .singleElement()
                .satisfies(node ->
                        assertThat(node.type())
                                .isEqualTo(
                                        ErdNodeType.ATTRIBUTE.name()
                                )
                );

        assertThat(changed.connectedEdges())
                .hasSize(1);

        assertThat(diagram.nodes())
                .hasSize(2);

        assertThat(diagram.edges())
                .hasSize(1);
    }

    @Test
    void shouldUpdateAttributeProjectionInPlaceWithoutCreatingDuplicateBinding() {
        createEntity(
                100L,
                "Customer"
        );
        createAttribute(
                200L,
                100L,
                "email"
        );
        DiagramNodeId originalNodeId =
                diagram.bindingMappings().get(200L);

        DiagramStructureChanged changed =
                diagram.syncWithSchemaMutation(
                        new SchemaMutationResult.SchemaUpdateResult(
                                false,
                                List.of(),
                                200L,
                                new AttributeSource(
                                        200L,
                                        "emailAddress",
                                        AttributeSourceType.SINGLE,
                                        100L,
                                        EntryType.ENTITY
                                )
                        )
                );

        assertThat(changed.changedNodes())
                .singleElement()
                .satisfies(node -> {
                    assertThat(node.id())
                            .isEqualTo(originalNodeId.value());
                    assertThat(node.labelUnderline())
                            .isFalse();
                });
        assertThat(diagram.bindingMappings().get(200L))
                .isEqualTo(originalNodeId);
        assertThat(diagram.nodes())
                .filteredOn(node -> node.getId().equals(originalNodeId))
                .singleElement()
                .satisfies(node ->
                        assertThat(node.displayName())
                                .isEqualTo("emailAddress")
                );
        assertThat(diagram.nodes()).hasSize(2);
        assertThat(diagram.edges()).hasSize(1);
    }

    @Test
    void shouldUnderlineAttributeProjectionWhenAttributeHasPrimaryKeyConstraint() {
        createEntity(
                100L,
                "Customer"
        );

        AttributeSource source =
                new AttributeSource(
                        200L,
                        "id",
                        AttributeSourceType.SINGLE,
                        100L,
                        EntryType.ENTITY,
                        true
                );

        DiagramStructureChanged changed =
                diagram.syncWithSchemaMutation(
                        new SchemaMutationResult.SchemaCreateResult(
                                source.id(),
                                source
                        )
                );

        assertThat(changed.addedNodes())
                .singleElement()
                .satisfies(node -> {
                    assertThat(node.name())
                            .isEqualTo("id");
                    assertThat(node.labelUnderline())
                            .isTrue();
                });
    }

    @Test
    void shouldReturnChangedAttributeProjectionWhenPrimaryKeyConstraintChangesInPlace() {
        createEntity(
                100L,
                "Customer"
        );
        createAttribute(
                200L,
                100L,
                "email"
        );

        DiagramStructureChanged changed =
                diagram.syncWithSchemaMutation(
                        new SchemaMutationResult.SchemaUpdateResult(
                                false,
                                List.of(),
                                200L,
                                new AttributeSource(
                                        200L,
                                        "email",
                                        AttributeSourceType.SINGLE,
                                        100L,
                                        EntryType.ENTITY,
                                        true
                                )
                        )
                );

        assertThat(changed.changedNodes())
                .singleElement()
                .satisfies(node -> {
                    assertThat(node.name())
                            .isEqualTo("email");
                    assertThat(node.labelUnderline())
                            .isTrue();
                });
    }

    @Test
    // attribute 생성 과정에 부모 스키마 객체 데이터가 담겨있지 않았다면 에러를 발생시켜야 한다.
    void shouldRejectAttributeCreationWhenOwnerEntityDoesNotExist() {
        assertThatThrownBy(() ->
                createAttribute(
                        200L,
                        999L,
                        "email"
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(
                        "Diagram binding not found"
                );

        assertThat(diagram.nodes())
                .isEmpty();

        assertThat(diagram.edges())
                .isEmpty();
    }

    @Test
    // 두 EntityType이 관계를 맺을 경우 노드는 생성되지 않고 둘을 이어주는 엣지가 생성되어야 한다.
    void shouldCreateRelationshipProjectionAndConnectAllParticipants() {
        createEntity(
                100L,
                "Customer"
        );

        createEntity(
                200L,
                "Order"
        );

        RelationshipSource relationship =
                new RelationshipSource(
                        300L,
                        "Places",
                        List.of(
                                new RelationshipParticipantSource(
                                        100L,
                                        "Customer",
                                        CardinalitySource.ONE,
                                        ParticipationSource.TOTAL
                                ),
                                new RelationshipParticipantSource(
                                        200L,
                                        "Order",
                                        CardinalitySource.MANY,
                                        ParticipationSource.PARTIAL
                                )
                        )
                );

        DiagramStructureChanged changed =
                diagram.syncWithSchemaMutation(
                        new SchemaMutationResult.SchemaCreateResult(
                                relationship.id(),
                                relationship
                        )
                );

        assertThat(changed.addedNodes())
                .singleElement()
                .satisfies(node ->
                        assertThat(node.type())
                                .isEqualTo(
                                        ErdNodeType.RELATIONSHIP.name()
                                )
                );

        assertThat(changed.connectedEdges())
                .hasSize(2);

        assertThat(changed.connectedEdges())
                .extracting(edge ->
                        edge.label().from()
                )
                .containsExactlyInAnyOrder(
                        "1",
                        "N"
                );

        assertThat(changed.connectedEdges())
                .anySatisfy(edge -> {
                    assertThat(edge.sourceEndpoint().cardinality())
                            .isEqualTo(CardinalitySource.ONE.name());
                    assertThat(edge.sourceEndpoint().participation())
                            .isEqualTo(ParticipationSource.TOTAL.name());
                })
                .anySatisfy(edge -> {
                    assertThat(edge.sourceEndpoint().cardinality())
                            .isEqualTo(CardinalitySource.MANY.name());
                    assertThat(edge.sourceEndpoint().participation())
                            .isEqualTo(ParticipationSource.PARTIAL.name());
                });
    }

    @Test
    // 존재하지 않는 EntityTYpe의 id를 참조하여 관계를 맺으려고 할 경우 에러를 발생시킨다.
    void shouldRejectRelationshipCreationWithoutModifyingGraphWhenParticipantIsMissing() {
        createEntity(
                100L,
                "Customer"
        );

        RelationshipSource relationship =
                new RelationshipSource(
                        300L,
                        "Places",
                        List.of(
                                new RelationshipParticipantSource(
                                        100L,
                                        "Customer",
                                        CardinalitySource.ONE,
                                        ParticipationSource.TOTAL
                                ),
                                new RelationshipParticipantSource(
                                        999L,
                                        "Missing",
                                        CardinalitySource.MANY,
                                        ParticipationSource.PARTIAL
                                )
                        )
                );

        assertThatThrownBy(() ->
                diagram.syncWithSchemaMutation(
                        new SchemaMutationResult.SchemaCreateResult(
                                relationship.id(),
                                relationship
                        )
                )
        )
                .isInstanceOf(IllegalStateException.class);

        assertThat(diagram.nodes())
                .hasSize(1);

        assertThat(diagram.edges())
                .isEmpty();

        assertThat(diagram.bindingMappings())
                .doesNotContainKey(300L);
    }

    @Test
    // 노드가 삭제될 경우 해당 노드를 잇는 엣지들도 함께 삭제되어야 한다.
    void shouldRemoveIncidentEdgesWhenNodeProjectionIsDeleted() {
        createEntity(
                100L,
                "Customer"
        );

        createAttribute(
                200L,
                100L,
                "email"
        );

        DiagramStructureChanged changed =
                diagram.syncWithSchemaMutation(
                        new SchemaMutationResult.SchemaDeleteResult(
                                List.of("line-1"),
                                List.of(100L)
                        )
                );

        assertThat(changed.removedNodeIds())
                .hasSize(1);

        assertThat(changed.disconnectedEdgeIds())
                .hasSize(1);

        assertThat(diagram.nodes())
                .extracting(ErDiagramNode::getNodeType)
                .containsExactly(ErdNodeType.ATTRIBUTE);

        assertThat(diagram.edges())
                .isEmpty();

        assertThat(diagram.bindingMappings())
                .doesNotContainKey(100L);
    }

    @Test
    // 그래프 내에서 스키마 도메인 객체와 노드가 바인딩 되지 않았다면
    // 스키마 도메인 객체 삭제를 반영할 수 없고, 노드를 삭제할 수 없다.
    void shouldIgnoreDeletionWhenSchemaElementHasNoDiagramBinding() {
        createEntity(
                100L,
                "Customer"
        );

        DiagramStructureChanged changed =
                diagram.syncWithSchemaMutation(
                        new SchemaMutationResult.SchemaDeleteResult(
                                List.of(),
                                List.of(999L)
                        )
                );

        assertThat(changed.isEmpty())
                .isTrue();

        assertThat(diagram.nodes())
                .hasSize(1);
    }

    @Test
    // 기존 스키마 도메인 객체가 Replace 될 경우 삭제와 생성이 발생하므로
    // 관련된 노드와 엣지가 삭제되어야 한다.
    // 또한 바인딩도 삭제되어야 한다.
    void shouldReplaceOldProjectionWhenSchemaElementIsUpdated() {
        createEntity(
                100L,
                "Customer"
        );

        EntityTypeSource updatedSource =
                new EntityTypeSource(
                        200L,
                        "Member"
                );

        DiagramStructureChanged changed =
                diagram.syncWithSchemaMutation(
                        new SchemaMutationResult.SchemaUpdateResult(
                                true,
                                List.of(100L),
                                updatedSource.id(),
                                updatedSource
                        )
                );

        assertThat(changed.removedNodeIds())
                .hasSize(1);

        assertThat(changed.addedNodes())
                .singleElement()
                .satisfies(node ->
                        assertThat(node.name())
                                .isEqualTo("Member")
                );

        assertThat(diagram.bindingMappings())
                .doesNotContainKey(100L)
                .containsKey(200L);
    }

    @Test
    // aggregate root에서 특정 노드의 위치를 변경하는 명령을 내릴 수 있다.
    void shouldMoveExistingNodeThroughAggregateBoundary() {
        createEntity(
                100L,
                "Customer"
        );

        DiagramNodeId nodeId =
                diagram.bindingMappings()
                        .get(100L);

        DiagramPosition destination =
                new DiagramPosition(
                        320,
                        180
                );

        diagram.moveNode(
                new NodePositionChange(
                        nodeId,
                        destination
                )
        );

        assertThat(
                diagram.nodes()
                        .getFirst()
                        .getPosition()
        ).isEqualTo(destination);
    }

    @Test
    // 존재하지 않는 노드에 대한 위치 변경 요청에 대해서는 에러를 발생시켜야 한다.
    void shouldRejectMoveWhenNodeDoesNotExist() {
        assertThatThrownBy(() ->
                diagram.moveNode(
                        new NodePositionChange(
                                DiagramNodeId.of("missing"),
                                new DiagramPosition(10, 20)
                        )
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Node not found");
    }

    @Test
    @DisplayName("custom type style is applied to all existing and future ERD nodes of the same type")
    void customTypeStyleIsAppliedToAllExistingAndFutureErdNodesOfTheSameType() {
        createEntity(
                100L,
                "Customer"
        );

        ErdNodeStyle customStyle =
                new ErdNodeStyle(
                        ErdNodeShape.CIRCLE,
                        "#eeeeee",
                        "#111111",
                        90,
                        90
                );

        diagram.applyCustomStyle(
                ErdNodeType.ENTITY,
                customStyle
        );

        createEntity(
                200L,
                "Order"
        );

        assertThat(diagram.nodes())
                .filteredOn(node ->
                        node.getNodeType()
                                == ErdNodeType.ENTITY
                )
                .allSatisfy(node ->
                        assertThat(node.getStyle())
                                .isEqualTo(customStyle)
                );
    }

    @Test
    // 특정 타입에 허용되지 않은 스타일을 적용할 수 없다.
    void shouldRejectStyleThatIsNotAllowedForNodeType() {
        createEntity(
                100L,
                "Customer"
        );

        DiagramNodeId nodeId =
                diagram.bindingMappings()
                        .get(100L);

        ErdNodeStyle invalidStyle =
                new ErdNodeStyle(
                        ErdNodeShape.DIAMOND,
                        "#ffffff",
                        "#000000",
                        100,
                        60
                );

        assertThatThrownBy(() ->
                diagram.changeNodeStyle(
                        new ErdNodeStyleChange(
                                nodeId,
                                invalidStyle
                        )
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(
                        "적용할 수 없는 shape"
                );
    }

    @Test
    // aggregate root를 통해서 모든 노드의 위치를 재계산할 수 있다.
    void shouldApplyLayoutOnlyWhenResultContainsEveryNode() {
        createEntity(
                100L,
                "Customer"
        );

        createEntity(
                200L,
                "Order"
        );

        DiagramNodeId firstId =
                diagram.bindingMappings()
                        .get(100L);

        DiagramNodeId secondId =
                diagram.bindingMappings()
                        .get(200L);

        DiagramLayoutRearranged rearranged =
                diagram.rearrangeLayout(input ->
                        new DiagramLayoutResult(
                                Map.of(
                                        firstId,
                                        new DiagramPosition(100, 100),
                                        secondId,
                                        new DiagramPosition(300, 100)
                                )
                        )
                );

        assertThat(rearranged.positions())
                .hasSize(2);

        assertThat(diagram.nodes())
                .extracting(ErDiagramNode::getPosition)
                .containsExactlyInAnyOrder(
                        new DiagramPosition(100, 100),
                        new DiagramPosition(300, 100)
                );
    }

    @Test
    // 바인딩 되지 않은 노드에 대해서는 재계산이 발생하지 않는다.
    void shouldRejectLayoutWhenResultDoesNotContainEveryNode() {
        createEntity(
                100L,
                "Customer"
        );

        createEntity(
                200L,
                "Order"
        );

        DiagramNodeId firstId =
                diagram.bindingMappings()
                        .get(100L);

        assertThatThrownBy(() ->
                diagram.rearrangeLayout(input ->
                        new DiagramLayoutResult(
                                Map.of(
                                        firstId,
                                        new DiagramPosition(100, 100)
                                )
                        )
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(
                        "does not match diagram nodes"
                );
    }

    private DiagramStructureChanged createEntity(
            Long schemaElementId,
            String name
    ) {
        EntityTypeSource source =
                new EntityTypeSource(
                        schemaElementId,
                        name
                );

        return diagram.syncWithSchemaMutation(
                new SchemaMutationResult.SchemaCreateResult(
                        source.id(),
                        source
                )
        );
    }

    private DiagramStructureChanged createAttribute(
            Long schemaElementId,
            Long ownerElementId,
            String name
    ) {
        AttributeSource source =
                new AttributeSource(
                        schemaElementId,
                        name,
                        AttributeSourceType.SINGLE,
                        ownerElementId,
                        EntryType.ENTITY
                );

        return diagram.syncWithSchemaMutation(
                new SchemaMutationResult.SchemaCreateResult(
                        source.id(),
                        source
                )
        );
    }
}
