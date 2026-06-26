import { useEffect, useMemo, useRef, useState } from 'react';
import {
  Background,
  Controls,
  Handle,
  MiniMap,
  NodeResizer,
  Position,
  ReactFlow,
  ReactFlowProvider,
  applyNodeChanges,
  type Edge,
  type Node,
  type NodeChange,
  type NodeProps,
} from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import type { DiagramData, DiagramEdge, DiagramNode } from '../../types';

type DiagramFlowProps = {
  diagram: DiagramData | null;
  title: string;
  emptyMessage: string;
  onDiagramChange: (diagram: DiagramData) => void;
};

type DiagramNodeData = {
  diagramNode: DiagramNode;
};

type TableField = {
  name?: string;
  label?: string;
  type?: string;
  constraints?: string;
};

const nodeTypes = {
  entity: EntityNode,
  attribute: AttributeNode,
  relationship: RelationshipNode,
  table: TableNode,
};

export function DiagramFlow({
  diagram,
  title,
  emptyMessage,
  onDiagramChange,
}: DiagramFlowProps) {
  const [flowNodes, setFlowNodes] = useState<Array<Node<DiagramNodeData>>>([]);
  const [flowEdges, setFlowEdges] = useState<Array<Edge>>([]);
  const skipCommitRef = useRef(true);
  const diagramRef = useRef<DiagramData | null>(diagram);

  useEffect(() => {
    diagramRef.current = diagram;
    setFlowNodes(toFlowNodes(diagram));
    setFlowEdges(toFlowEdges(diagram));
    skipCommitRef.current = true;
  }, [diagram]);

  useEffect(() => {
    if (skipCommitRef.current) {
      skipCommitRef.current = false;
      return;
    }

    const timer = window.setTimeout(() => {
      onDiagramChange(toDiagramData(flowNodes, flowEdges, diagramRef.current));
    }, 150);

    return () => window.clearTimeout(timer);
  }, [flowNodes, flowEdges, onDiagramChange]);

  const hasContent = flowNodes.length > 0 || flowEdges.length > 0;
  const miniMapNodeColor = useMemo(() => (node: Node<DiagramNodeData>) => {
    const shape = String(node.data.diagramNode.shape ?? '');
    if (shape === 'ELLIPSE') {
      return '#dbeafe';
    }
    if (shape === 'DIAMOND') {
      return '#fde68a';
    }
    if (shape === 'RECTANGLE') {
      return '#eff6ff';
    }
    return '#ffffff';
  }, []);

  const handleNodesChange = (changes: NodeChange[]) => {
    setFlowNodes((current) => applyNodeChanges(changes, current));
  };

  return (
    <div className="diagram-flow-shell" aria-label={title}>
      {!hasContent ? (
        <div className="diagram-overlay diagram-overlay-react">{emptyMessage}</div>
      ) : null}
      <ReactFlowProvider>
        <ReactFlow
          nodes={flowNodes}
          edges={flowEdges}
          nodeTypes={nodeTypes}
          fitView
          minZoom={0.35}
          maxZoom={2.25}
          nodesDraggable
          nodesConnectable={false}
          elementsSelectable
          edgesFocusable={false}
          proOptions={{ hideAttribution: true }}
          onNodesChange={handleNodesChange}
        >
          <Background color="#dbe4f0" gap={18} size={1} />
          <MiniMap pannable zoomable nodeColor={miniMapNodeColor} />
          <Controls showInteractive={false} />
        </ReactFlow>
      </ReactFlowProvider>
    </div>
  );
}

function EntityNode({ data, selected }: NodeProps<DiagramNodeData>) {
  const label = String(data.diagramNode.label ?? data.diagramNode.name ?? data.diagramNode.id ?? 'Entity');
  return (
    <div className={`rf-node rf-node-entity${selected ? ' selected' : ''}`}>
      <NodeResizer minWidth={110} minHeight={58} lineStyle={resizerLineStyle} handleStyle={resizerHandleStyle} />
      <Handle type="target" position={Position.Left} id="default-left" className="rf-handle" />
      <Handle type="source" position={Position.Right} id="default-right" className="rf-handle" />
      <div className="rf-node-center">{label}</div>
    </div>
  );
}

