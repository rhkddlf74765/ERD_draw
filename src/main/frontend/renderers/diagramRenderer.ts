import type { DiagramData, DiagramEdge, DiagramNode } from '../types';

interface RendererOptions {
  onDiagramChanged?: (diagram: DiagramData) => void;
}

interface RectInfo {
  x: number;
  y: number;
  width: number;
  height: number;
}

interface ResizeHandleInfo extends RectInfo {
  nodeId: string;
}

interface FieldAnchorInfo {
  x: number;
  y: number;
}

interface TableField {
  name?: string;
  label?: string;
  type?: string;
  constraints?: string;
}

export function createDiagramRenderer(
  canvas: HTMLCanvasElement,
  overlayEl: HTMLElement,
  options: RendererOptions = {},
) {
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    throw new Error('2D canvas context is not available.');
  }

  const zoomState = {
    scale: 1,
    minScale: 0.4,
    maxScale: 2.5,
    stepIn: 1.1,
    stepOut: 0.9,
    lastDiagram: null as DiagramData | null,
    dpr: window.devicePixelRatio || 1,
  };
  const panState = {
    offsetX: 0,
    offsetY: 0,
    dragging: false,
    lastClientX: 0,
    lastClientY: 0,
  };
  const dragState = {
    mode: null as 'move' | 'resize' | null,
    nodeId: null as string | null,
    pointerOffsetX: 0,
    pointerOffsetY: 0,
    resizeOriginX: 0,
    resizeOriginY: 0,
    initialWidth: 0,
    initialHeight: 0,
  };
  const renderState = {
    rectMap: new Map<string, RectInfo>(),
    handleMap: new Map<string, ResizeHandleInfo>(),
  };

  const parentElement = canvas.parentElement;
  if (!parentElement) {
    throw new Error('Diagram canvas parent element is missing.');
  }

  const resizeObserver = new ResizeObserver(() => resizeCanvas());
  resizeObserver.observe(parentElement);
  parentElement.addEventListener('wheel', handleWheelZoom, { passive: false });
  parentElement.addEventListener('mousedown', handlePointerDown);
  window.addEventListener('mousemove', handlePointerMove);
  window.addEventListener('mouseup', handlePointerUp);

  function resizeCanvas(): void {
    const cssWidth = parentElement.clientWidth;
    const cssHeight = parentElement.clientHeight;
    const dpr = window.devicePixelRatio || 1;
    zoomState.dpr = dpr;

    if (!cssWidth || !cssHeight) {
      return;
    }

    canvas.width = Math.floor(cssWidth * dpr);
    canvas.height = Math.floor(cssHeight * dpr);
    canvas.style.width = `${Math.floor(cssWidth)}px`;
    canvas.style.height = `${Math.floor(cssHeight)}px`;
    applyViewportTransform();
    render();
  }

  function clear(): void {
    ctx.save();
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    ctx.restore();
  }

  function handleWheelZoom(event: WheelEvent): void {
    if (!event.ctrlKey) {
      return;
    }

    event.preventDefault();
    const nextScale = event.deltaY < 0
      ? zoomState.scale * zoomState.stepIn
      : zoomState.scale * zoomState.stepOut;

    zoomState.scale = clamp(nextScale, zoomState.minScale, zoomState.maxScale);
    render();
  }

  function handlePointerDown(event: MouseEvent): void {
    if (event.button !== 0) {
      return;
    }

    const worldPoint = toWorldPoint(event.clientX, event.clientY);
    const resizeHandle = findResizeHandleAtPoint(worldPoint.x, worldPoint.y);
    if (resizeHandle) {
      dragState.mode = 'resize';
      dragState.nodeId = resizeHandle.nodeId;
      dragState.resizeOriginX = worldPoint.x;
      dragState.resizeOriginY = worldPoint.y;
      dragState.initialWidth = resizeHandle.width;
      dragState.initialHeight = resizeHandle.height;
      parentElement.style.cursor = 'nwse-resize';
      return;
    }

    const hitNode = findNodeAtPoint(worldPoint.x, worldPoint.y);
    if (hitNode) {
      dragState.mode = 'move';
      dragState.nodeId = hitNode.id;
      dragState.pointerOffsetX = worldPoint.x - hitNode.x;
      dragState.pointerOffsetY = worldPoint.y - hitNode.y;
      parentElement.style.cursor = 'grab';
      return;
    }

    panState.dragging = true;
    panState.lastClientX = event.clientX;
    panState.lastClientY = event.clientY;
    parentElement.style.cursor = 'grabbing';
  }

  function handlePointerMove(event: MouseEvent): void {
    if (dragState.nodeId && dragState.mode === 'move') {
      moveDraggedNode(event.clientX, event.clientY);
      return;
    }

    if (dragState.nodeId && dragState.mode === 'resize') {
      resizeDraggedNode(event.clientX, event.clientY);
      return;
    }

    if (!panState.dragging) {
      updateHoverCursor(event.clientX, event.clientY);
      return;
    }

    const deltaX = event.clientX - panState.lastClientX;
    const deltaY = event.clientY - panState.lastClientY;
    panState.lastClientX = event.clientX;
    panState.lastClientY = event.clientY;
    panState.offsetX += deltaX;
    panState.offsetY += deltaY;
    render();
  }

  function handlePointerUp(): void {
    if (dragState.nodeId) {
      notifyDiagramChanged();
      dragState.mode = null;
      dragState.nodeId = null;
      parentElement.style.cursor = '';
      return;
    }

    if (!panState.dragging) {
      return;
    }

    panState.dragging = false;
    parentElement.style.cursor = '';
  }

  function applyViewportTransform(): void {
    const cssWidth = parentElement.clientWidth;
    const cssHeight = parentElement.clientHeight;
    const offsetX = (cssWidth - cssWidth * zoomState.scale) / 2 + panState.offsetX;
    const offsetY = (cssHeight - cssHeight * zoomState.scale) / 2 + panState.offsetY;

    ctx.setTransform(
      zoomState.dpr * zoomState.scale,
      0,
      0,
      zoomState.dpr * zoomState.scale,
      zoomState.dpr * offsetX,
      zoomState.dpr * offsetY,
    );
  }

  function toWorldPoint(clientX: number, clientY: number) {
    const rect = canvas.getBoundingClientRect();
    const offsetX = (parentElement.clientWidth - parentElement.clientWidth * zoomState.scale) / 2 + panState.offsetX;
    const offsetY = (parentElement.clientHeight - parentElement.clientHeight * zoomState.scale) / 2 + panState.offsetY;
    return {
      x: (clientX - rect.left) / zoomState.scale - offsetX,
      y: (clientY - rect.top) / zoomState.scale - offsetY,
    };
  }

  function findNodeAtPoint(x: number, y: number): ({ id: string } & RectInfo) | null {
    const entries = [...renderState.rectMap.entries()].reverse();
    for (const [nodeId, rect] of entries) {
      if (x >= rect.x && x <= rect.x + rect.width && y >= rect.y && y <= rect.y + rect.height) {
        return { id: nodeId, ...rect };
      }
    }
    return null;
  }

  function findResizeHandleAtPoint(x: number, y: number): ResizeHandleInfo | null {
    const entries = [...renderState.handleMap.values()].reverse();
    for (const handle of entries) {
      if (
        x >= handle.x &&
        x <= handle.x + handle.width &&
        y >= handle.y &&
        y <= handle.y + handle.height
      ) {
        return handle;
      }
    }
    return null;
  }

  function updateHoverCursor(clientX: number, clientY: number): void {
    const worldPoint = toWorldPoint(clientX, clientY);
    if (findResizeHandleAtPoint(worldPoint.x, worldPoint.y)) {
      parentElement.style.cursor = 'nwse-resize';
      return;
    }
    if (findNodeAtPoint(worldPoint.x, worldPoint.y)) {
      parentElement.style.cursor = 'grab';
      return;
    }
    parentElement.style.cursor = '';
  }

  function moveDraggedNode(clientX: number, clientY: number): void {
    const diagram = zoomState.lastDiagram;
    if (!diagram?.nodes.length) {
      return;
    }

    const node = diagram.nodes.find((candidate) => candidate.id === dragState.nodeId);
    if (!node) {
      dragState.mode = null;
      dragState.nodeId = null;
      return;
    }

    const worldPoint = toWorldPoint(clientX, clientY);
    node.x = worldPoint.x - dragState.pointerOffsetX;
    node.y = worldPoint.y - dragState.pointerOffsetY;
    render();
  }

  function resizeDraggedNode(clientX: number, clientY: number): void {
    const diagram = zoomState.lastDiagram;
    if (!diagram?.nodes.length) {
      return;
    }

    const node = diagram.nodes.find((candidate) => candidate.id === dragState.nodeId);
    if (!node) {
      dragState.mode = null;
      dragState.nodeId = null;
      return;
    }

    const worldPoint = toWorldPoint(clientX, clientY);
    const shape = String(node.shape ?? 'ROUNDED_RECTANGLE');
    const { minWidth, minHeight } = getNodeMinSize(shape);
    const nextWidth = Math.max(minWidth, dragState.initialWidth + (worldPoint.x - dragState.resizeOriginX));
    const nextHeight = Math.max(minHeight, dragState.initialHeight + (worldPoint.y - dragState.resizeOriginY));
    const { widthScale, heightScale } = getNodeSizeScale(shape);

    node.w = Math.round(nextWidth / widthScale);
    node.h = Math.round(nextHeight / heightScale);
    render();
  }

  function drawArrow(fromX: number, fromY: number, toX: number, toY: number): void {
    const headLength = 10;
    const angle = Math.atan2(toY - fromY, toX - fromX);

    ctx.beginPath();
    ctx.moveTo(fromX, fromY);
    ctx.lineTo(toX, toY);
    ctx.strokeStyle = '#64748b';
    ctx.lineWidth = 1.4;
    ctx.stroke();

    ctx.beginPath();
    ctx.moveTo(toX, toY);
    ctx.lineTo(toX - headLength * Math.cos(angle - Math.PI / 6), toY - headLength * Math.sin(angle - Math.PI / 6));
    ctx.lineTo(toX - headLength * Math.cos(angle + Math.PI / 6), toY - headLength * Math.sin(angle + Math.PI / 6));
    ctx.closePath();
    ctx.fillStyle = '#64748b';
    ctx.fill();
  }

  function resolveTableFieldAnchor(
    node: DiagramNode,
    rect: RectInfo,
    fieldName: string | undefined,
    oppositeRect: RectInfo,
  ): FieldAnchorInfo {
    if (!fieldName) {
      return {
        x: rect.x + rect.width / 2,
        y: rect.y + rect.height / 2,
      };
    }

    const fields = Array.isArray(node.fields) ? node.fields : [];
    const fieldIndex = fields.findIndex((field) => {
      if (typeof field === 'string') {
        return field === fieldName;
      }
      return (field.name ?? field.label) === fieldName;
    });

    if (fieldIndex < 0) {
      return {
        x: rect.x + rect.width / 2,
        y: rect.y + rect.height / 2,
      };
    }

    const headerTop = rect.y + 34;
    const headerHeight = 24;
    const rowHeight = 24;
    const bodyTop = headerTop + headerHeight;
    const rowCenterY = bodyTop + fieldIndex * rowHeight + rowHeight / 2;
    const targetIsRight = oppositeRect.x >= rect.x + rect.width / 2;

    return {
      x: targetIsRight ? rect.x + rect.width : rect.x,
      y: rowCenterY,
    };
  }

  function drawNode(node: DiagramNode): RectInfo {
    const x = Number(node.x ?? 40);
    const y = Number(node.y ?? 40);
    const shape = String(node.shape ?? 'ROUNDED_RECTANGLE');
    const isAttributeNode = shape === 'ELLIPSE';
    const isTableNode = shape === 'RECTANGLE';
    const attributes = Array.isArray(node.attributes) ? node.attributes : [];
    const tableFields = Array.isArray(node.fields)
      ? node.fields.filter((field): field is string | TableField => typeof field === 'string' || typeof field === 'object')
      : [];
    const hasTableFields = isTableNode && tableFields.length > 0;
    const isEntityNode = shape === 'ROUNDED_RECTANGLE';
    const defaultWidth = isAttributeNode ? 78 : 176;
    const baseHeight = hasTableFields ? 58 : (isAttributeNode ? 36 : 46);
    const rowHeight = hasTableFields ? 24 : 18;
    const defaultHeight = isAttributeNode
      ? 38
      : (baseHeight + Math.max(hasTableFields ? tableFields.length : attributes.length, 1) * rowHeight);
    const { widthScale, heightScale } = getNodeSizeScale(shape);
    const width = Number(node.w ?? node.width ?? (hasTableFields ? 320 : defaultWidth)) * widthScale;
    const height = Number(node.h ?? node.height ?? defaultHeight) * heightScale;
    const title = String(node.label ?? node.name ?? node.id ?? 'Entity');
    const underlineLabel = Boolean(node.underlineLabel);

    ctx.save();
    ctx.fillStyle = '#ffffff';
    ctx.strokeStyle = '#2563eb';
    ctx.lineWidth = 1.5;
    drawNodeFrame(ctx, shape, x, y, width, height);
    ctx.fill();
    ctx.stroke();

    if (isTableNode) {
      ctx.fillStyle = '#eff6ff';
      ctx.fillRect(x, y, width, 34);

      ctx.strokeStyle = '#dbe4f0';
      ctx.beginPath();
      ctx.moveTo(x, y + 34);
      ctx.lineTo(x + width, y + 34);
      ctx.stroke();
    }

    ctx.fillStyle = '#0f172a';
    ctx.font = 'bold 13px Segoe UI';
    const titleMetrics = ctx.measureText(title);
    const isRelationshipNode = shape === 'DIAMOND';
    const titleX = (isAttributeNode || isRelationshipNode || isEntityNode)
      ? x + (width - titleMetrics.width) / 2
      : x + 12;
    const titleY = isAttributeNode
      ? y + height / 2 + 5
      : (isRelationshipNode ? y + height / 2 + 4 : (isEntityNode ? y + height / 2 + 4 : y + 22));
    ctx.fillText(title, titleX, titleY);

    if (underlineLabel) {
      ctx.beginPath();
      ctx.moveTo(titleX, titleY + 4);
      ctx.lineTo(titleX + titleMetrics.width, titleY + 4);
      ctx.strokeStyle = '#0f172a';
      ctx.lineWidth = 1.2;
      ctx.stroke();
    }

    ctx.font = '12px Cascadia Mono';
    ctx.fillStyle = '#334155';
    const rows = attributes.length > 0 ? attributes : (node.fields ?? []);

    if (isAttributeNode || isEntityNode) {
      drawResizeHandle(ctx, x, y, width, height);
      ctx.restore();
      return { x, y, width, height };
    }

    if (hasTableFields) {
      drawRelationalTableGrid(x, y, width, height, tableFields);
      ctx.strokeStyle = '#2563eb';
      ctx.lineWidth = 1.5;
      drawNodeFrame(ctx, shape, x, y, width, height);
      ctx.stroke();
      drawResizeHandle(ctx, x, y, width, height);
      ctx.restore();
      return { x, y, width, height };
    }

    rows.forEach((attribute, index) => {
      const line = typeof attribute === 'string'
        ? attribute
        : `${attribute.name ?? attribute.label ?? 'field'}${attribute.type ? ` : ${attribute.type}` : ''}`;
      const rowStartY = shape === 'DIAMOND' ? y + 44 : (isTableNode ? y + 52 : y + 38);
      ctx.fillText(line, x + 12, rowStartY + rowHeight * index);
    });

    drawResizeHandle(ctx, x, y, width, height);
    ctx.restore();
    return { x, y, width, height };
  }

  function render(diagram: DiagramData | null = zoomState.lastDiagram): void {
    zoomState.lastDiagram = diagram;

    if (!diagram || (!diagram.nodes.length && !diagram.edges.length)) {
      overlayEl.style.display = 'flex';
      renderState.rectMap = new Map();
      renderState.handleMap = new Map();
      clear();
      return;
    }

    overlayEl.style.display = 'none';
    clear();
    applyViewportTransform();

    const nodes = Array.isArray(diagram.nodes) ? diagram.nodes : [];
    const edges = Array.isArray(diagram.edges) ? diagram.edges : [];
    const rectMap = new Map<string, RectInfo>();
    const handleMap = new Map<string, ResizeHandleInfo>();
    const nodeMap = new Map<string, DiagramNode>();

    nodes.forEach((node) => {
      const rect = drawNode(node);
      rectMap.set(node.id, rect);
      handleMap.set(node.id, createResizeHandle(node.id, rect));
      nodeMap.set(node.id, node);
    });
    renderState.rectMap = rectMap;
    renderState.handleMap = handleMap;

    edges.forEach((edge: DiagramEdge) => {
      const fromRect = rectMap.get(edge.from);
      const toRect = rectMap.get(edge.to);
      const fromNode = nodeMap.get(edge.from);
      const toNode = nodeMap.get(edge.to);
      if (!fromRect || !toRect || !fromNode || !toNode) {
        return;
      }

      const fromAnchor = resolveTableFieldAnchor(fromNode, fromRect, edge.fromField, toRect);
      const toAnchor = resolveTableFieldAnchor(toNode, toRect, edge.toField, fromRect);
      drawArrow(fromAnchor.x, fromAnchor.y, toAnchor.x, toAnchor.y);

      const label = edge.label ?? edge.type;
      if (label) {
        const midX = (fromAnchor.x + toAnchor.x) / 2;
        const midY = (fromAnchor.y + toAnchor.y) / 2;
        ctx.fillStyle = '#475569';
        ctx.font = '12px Segoe UI';
        ctx.fillText(String(label), midX + 6, midY - 4);
      }
    });
  }

  function notifyDiagramChanged(): void {
    if (!options.onDiagramChanged || !zoomState.lastDiagram) {
      return;
    }

    options.onDiagramChanged(zoomState.lastDiagram);
  }

  resizeCanvas();

  return {
    render,
    clear,
  };

  function drawRelationalTableGrid(
    x: number,
    y: number,
    width: number,
    height: number,
    tableFields: Array<string | TableField>,
  ): void {
    const headerTop = y + 34;
    const headerHeight = 24;
    const rowHeight = 24;
    const bodyTop = headerTop + headerHeight;
    const leftPadding = 10;
    const nameRatio = 0.34;
    const typeRatio = 0.22;
    const divider1X = x + width * nameRatio;
    const divider2X = x + width * (nameRatio + typeRatio);
    const tableBottom = y + height;

    ctx.fillStyle = '#f8fafc';
    ctx.fillRect(x + 1, headerTop, width - 2, headerHeight);

    ctx.strokeStyle = '#dbe4f0';
    ctx.beginPath();
    ctx.moveTo(divider1X, headerTop);
    ctx.lineTo(divider1X, tableBottom - 1);
    ctx.moveTo(divider2X, headerTop);
    ctx.lineTo(divider2X, tableBottom - 1);
    ctx.stroke();

    ctx.font = 'bold 11px Segoe UI';
    ctx.fillStyle = '#334155';
    ctx.fillText('Name', x + leftPadding, headerTop + 16);
    ctx.fillText('Type', divider1X + leftPadding, headerTop + 16);
    ctx.fillText('Constraints', divider2X + leftPadding, headerTop + 16);

    ctx.font = '11px Cascadia Mono';
    tableFields.forEach((field, index) => {
      const rowTop = bodyTop + index * rowHeight;
      const rowCenterY = rowTop + 16;

      ctx.strokeStyle = '#e2e8f0';
      ctx.beginPath();
      ctx.moveTo(x + 1, rowTop);
      ctx.lineTo(x + width - 1, rowTop);
      ctx.stroke();

      const normalized = typeof field === 'string'
        ? { name: field, type: '', constraints: '' }
        : field;
      const nameText = normalized.name ?? normalized.label ?? '-';
      const typeText = normalized.type ?? '-';
      const constraintsText = normalized.constraints ?? '-';

      ctx.fillStyle = '#1e293b';
      ctx.fillText(truncateText(nameText, divider1X - x - leftPadding * 2), x + leftPadding, rowCenterY);
      ctx.fillText(truncateText(typeText, divider2X - divider1X - leftPadding * 2), divider1X + leftPadding, rowCenterY);
      ctx.fillText(truncateText(constraintsText, x + width - divider2X - leftPadding * 2), divider2X + leftPadding, rowCenterY);
    });

    ctx.beginPath();
    ctx.moveTo(x + 1, tableBottom - 1);
    ctx.lineTo(x + width - 1, tableBottom - 1);
    ctx.stroke();
  }
}

