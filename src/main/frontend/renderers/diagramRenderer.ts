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

const ctxRef: { current: CanvasRenderingContext2D | null } = { current: null };

export function createDiagramRenderer(
  canvas: HTMLCanvasElement,
  overlayEl: HTMLElement,
  options: RendererOptions = {},
) {
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    throw new Error('2D canvas context is not available.');
  }

  ctxRef.current = ctx;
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
    nodeId: null as string | null,
    pointerOffsetX: 0,
    pointerOffsetY: 0,
  };
  const renderState = {
    rectMap: new Map<string, RectInfo>(),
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
    const hitNode = findNodeAtPoint(worldPoint.x, worldPoint.y);
    if (hitNode) {
      dragState.nodeId = hitNode.id;
      dragState.pointerOffsetX = worldPoint.x - hitNode.x;
      dragState.pointerOffsetY = worldPoint.y - hitNode.y;
      parentElement.style.cursor = 'grabbing';
      return;
    }

    panState.dragging = true;
    panState.lastClientX = event.clientX;
    panState.lastClientY = event.clientY;
    parentElement.style.cursor = 'grabbing';
  }

  function handlePointerMove(event: MouseEvent): void {
    if (dragState.nodeId) {
      moveDraggedNode(event.clientX, event.clientY);
      return;
    }

    if (!panState.dragging) {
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

  function moveDraggedNode(clientX: number, clientY: number): void {
    const diagram = zoomState.lastDiagram;
    if (!diagram?.nodes.length) {
      return;
    }

    const node = diagram.nodes.find((candidate) => candidate.id === dragState.nodeId);
    if (!node) {
      dragState.nodeId = null;
      return;
    }

    const worldPoint = toWorldPoint(clientX, clientY);
    node.x = worldPoint.x - dragState.pointerOffsetX;
    node.y = worldPoint.y - dragState.pointerOffsetY;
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

  function drawNode(node: DiagramNode): RectInfo {
    const x = Number(node.x ?? 40);
    const y = Number(node.y ?? 40);
    const shape = String(node.shape ?? 'ROUNDED_RECTANGLE');
    const isAttributeNode = shape === 'ELLIPSE';
    const attributes = Array.isArray(node.attributes) ? node.attributes : [];
    const defaultWidth = isAttributeNode ? 110 : 220;
    const baseHeight = 58;
    const rowHeight = 22;
    const defaultHeight = isAttributeNode
      ? (baseHeight + rowHeight) / 2
      : (baseHeight + Math.max(attributes.length, 1) * rowHeight);
    const width = Number(node.w ?? node.width ?? defaultWidth);
    const height = Number(node.h ?? node.height ?? defaultHeight);
    const title = String(node.label ?? node.name ?? node.id ?? 'Entity');
    const underlineLabel = Boolean(node.underlineLabel);

    ctx.save();
    ctx.fillStyle = '#ffffff';
    ctx.strokeStyle = '#2563eb';
    ctx.lineWidth = 1.5;
    drawNodeFrame(shape, x, y, width, height);
    ctx.fill();
    ctx.stroke();

    if (shape === 'ROUNDED_RECTANGLE' || shape === 'RECTANGLE') {
      ctx.fillStyle = '#eff6ff';
      roundRect(ctx, x, y, width, 40, 14, true, true, false, false);
      ctx.fill();

      ctx.strokeStyle = '#dbe4f0';
      ctx.beginPath();
      ctx.moveTo(x, y + 40);
      ctx.lineTo(x + width, y + 40);
      ctx.stroke();
    }

    ctx.fillStyle = '#0f172a';
    ctx.font = 'bold 15px Segoe UI';
    const titleMetrics = ctx.measureText(title);
    const isRelationshipNode = shape === 'DIAMOND';
    const titleX = (isAttributeNode || isRelationshipNode)
      ? x + (width - titleMetrics.width) / 2
      : x + 14;
    const titleY = isAttributeNode
      ? y + height / 2 + 5
      : (isRelationshipNode ? y + height / 2 + 5 : y + 25);
    ctx.fillText(title, titleX, titleY);

    if (underlineLabel) {
      ctx.beginPath();
      ctx.moveTo(titleX, titleY + 4);
      ctx.lineTo(titleX + titleMetrics.width, titleY + 4);
      ctx.strokeStyle = '#0f172a';
      ctx.lineWidth = 1.2;
      ctx.stroke();
    }

    ctx.font = '13px Cascadia Mono';
    ctx.fillStyle = '#334155';
    const rows = attributes.length > 0 ? attributes : (node.fields ?? []);
    if (isAttributeNode) {
      ctx.restore();
      return { x, y, width, height };
    }

    rows.forEach((attribute, index) => {
      const line = typeof attribute === 'string'
        ? attribute
        : `${attribute.name ?? attribute.label ?? 'field'}${attribute.type ? ` : ${attribute.type}` : ''}`;
      const rowStartY = shape === 'DIAMOND' ? y + 52 : y + 64;
      ctx.fillText(line, x + 14, rowStartY + rowHeight * index);
    });

    ctx.restore();
    return { x, y, width, height };
  }

  function render(diagram: DiagramData | null = zoomState.lastDiagram): void {
    zoomState.lastDiagram = diagram;

    if (!diagram || (!diagram.nodes.length && !diagram.edges.length)) {
      overlayEl.style.display = 'flex';
      renderState.rectMap = new Map();
      clear();
      return;
    }

    overlayEl.style.display = 'none';
    clear();
    applyViewportTransform();

    const rectMap = new Map<string, RectInfo>();
    diagram.nodes.forEach((node) => {
      rectMap.set(node.id, drawNode(node));
    });
    renderState.rectMap = rectMap;

    diagram.edges.forEach((edge: DiagramEdge) => {
      const fromRect = rectMap.get(edge.from);
      const toRect = rectMap.get(edge.to);
      if (!fromRect || !toRect) {
        return;
      }

      const fromX = fromRect.x + fromRect.width / 2;
      const fromY = fromRect.y + fromRect.height;
      const toX = toRect.x + toRect.width / 2;
      const toY = toRect.y;
      drawArrow(fromX, fromY, toX, toY);

      const label = edge.label ?? edge.type;
      if (label) {
        const midX = (fromX + toX) / 2;
        const midY = (fromY + toY) / 2;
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
}

function clamp(value: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, value));
}

function drawNodeFrame(shape: string, x: number, y: number, width: number, height: number): void {
  if (shape === 'ELLIPSE') {
    drawEllipsePath(x, y, width, height);
    return;
  }

  if (shape === 'DIAMOND') {
    drawDiamondPath(x, y, width, height);
    return;
  }

  if (shape === 'RECTANGLE') {
    drawRectanglePath(x, y, width, height);
    return;
  }

  roundRect(ctxRef.current as CanvasRenderingContext2D, x, y, width, height, 14);
}

function drawRectanglePath(x: number, y: number, width: number, height: number): void {
  const ctx = ctxRef.current as CanvasRenderingContext2D;
  ctx.beginPath();
  ctx.rect(x, y, width, height);
  ctx.closePath();
}

function drawEllipsePath(x: number, y: number, width: number, height: number): void {
  const ctx = ctxRef.current as CanvasRenderingContext2D;
  ctx.beginPath();
  ctx.ellipse(x + width / 2, y + height / 2, width / 2, height / 2, 0, 0, Math.PI * 2);
  ctx.closePath();
}

function drawDiamondPath(x: number, y: number, width: number, height: number): void {
  const ctx = ctxRef.current as CanvasRenderingContext2D;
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