function AttributeNode({ data, selected }: NodeProps<DiagramNodeData>) {
  const label = String(data.diagramNode.label ?? data.diagramNode.name ?? data.diagramNode.id ?? 'Attribute');
  return (
    <div className={`rf-node rf-node-attribute${selected ? ' selected' : ''}`}>
      <NodeResizer minWidth={48} minHeight={28} lineStyle={resizerLineStyle} handleStyle={resizerHandleStyle} />
      <Handle type="target" position={Position.Left} id="default-left" className="rf-handle" />
      <Handle type="source" position={Position.Right} id="default-right" className="rf-handle" />
      <div className="rf-node-center">{label}</div>
    </div>
  );
}

function RelationshipNode({ data, selected }: NodeProps<DiagramNodeData>) {
  const label = String(data.diagramNode.label ?? data.diagramNode.name ?? data.diagramNode.id ?? 'Relationship');
  return (
    <div className={`rf-node rf-node-relationship${selected ? ' selected' : ''}`}>
      <NodeResizer minWidth={90} minHeight={60} lineStyle={resizerLineStyle} handleStyle={resizerHandleStyle} />
      <Handle type="target" position={Position.Left} id="default-left" className="rf-handle" />
      <Handle type="source" position={Position.Right} id="default-right" className="rf-handle" />
      <div className="rf-node-diamond">
        <span>{label}</span>
      </div>
    </div>
  );
}

function TableNode({ data, selected }: NodeProps<DiagramNodeData>) {
  const node = data.diagramNode;
  const label = String(node.label ?? node.name ?? node.id ?? 'Table');
  const fields = Array.isArray(node.fields) ? node.fields : [];

  return (
    <div className={`rf-node rf-node-table${selected ? ' selected' : ''}`}>
      <NodeResizer minWidth={180} minHeight={100} lineStyle={resizerLineStyle} handleStyle={resizerHandleStyle} />
      <Handle type="target" position={Position.Left} id="default-left" className="rf-handle" />
      <Handle type="source" position={Position.Right} id="default-right" className="rf-handle" />
      <div className="rf-table-header">{label}</div>
      <div className="rf-table-head-row">
        <span>Name</span>
        <span>Type</span>
        <span>Constraints</span>
      </div>
      <div className="rf-table-body">
        {fields.map((field, index) => {
          const normalized = typeof field === 'string'
            ? { name: field, type: '', constraints: '' }
            : field as TableField;
          const key = normalized.name ?? normalized.label ?? `field-${index}`;
          return (
            <div className="rf-table-row" key={key}>
              <Handle type="target" position={Position.Left} id={`field:left:${key}`} className="rf-field-handle" />
              <Handle type="source" position={Position.Right} id={`field:right:${key}`} className="rf-field-handle" />
              <span>{normalized.name ?? normalized.label ?? '-'}</span>
              <span>{normalized.type ?? '-'}</span>
              <span>{normalized.constraints ?? '-'}</span>
            </div>
          );
        })}
      </div>
    </div>
  );
}

function toFlowNodes(diagram: DiagramData | null): Array<Node<DiagramNodeData>> {
  const nodes = Array.isArray(diagram?.nodes) ? diagram!.nodes : [];
  return nodes.map((node) => ({
    id: node.id,
    type: toNodeType(node),
    position: {
      x: Number(node.x ?? 40),
      y: Number(node.y ?? 40),
    },
    data: { diagramNode: node },
    width: Number(node.w ?? node.width ?? defaultWidth(node)),
    height: Number(node.h ?? node.height ?? defaultHeight(node)),
    style: {
      width: Number(node.w ?? node.width ?? defaultWidth(node)),
      height: Number(node.h ?? node.height ?? defaultHeight(node)),
      background: 'transparent',
      border: 'none',
      padding: 0,
    },
  }));
}