function createResizeHandle(nodeId: string, rect: RectInfo): ResizeHandleInfo {
  const size = 12;
  return {
    nodeId,
    x: rect.x + rect.width - size - 4,
    y: rect.y + rect.height - size - 4,
    width: size,
    height: size,
  };
}

function drawResizeHandle(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  width: number,
  height: number,
): void {
  const size = 12;
  const handleX = x + width - size - 4;
  const handleY = y + height - size - 4;
  ctx.fillStyle = '#dbeafe';
  ctx.strokeStyle = '#2563eb';
  ctx.lineWidth = 1;
  ctx.beginPath();
  ctx.rect(handleX, handleY, size, size);
  ctx.fill();
  ctx.stroke();
}

function getNodeSizeScale(shape: string): { widthScale: number; heightScale: number } {
  if (shape === 'RECTANGLE') {
    return { widthScale: 0.82, heightScale: 0.86 };
  }
  if (shape === 'ELLIPSE') {
    return { widthScale: 1, heightScale: 1 };
  }
  return { widthScale: 0.78, heightScale: 0.82 };
}

function getNodeMinSize(shape: string): { minWidth: number; minHeight: number } {
  if (shape === 'ELLIPSE') {
    return { minWidth: 48, minHeight: 28 };
  }
  if (shape === 'RECTANGLE') {
    return { minWidth: 180, minHeight: 100 };
  }
  if (shape === 'DIAMOND') {
    return { minWidth: 90, minHeight: 60 };
  }
  return { minWidth: 110, minHeight: 58 };
}

