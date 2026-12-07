package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.support.UnitTest;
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

@UnitTest
@DisplayName("ERD 다이어그램 Aggregate")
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
    @DisplayName("스키마에 엔티티가 생성되면 엔티티 노드 하나가 추가되고 바인딩된다")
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
    @DisplayName("스키마에 속성이 생성되면 속성 노드와 소유 엔티티를 잇는 엣지가 추가된다")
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
    @DisplayName("속성 이름이 바뀌면 기존 노드의 이름만 바뀌고 노드와 바인딩은 새로 생기지 않는다")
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
    @DisplayName("기본 키 속성이 생성되면 속성 노드 라벨에 밑줄이 그어진다")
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
    @DisplayName("기존 속성이 기본 키로 바뀌면 밑줄이 그어진 속성 노드를 변경 결과로 돌려준다")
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
    @DisplayName("소유 엔티티가 없는 속성은 생성할 수 없고 다이어그램은 바뀌지 않는다")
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
    @DisplayName("스키마에 관계가 생성되면 관계 노드와, 참여 엔티티마다 카디널리티와 참여 제약을 담은 엣지가 추가된다")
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

        assertThat(changed.connectedEdges())
                .extracting(edge -> edge.label().middle())
                .containsOnly("");
    }

    @Test
    @DisplayName("같은 엔티티가 반복 참여하면 그 연결선의 가운데 라벨에 참여 순번이 붙는다")
    void shouldLabelRepeatedParticipantEdgesWithOccurrence() {
        // given
        createEntity(
                100L,
                "Course"
        );

        createEntity(
                200L,
                "Term"
        );

        RelationshipSource relationship =
                new RelationshipSource(
                        300L,
                        "Offer",
                        List.of(
                                new RelationshipParticipantSource(100L, "Course", CardinalitySource.MANY, ParticipationSource.PARTIAL),
                                new RelationshipParticipantSource(100L, "Course", CardinalitySource.MANY, ParticipationSource.PARTIAL),
                                new RelationshipParticipantSource(200L, "Term", CardinalitySource.MANY, ParticipationSource.PARTIAL)
                        )
                );

        // when
        DiagramStructureChanged changed =
                diagram.syncWithSchemaMutation(
                        new SchemaMutationResult.SchemaCreateResult(
                                relationship.id(),
                                relationship
                        )
                );

        // then
        assertThat(changed.connectedEdges())
                .extracting(edge -> edge.label().middle())
                .containsExactly("1", "2", "");
    }

    /**
     * 관계 원본을 만든다.
     *
     * @param id 관계 id
     * @param name 관계 이름
     * @param participants 참여 순서대로의 참여자
     * @return 관계 원본
     */
    private RelationshipSource relationshipSource(Long id, String name, RelationshipParticipantSource... participants) {
        return new RelationshipSource(id, name, List.of(participants));
    }

    /**
     * 참여 방식이 PARTIAL인 참여자를 만든다.
     *
     * @param entityId 엔티티 id
     * @param entityName 엔티티 이름
     * @param cardinality 카디널리티
     * @return 참여자
     */
    private RelationshipParticipantSource participant(Long entityId, String entityName, CardinalitySource cardinality) {
        return new RelationshipParticipantSource(entityId, entityName, cardinality, ParticipationSource.PARTIAL);
    }

    /**
     * 다이어그램에서 노드를 찾는다.
     *
     * @param nodeId 노드 id
     * @return 노드
     */
    private ErDiagramNode nodeOf(DiagramNodeId nodeId) {
        return diagram.nodes().stream()
                .filter(node -> node.getId().equals(nodeId))
                .findFirst()
                .orElseThrow();
    }

    /**
     * 관계를 제자리 수정한 결과를 다이어그램에 반영한다.
     *
     * @param source 수정된 관계
     * @return 다이어그램 변경 결과
     */
    private DiagramStructureChanged updateInPlace(RelationshipSource source) {
        return diagram.syncWithSchemaMutation(
                new SchemaMutationResult.SchemaUpdateResult(false, List.of(), source.id(), source)
        );
    }

    @Test
    @DisplayName("관계에 참여 엔티티를 추가하면 참여 연결선이 새 참여 목록대로 바뀐다")
    void shouldRebuildParticipantEdgesWhenRelationshipIsUpdatedInPlace() {
        // given
        createEntity(100L, "Student");
        createEntity(200L, "Course");
        createEntity(300L, "Professor");
        diagram.syncWithSchemaMutation(new SchemaMutationResult.SchemaCreateResult(400L, relationshipSource(400L, "Teach",
                participant(100L, "Student", CardinalitySource.MANY),
                participant(200L, "Course", CardinalitySource.MANY))));
        DiagramNodeId relationshipNodeId = diagram.bindingMappings().get(400L);

        // when
        DiagramStructureChanged changed = updateInPlace(relationshipSource(400L, "Teach",
                participant(100L, "Student", CardinalitySource.MANY),
                participant(200L, "Course", CardinalitySource.MANY),
                participant(300L, "Professor", CardinalitySource.ONE)));

        // then
        assertThat(changed.disconnectedEdgeIds()).hasSize(2);
        assertThat(changed.connectedEdges()).hasSize(3);
        assertThat(diagram.edges())
                .filteredOn(edge -> edge.getTargetNodeId().equals(relationshipNodeId))
                .extracting(edge -> edge.getLabels().source())
                .containsExactly("N", "N", "1");
    }

    @Test
    @DisplayName("관계를 제자리 수정해도 관계 노드 위치와 관계 속성의 연결선은 그대로다")
    void shouldKeepPositionAndAttributeEdgesWhenRelationshipIsUpdatedInPlace() {
        // given
        createEntity(100L, "Student");
        createEntity(200L, "Course");
        diagram.syncWithSchemaMutation(new SchemaMutationResult.SchemaCreateResult(400L, relationshipSource(400L, "Enroll",
                participant(100L, "Student", CardinalitySource.MANY),
                participant(200L, "Course", CardinalitySource.MANY))));
        diagram.syncWithSchemaMutation(new SchemaMutationResult.SchemaCreateResult(500L,
                new AttributeSource(500L, "grade", AttributeSourceType.SINGLE, 400L, EntryType.RELATIONSHIP)));
        DiagramNodeId relationshipNodeId = diagram.bindingMappings().get(400L);
        DiagramNodeId attributeNodeId = diagram.bindingMappings().get(500L);
        DiagramPosition positionBefore = nodeOf(relationshipNodeId).getPosition();

        // when
        updateInPlace(relationshipSource(400L, "Enroll",
                participant(100L, "Student", CardinalitySource.ONE),
                participant(200L, "Course", CardinalitySource.MANY)));

        // then
        assertThat(nodeOf(relationshipNodeId).getPosition()).isEqualTo(positionBefore);
        assertThat(diagram.edges())
                .anyMatch(edge -> edge.getSourceNodeId().equals(relationshipNodeId)
                        && edge.getTargetNodeId().equals(attributeNodeId));
    }

    @Test
    @DisplayName("참여 엔티티 중 하나라도 없으면 관계를 생성할 수 없고 다이어그램은 바뀌지 않는다")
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
    @DisplayName("엔티티가 삭제되면 그 노드에 연결된 엣지와 바인딩도 함께 삭제된다")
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
    @DisplayName("다이어그램에 바인딩되지 않은 스키마 요소를 삭제하면 아무것도 바뀌지 않는다")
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
    @DisplayName("스키마 요소가 교체되면 기존 노드와 바인딩을 지우고 새 노드와 바인딩을 만든다")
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
    @DisplayName("노드를 이동하면 해당 노드의 위치가 바뀐다")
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
    @DisplayName("없는 노드는 이동할 수 없다")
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
    @DisplayName("타입에 사용자 스타일을 지정하면 그 타입의 기존 노드와 이후에 추가되는 노드 모두에 적용된다")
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
    @DisplayName("노드 타입에 허용되지 않은 모양의 스타일은 적용할 수 없다")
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
                        "cannot use shape"
                );
    }

    @Test
    @DisplayName("모든 노드의 위치가 담긴 배치 결과를 적용하면 모든 노드의 위치가 바뀐다")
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
    @DisplayName("배치 결과에 빠진 노드가 있으면 배치를 적용할 수 없다")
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