function toFlowEdges(diagram: DiagramData | null): Edge[] {
  const nodes = Array.isArray(diagram?.nodes) ? diagram!.nodes : [];
  const nodeMap = new Map(nodes.map((node) => [node.id, node]));
  const edges = Array.isArray(diagram?.edges) ? diagram!.edges : [];

  return edges.map((edge, index) => {
    const sourceNode = nodeMap.get(edge.from);
    const targetNode = nodeMap.get(edge.to);
    const targetIsRight = Number(targetNode?.x ?? 0) >= Number(sourceNode?.x ?? 0);

    return {
      id: `${edge.from}-${edge.to}-${index}`,
      source: edge.from,
      target: edge.to,
      sourceHandle: edge.fromField ? `field:${targetIsRight ? 'right' : 'left'}:${edge.fromField}` : 'default-right',
      targetHandle: edge.toField ? `field:${targetIsRight ? 'left' : 'right'}:${edge.toField}` : 'default-left',
      label: edge.label ?? edge.type ?? '',
      type: 'smoothstep',
      markerEnd: {
        type: 'arrowclosed',
        color: '#64748b',
      },
      style: {
        stroke: '#64748b',
        strokeWidth: 1.5,
      },
      labelStyle: {
        fill: '#475569',
        fontSize: 12,
      },
      data: edge,
    };
  });
}

function toDiagramData(
  flowNodes: Array<Node<DiagramNodeData>>,
  flowEdges: Edge[],
  sourceDiagram: DiagramData | null,
): DiagramData {
  const sourceNodes = new Map((sourceDiagram?.nodes ?? []).map((node) => [node.id, node]));
  return {
    nodes: flowNodes.map((node) => {
      const original = sourceNodes.get(node.id) ?? node.data.diagramNode;
      return {
        ...original,
        x: Math.round(node.position.x),
        y: Math.round(node.position.y),
        w: Math.round(node.width ?? defaultWidth(original)),
        h: Math.round(node.height ?? defaultHeight(original)),
      };
    }),
    edges: flowEdges.map((edge) => ({
      ...(edge.data as DiagramEdge | undefined),
      from: edge.source,
      to: edge.target,
    })),
  };
}

function toNodeType(node: DiagramNode): string {
  const shape = String(node.shape ?? 'ROUNDED_RECTANGLE');
  if (shape === 'ELLIPSE') {
    return 'attribute';
  }
  if (shape === 'DIAMOND') {
    return 'relationship';
  }
  if (shape === 'RECTANGLE') {
    return 'table';
  }
  return 'entity';
}

function defaultWidth(node: DiagramNode): number {
  const shape = String(node.shape ?? 'ROUNDED_RECTANGLE');
  if (shape === 'ELLIPSE') {
    return 78;
  }
  if (shape === 'RECTANGLE') {
    return 320;
  }
  if (shape === 'DIAMOND') {
    return 120;
  }
  return 176;
}

function defaultHeight(node: DiagramNode): number {
  const shape = String(node.shape ?? 'ROUNDED_RECTANGLE');
  if (shape === 'ELLIPSE') {
    return 38;
  }
  if (shape === 'RECTANGLE') {
    const fieldCount = Array.isArray(node.fields) ? Math.max(node.fields.length, 1) : 1;
    return 58 + fieldCount * 24;
  }
  if (shape === 'DIAMOND') {
    return 88;
  }
  return 82;
}

const resizerLineStyle = {
  borderColor: '#2563eb',
};

const resizerHandleStyle = {
  width: 10,
  height: 10,
  borderRadius: 2,
  border: '1px solid #2563eb',
  background: '#dbeafe',
};