function clamp(value: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, value));
}

function drawNodeFrame(
  ctx: CanvasRenderingContext2D,
  shape: string,
  x: number,
  y: number,
  width: number,
  height: number,
): void {
  if (shape === 'ELLIPSE') {
    drawEllipsePath(ctx, x, y, width, height);
    return;
  }

  if (shape === 'DIAMOND') {
    drawDiamondPath(ctx, x, y, width, height);
    return;
  }

  if (shape === 'RECTANGLE') {
    drawRectanglePath(ctx, x, y, width, height);
    return;
  }

  roundRect(ctx, x, y, width, height, 14);
}

function drawRectanglePath(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  width: number,
  height: number,
): void {
  ctx.beginPath();
  ctx.rect(x, y, width, height);
  ctx.closePath();
}

function drawEllipsePath(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  width: number,
  height: number,
): void {
  ctx.beginPath();
  ctx.ellipse(x + width / 2, y + height / 2, width / 2, height / 2, 0, 0, Math.PI * 2);
  ctx.closePath();
}

function drawDiamondPath(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  width: number,
  height: number,
): void {
  ctx.beginPath();
  ctx.moveTo(x + width / 2, y);
  ctx.lineTo(x + width, y + height / 2);
  ctx.lineTo(x + width / 2, y + height);
  ctx.lineTo(x, y + height / 2);
  ctx.closePath();
}

function roundRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  width: number,
  height: number,
  radius: number,
  tl = true,
  tr = true,
  br = true,
  bl = true,
): void {
  ctx.beginPath();
  ctx.moveTo(x + (tl ? radius : 0), y);
  ctx.lineTo(x + width - (tr ? radius : 0), y);
  if (tr) ctx.quadraticCurveTo(x + width, y, x + width, y + radius);
  else ctx.lineTo(x + width, y);
  ctx.lineTo(x + width, y + height - (br ? radius : 0));
  if (br) ctx.quadraticCurveTo(x + width, y + height, x + width - radius, y + height);
  else ctx.lineTo(x + width, y + height);
  ctx.lineTo(x + (bl ? radius : 0), y + height);
  if (bl) ctx.quadraticCurveTo(x, y + height, x, y + height - radius);
  else ctx.lineTo(x, y + height);
  ctx.lineTo(x, y + (tl ? radius : 0));
  if (tl) ctx.quadraticCurveTo(x, y, x + radius, y);
  else ctx.lineTo(x, y);
  ctx.closePath();
}

function truncateText(text: string, maxWidth: number): string {
  const value = String(text ?? '');
  if (value.length <= 0) {
    return '-';
  }

  const approxMaxChars = Math.max(1, Math.floor(maxWidth / 7));
  if (value.length <= approxMaxChars) {
    return value;
  }

  return `${value.slice(0, Math.max(1, approxMaxChars - 3))}...`;
}
