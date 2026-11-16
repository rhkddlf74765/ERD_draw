package com.example.ERD_generator.diagram.domain.erd;

import static com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.*;

import com.example.ERD_generator.ERDEngine.result.SchemaMutationHandler;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.application.schema.source.*;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.domain.common.DiagramType;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeEndpoint;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.graph.AbstractDiagramGraph;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.DiagramEdgeView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeView;
import com.example.ERD_generator.diagram.domain.erd.layout.ErdNodeSpawnPositionPolicy;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStylePolicy;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdEdgeStyle;

import java.util.*;

public class ErDiagramGraph
        extends AbstractDiagramGraph<
        ErdNodeType,
        ErDiagramNode,
        ErDiagramEdge,
                ErdNodeStyle,
                ErdNodeShape
                > implements SchemaMutationHandler<DiagramStructureChanged> {

    private final SchemaDiagramBinding binding;
    private final ErdNodeSpawnPositionPolicy spawnPositionPolicy;

    public ErDiagramGraph(
            List<ErDiagramNode> nodes,
            List<ErDiagramEdge> edges,
            ErdNodeStylePolicy stylePolicy,
            SchemaDiagramBinding binding,
            ErdNodeSpawnPositionPolicy spawnPositionPolicy
    ) {
        super(
                nodes,
                edges,
                stylePolicy
        );

        this.binding =
                Objects.requireNonNull(binding);

        this.spawnPositionPolicy =
                Objects.requireNonNull(spawnPositionPolicy);
    }

    ErDiagramGraph(
            List<ErDiagramNode> nodes,
            List<ErDiagramEdge> edges,
            ErdNodeStylePolicy stylePolicy,
            SchemaDiagramBinding binding,
            Map<ErdNodeType, ErdNodeStyle> customStyles,
            ErdNodeSpawnPositionPolicy spawnPositionPolicy
    ) {
        super(
                nodes,
                edges,
                stylePolicy,
                customStyles
        );

        this.binding =
                Objects.requireNonNull(binding);

        this.spawnPositionPolicy =
                Objects.requireNonNull(spawnPositionPolicy);
    }

    public Map<Long, DiagramNodeId> bindingMappings() {
        return binding.mappings();
    }

    public DiagramStructureChanged syncWithSchemaMutation(SchemaMutationResult mutation) {
        return mutation.dispatchTo(this);
    }

    @Override
    public DiagramType getGraphType() {
        return DiagramType.ER;
    }

    @Override
    protected void applyStyleToNode(
            ErDiagramNode node,
            ErdNodeStyle style
    ) {
        node.applyStyle(style);
    }

    /**
     * ERD에서만 존재하는 구체적인 스타일 선택 정보.
     */
    public Set<ErdNodeShape> allowedShapesOf(
            ErdNodeType nodeType
    ) {
        return stylePolicy().allowedShapesOf(nodeType);
    }

    /**
     * SchemaMutationResult를 전달받아서 다이어그램 그래프에 대한 비즈니스 로직을 전개한다.
     *
     */

    @Override
    public DiagramStructureChanged handle(SchemaCreateResult result) {

        Objects.requireNonNull(result);

        return createProjection(
                result.createdElement()
        );
    }

    @Override
    public DiagramStructureChanged handle(SchemaUpdateResult result) {

        Objects.requireNonNull(result);

        if (!result.replaced()) {
            return updateProjectionInPlace(result);
        }

        DiagramStructureChanged removed = removeProjections(
                result.removedElementIds()
        );

        DiagramStructureChanged created = createProjection(
                result.createdElement()
        );

        return removed.merge(created);
    }

    private DiagramStructureChanged updateProjectionInPlace(
            SchemaUpdateResult result
    ) {
        SchemaElementSource source =
                result.createdElement();

        DiagramNodeId nodeId =
                binding.findNodeId(
                        result.createdElementId()
                );

        if (nodeId == null) {
            return createProjection(source);
        }

        ErDiagramNode node =
                requireNodeById(nodeId);

        node.rename(source.name());

        if (source instanceof AttributeSource attribute) {
            node.markIdentifier(
                    attribute.primaryKey()
            );
        }

        return DiagramStructureChanged.changed(
                List.of(
                        DiagramNodeView.from(node)
                ),
                List.of()
        );
    }

    @Override
    public DiagramStructureChanged handle(SchemaDeleteResult result) {

        Objects.requireNonNull(result);

        return removeProjections(
                result.deletedElementIds()
        );
    }

    private DiagramStructureChanged createProjection(
            SchemaElementSource source
    ) {

        Objects.requireNonNull(source);

        return switch (source) {
            case EntityTypeSource entity ->
                    createEntity(entity);

            case AttributeSource attribute ->
                    createAttribute(attribute);

            case RelationshipSource relationship ->
                    createRelationship(relationship);
        };
    }

    private DiagramStructureChanged createEntity(
            EntityTypeSource source
    ) {
        Objects.requireNonNull(source);

        DiagramNodeId nodeId =
                DiagramNodeId.generate();

        ErdNodeStyle style =
                resolveStyle(ErdNodeType.ENTITY);

        ErDiagramNode node =
                new ErDiagramNode(
                        nodeId,
                        ErdNodeType.ENTITY,
                        source.name(),
                        spawnPositionPolicy.nextEntityPosition(
                                nodes,
                                style
                        ),
                        style
                );

        addNode(node);

        binding.bind(
                source.id(),
                nodeId
        );

        return DiagramStructureChanged.created(
                List.of(
                        DiagramNodeView.from(node)
                ),
                List.of()
        );
    }

    private DiagramStructureChanged createAttribute(
            AttributeSource source
    ) {
        Objects.requireNonNull(source);

        DiagramNodeId ownerNodeId =
                binding.requireNodeId(
                        source.ownerId()
                );

        DiagramNodeId attributeNodeId =
                DiagramNodeId.generate();

        ErdNodeStyle style =
                resolveStyle(ErdNodeType.ATTRIBUTE);

        ErDiagramNode ownerNode =
                requireNodeById(
                        ownerNodeId
                );

        ErDiagramNode attributeNode =
                new ErDiagramNode(
                        attributeNodeId,
                        ErdNodeType.ATTRIBUTE,
                        source.name(),
                        spawnPositionPolicy.nextAttributePosition(
                                ownerNode,
                                nodes,
                                style
                        ),
                        style,
                        source.primaryKey()
                );

        ErDiagramEdge ownerEdge =
                new ErDiagramEdge(
                        DiagramEdgeId.generate(),
                        ownerNodeId,
                        attributeNodeId,
                        EdgeDirection.UNDIRECTED,
                        EdgeLabels.EMPTY,
                        ErdEdgeStyle.defaultStyle(),
                        DiagramEdgeEndpoint.empty(),
                        DiagramEdgeEndpoint.empty()
                );

        addNode(attributeNode);
        addEdge(ownerEdge);

        binding.bind(
                source.id(),
                attributeNodeId
        );

        return DiagramStructureChanged.created(
                List.of(
                        DiagramNodeView.from(attributeNode)
                ),
                List.of(
                        DiagramEdgeView.from(ownerEdge)
                )
        );
    }

    private DiagramStructureChanged createRelationship(
            RelationshipSource source
    ) {
        Objects.requireNonNull(source);

        /*
         * 먼저 participant가 참조하는 Entity들이
         * 실제 Diagram에 존재하는지 확인한다.
         *
         * 중간에 실패해서 Relationship Node만 생성되는
         * 부분 변경을 막기 위함이다.
         */
        for (RelationshipParticipantSource participant
                : source.participants()) {

            binding.requireNodeId(
                    participant.entityId()
            );
        }

        DiagramNodeId relationshipNodeId =
                DiagramNodeId.generate();

        List<ErDiagramNode> participantNodes =
                participantNodesOf(
                        source
                );

        ErdNodeStyle style =
                resolveStyle(
                        ErdNodeType.RELATIONSHIP
                );

        ErDiagramNode relationshipNode =
                new ErDiagramNode(
                        relationshipNodeId,
                        ErdNodeType.RELATIONSHIP,
                        source.name(),
                        spawnPositionPolicy.nextRelationshipPosition(
                                participantNodes,
                                nodes,
                                style
                        ),
                        style
                );

        addNode(relationshipNode);

        binding.bind(
                source.id(),
                relationshipNodeId
        );

        List<ErDiagramEdge> createdEdges =
                new ArrayList<>();

        for (RelationshipParticipantSource participant
                : source.participants()) {

            ErDiagramEdge edge =
                    createParticipantEdge(
                            relationshipNodeId,
                            participant
                    );

            addEdge(edge);
            createdEdges.add(edge);
        }

        return DiagramStructureChanged.created(
                List.of(
                        DiagramNodeView.from(
                                relationshipNode
                        )
                ),
                createdEdges.stream()
                        .map(DiagramEdgeView::from)
                        .toList()
        );
    }

    private List<ErDiagramNode> participantNodesOf(
            RelationshipSource source
    ) {
        return source.participants()
                .stream()
                .map(participant ->
                        requireNodeById(
                                binding.requireNodeId(
                                        participant.entityId()
                                )
                        )
                )
                .toList();
    }

    private ErDiagramEdge createParticipantEdge(
            DiagramNodeId relationshipNodeId,
            RelationshipParticipantSource participant
    ) {
        Objects.requireNonNull(relationshipNodeId);
        Objects.requireNonNull(participant);

        DiagramNodeId entityNodeId =
                binding.requireNodeId(
                        participant.entityId()
                );

        return new ErDiagramEdge(
                DiagramEdgeId.generate(),
                entityNodeId,
                relationshipNodeId,
                EdgeDirection.UNDIRECTED,
                participantLabels(participant),
                participantEdgeStyle(participant),
                DiagramEdgeEndpoint.of(
                        participant.cardinality().name(),
                        participant.participation().name()
                ),
                DiagramEdgeEndpoint.empty()
        );
    }

    private EdgeLabels participantLabels(
            RelationshipParticipantSource participant
    ) {
        return new EdgeLabels(
                cardinalityLabel(
                        participant.cardinality()
                ),
                "",
                ""
        );
    }

    private String cardinalityLabel(
            CardinalitySource cardinality
    ) {
        return switch (cardinality) {
            case ONE -> "1";
            case MANY -> "N";
        };
    }

    private ErdEdgeStyle participantEdgeStyle(
            RelationshipParticipantSource participant
    ) {
        return ErdEdgeStyle.defaultStyle();
    }

    private DiagramStructureChanged removeProjections(
            List<Long> elementIds
    ) {
        Objects.requireNonNull(elementIds);

        DiagramStructureChanged changed =
                DiagramStructureChanged.empty();

        for (Long elementId : elementIds) {
            changed = changed.merge(
                    removeProjection(elementId)
            );
        }

        return changed;
    }

    private DiagramStructureChanged removeProjection(
            Long elementId
    ) {
        Objects.requireNonNull(elementId);

        DiagramNodeId nodeId =
                binding.findNodeId(elementId);

        if (nodeId == null) {
            return DiagramStructureChanged.empty();
        }

        List<String> removedEdgeIds =
                incidentEdgeIds(nodeId)
                        .stream()
                        .map(DiagramEdgeId::value)
                        .toList();

        /*
         * removeNode가 연결된 Edge도 함께 제거하는
         * Graph invariant를 가지고 있다고 가정한다.
         */
        removeNode(nodeId);

        binding.remove(elementId);

        return DiagramStructureChanged.removed(
                List.of(nodeId.value()),
                removedEdgeIds
        );
    }

    private List<DiagramEdgeId> incidentEdgeIds(
            DiagramNodeId nodeId
    ) {
        return edges.stream()
                .filter(edge ->
                        edge.getSourceNodeId().equals(nodeId)
                                || edge.getTargetNodeId().equals(nodeId)
                )
                .map(ErDiagramEdge::getId)
                .toList();
    }

    public void changeNodeStyle(DiagramNodeId diagramNodeId, ErdNodeStyle style) {
        ErDiagramNode node = requireNodeById(diagramNodeId);
        stylePolicy().validate(
                node.getNodeType(),
                style
        );

        node.applyStyle(style);
    }


}
