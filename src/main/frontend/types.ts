export interface Session {
  id: number;
  name: string;
  email: string;
  role: string;
}

export interface LineData {
  lineNumber: number;
  content: string;
  indent: number;
}

export interface LineMappingSnapshot {
  lineNumber: number;
  elementId: number | null;
  elementType: string;
}

export interface DiagramNode {
  id: string;
  label?: string;
  name?: string;
  nodeType?: string;
  shape?: string;
  underlineLabel?: boolean;
  canHaveAttributeChildren?: boolean;
  x?: number;
  y?: number;
  w?: number;
  h?: number;
  width?: number;
  height?: number;
  attributes?: string[];
  fields?: Array<string | { name?: string; label?: string; type?: string; constraints?: string }>;
}

export interface DiagramEdge {
  from: string;
  to: string;
  fromField?: string;
  toField?: string;
  label?: string;
  type?: string;
}

export interface DiagramData {
  nodes: DiagramNode[];
  edges: DiagramEdge[];
}

export interface DiagramEnvelope {
  id?: number | null;
  workspaceId?: number | null;
  version?: number | null;
  createdAt?: string | null;
  updatedAt?: string | null;
  diagramData?: DiagramData | null;
}

export interface WorkspaceProject {
  id: number;
  name: string;
  sqlDialect: string;
  updatedAt?: string;
  createdAt?: string;
  lines: LineData[];
  lineMappings: LineMappingSnapshot[];
  erdDiagram: DiagramEnvelope;
  relationalDiagram: DiagramEnvelope;
  relationalModelContent: string;
  sqlContent: string;
  selected: boolean;
}

export interface DiagramCommandResponse {
  message?: string;
  diagram?: DiagramData | null;
  relationalDiagram?: DiagramData | null;
  sqlContent?: string | null;
  repoA?: unknown[];
  repoB?: unknown[];
  lines?: LineData[];
  lineMappings?: LineMappingSnapshot[];
  removedLineNumbers?: number[];
}
