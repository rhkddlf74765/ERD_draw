package com.example.ERD_generator.diagram.domain.common.graph;

import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.diagram.domain.common.DiagramNodeType;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.layout.*;
import com.example.ERD_generator.diagram.domain.common.node.AbstractDiagramNode;
import com.example.ERD_generator.diagram.domain.common.DiagramType;
import com.example.ERD_generator.diagram.domain.common.edge.AbstractDiagramEdge;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.style.EdgeStyle;
import com.example.ERD_generator.diagram.domain.common.style.NodeShape;
import com.example.ERD_generator.diagram.domain.common.style.NodeStyle;
import com.example.ERD_generator.diagram.domain.common.style.NodeStylePolicy;
import lombok.Getter;

import java.util.*;
import java.util.stream.Collectors;

public abstract class AbstractDiagramGraph<
        T extends DiagramNodeType,
        N extends AbstractDiagramNode<T, S>,
        E extends AbstractDiagramEdge<? extends EdgeStyle>,
        S extends NodeStyle<SH>,
        SH extends NodeShape
        > {

    private transient NodeStylePolicy<T, S, SH> stylePolicy;

    protected List<N> nodes = new ArrayList<>();

    protected List<E> edges = new ArrayList<>();

    /**
     * EntryType별 사용자 지정 스타일.
     */
    protected Map<T, S> customStyles = new HashMap<>();

    protected AbstractDiagramGraph(
            List<N> nodes,
            List<E> edges,
            NodeStylePolicy<T, S, SH> stylePolicy
    ) {
        this(
                nodes,
                edges,
                stylePolicy,
                Map.of()
        );
    }

    protected AbstractDiagramGraph(
            List<N> nodes,
            List<E> edges,
            NodeStylePolicy<T, S, SH> stylePolicy,
            Map<T, S> customStyles
    ) {
        Objects.requireNonNull(nodes);
        Objects.requireNonNull(edges);
        Objects.requireNonNull(stylePolicy);
        Objects.requireNonNull(customStyles);

        this.nodes = new ArrayList<>(nodes);
        this.edges = new ArrayList<>(edges);
        this.stylePolicy = stylePolicy;
        this.customStyles =
                new HashMap<>(customStyles);

        this.customStyles.forEach(
                stylePolicy::validate
        );
    }

    protected final NodeStylePolicy<T, S, SH> stylePolicy() {
        return stylePolicy;
    }

    public abstract DiagramType getGraphType();

    public final DiagramLayoutResult rearrangeLayout(
            DiagramLayoutStrategy strategy
    ) {
        Objects.requireNonNull(strategy);

        DiagramLayoutInput input =
                createLayoutInput();

        DiagramLayoutResult result =
                strategy.calculate(input);

        validateLayoutResult(result);
        applyLayoutResult(result);

        return result;
    }

    private DiagramLayoutInput createLayoutInput() {

        List<LayoutNode> layoutNodes =
            nodes.stream()
                .map(node ->
                    new LayoutNode(
                        node.getId(),
                        node.getNodeType(),
                        node.getPosition(),
                        node.getStyle().width(),
                        node.getStyle().height()
                    )
                )
                .toList();

        List<LayoutEdge> layoutEdges =
            edges.stream()
                .map(edge ->
                    new LayoutEdge(
                        edge.getSourceNodeId(),
                        edge.getTargetNodeId()
                    )
                )
                .toList();

        return new DiagramLayoutInput(
                layoutNodes,
                layoutEdges
        );
    }

    private void validateLayoutResult(
            DiagramLayoutResult result
    ) {
        Objects.requireNonNull(result);

        Set<DiagramNodeId> currentNodeIds =
                nodes.stream()
                        .map(AbstractDiagramNode::getId)
                        .collect(Collectors.toSet());

        Set<DiagramNodeId> resultNodeIds =
                result.positions()
                        .keySet();

        if (!currentNodeIds.equals(resultNodeIds)) {
            throw new IllegalStateException(
                    "Layout result does not match diagram nodes."
            );
        }
    }

    private void applyLayoutResult(
            DiagramLayoutResult result
    ) {
        result.positions()
            .forEach(
                (nodeId, position) -> {
                    N node = requireNodeById(nodeId);
                    node.moveTo(position);
                }
            );
    }

    /**
     * 해당 다이어그램에서 스타일 설정을 지원하는 노드 타입.
     */
    public final Set<T> supportedNodeTypes() {
        return stylePolicy().supportedTypes();
    }

    public final void applyDefaultStyle() {
        for (N node : nodes) {
            S style = stylePolicy()
                    .defaultStyleOf(node.getNodeType());

            applyStyleToNode(node, style);
        }

        customStyles.clear();
    }

    public final void applyCustomStyle(
            T nodeType,
            S style
    ) {
        stylePolicy().validate(nodeType, style);

        customStyles.put(nodeType, style);

        nodes.stream()
                .filter(node -> node.isType(nodeType))
                .forEach(node -> applyStyleToNode(node, style));
    }

    /**
     * 새 노드를 생성할 때 사용할 스타일을 결정한다.
     *
     * 사용자 지정 스타일이 존재하면 그것을,
     * 없으면 기본 스타일을 반환한다.
     */
    protected final S resolveStyle(T nodeType) {

        Objects.requireNonNull(nodeType);

        S customStyle = customStyles.get(nodeType);

        if (customStyle != null) {
            return customStyle;
        }

        return stylePolicy().defaultStyleOf(nodeType);
    }

    protected abstract void applyStyleToNode(
            N node,
            S style
    );

    public final N findNodeById(DiagramNodeId id) {
        Objects.requireNonNull(id);

        return nodes.stream()
                .filter(node ->
                        node.getId().equals(id)
                )
                .findFirst()
                .orElse(null);
    }

    protected final N requireNodeById(
            DiagramNodeId id
    ) {
        return nodes.stream()
                .filter(node ->
                        node.getId().equals(id)
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Node not found: " + id
                        )
                );
    }

    protected final void addNode(N node) {
        Objects.requireNonNull(node);

        boolean duplicated =
                nodes.stream()
                        .anyMatch(existing ->
                                existing.getId()
                                        .equals(node.getId())
                        );

        if (duplicated) {
            throw new IllegalArgumentException(
                    "Duplicated node id: "
                            + node.getId()
            );
        }

        nodes.add(node);
    }

    protected final void addEdge(E edge) {
        Objects.requireNonNull(edge);

        requireNodeById(
                edge.getSourceNodeId()
        );

        requireNodeById(
                edge.getTargetNodeId()
        );

        boolean duplicated =
                edges.stream()
                        .anyMatch(existing ->
                                existing.getId()
                                        .equals(edge.getId())
                        );

        if (duplicated) {
            throw new IllegalArgumentException(
                    "Duplicated edge id: "
                            + edge.getId()
            );
        }

        edges.add(edge);
    }

    /**
     * 연결선 하나를 지운다. 노드는 그대로 둔다.
     *
     * @param edgeId 지울 연결선 id
     * @throws IllegalArgumentException 그런 연결선이 없는 경우
     */
    protected final void removeEdge(
            DiagramEdgeId edgeId
    ) {
        Objects.requireNonNull(edgeId);

        boolean removed = edges.removeIf(edge ->
                edge.getId().equals(edgeId)
        );

        if (!removed) {
            throw new IllegalArgumentException(
                    "Edge not found: " + edgeId
            );
        }
    }

    protected final void removeNode(
            DiagramNodeId nodeId
    ) {
        Objects.requireNonNull(nodeId);

        N node = requireNodeById(nodeId);

        edges.removeIf(edge ->
                edge.connects(nodeId)
        );

        nodes.remove(node);
    }

    public void moveNode(DiagramNodeId diagramNodeId, DiagramPosition position) {

        Objects.requireNonNull(position);

        N node = requireNodeById(diagramNodeId);
        node.moveTo(position);
    }

    public List<N> nodes() {
        return nodes;
    }

    public List<E> edges() {
        return edges;
    }

    public final Map<T, S> customStyleMappings() {
        return Map.copyOf(customStyles);
    }
}
