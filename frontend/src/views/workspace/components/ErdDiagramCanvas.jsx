import { memo, useCallback, useEffect, useRef, useState } from 'react';
import {
  resolveEdgeRendering,
  resolveParallelLines,
} from './erdEdgeRendering.js';

const INITIAL_VIEW_BOX = {
  x: 0,
  y: 0,
  width: 960,
  height: 540,
};

const MIN_VIEW_BOX_WIDTH = 240;
const MAX_VIEW_BOX_WIDTH = 2400;
const ZOOM_IN_FACTOR = 0.9;
const ZOOM_OUT_FACTOR = 1.1;
const ONE_CARDINALITY_MARKER_ID = 'erd-one-cardinality-arrow';

export const ErdDiagramCanvas = memo(function ErdDiagramCanvas({
  diagram,
  svgRef,
  onMoveNode,
  onMoveNodeCommit,
  onViewportCommit,
}) {
  const dragRef = useRef(null);
  const panRef = useRef(null);
  const wheelCommitTimerRef = useRef(null);
  const viewBoxRef = useRef(resolveViewport(diagram?.viewport));
  const [viewBox, setViewBoxState] = useState(viewBoxRef.current);
  const nodes = Array.isArray(diagram?.nodes) ? diagram.nodes : [];
  const edges = Array.isArray(diagram?.edges) ? diagram.edges : [];
  const nodeMap = new Map(nodes.map((node) => [node.id, node]));

  const setViewBox = useCallback((nextValue) => {
    setViewBoxState((current) => {
      const resolved = typeof nextValue === 'function'
        ? nextValue(current)
        : nextValue;

      viewBoxRef.current = resolved;
      return resolved;
    });
  }, []);

  const commitViewport = useCallback(() => {
    onViewportCommit?.(viewBoxRef.current);
  }, [onViewportCommit]);

  const scheduleViewportCommit = useCallback(() => {
    window.clearTimeout(wheelCommitTimerRef.current);
    wheelCommitTimerRef.current = window.setTimeout(commitViewport, 350);
  }, [commitViewport]);

  useEffect(() => {
    const nextViewBox = resolveViewport(diagram?.viewport);
    viewBoxRef.current = nextViewBox;
    setViewBoxState(nextViewBox);
  }, [diagram?.viewport]);

  useEffect(() => () => {
    window.clearTimeout(wheelCommitTimerRef.current);
  }, []);

  const handleCanvasPointerDown = useCallback((event) => {
    if (event.button !== 0) {
      return;
    }

    event.preventDefault();
    event.currentTarget.setPointerCapture?.(event.pointerId);
    panRef.current = {
      pointerId: event.pointerId,
      startClientX: event.clientX,
      startClientY: event.clientY,
      startViewBox: viewBox,
    };
  }, [viewBox]);

  const handleNodePointerDown = useCallback((event, node) => {
    if (event.button !== 0) {
      return;
    }

    const svg = event.currentTarget.ownerSVGElement;
    const point = toSvgPoint(event, svg);

    event.preventDefault();
    event.stopPropagation();
    svg?.setPointerCapture?.(event.pointerId);
    dragRef.current = {
      pointerId: event.pointerId,
      nodeId: node.id,
      offsetX: point.x - resolveX(node),
      offsetY: point.y - resolveY(node),
      latestX: resolveX(node),
      latestY: resolveY(node),
    };
  }, []);

  const handlePointerMove = useCallback((event) => {
    const drag = dragRef.current;

    if (drag && drag.pointerId === event.pointerId) {
      const point = toSvgPoint(event, event.currentTarget);
      onMoveNode?.(
        drag.nodeId,
        point.x - drag.offsetX,
        point.y - drag.offsetY,
      );
      drag.latestX = point.x - drag.offsetX;
      drag.latestY = point.y - drag.offsetY;
      return;
    }

    const pan = panRef.current;

    if (!pan || pan.pointerId !== event.pointerId) {
      return;
    }

    const bounds = event.currentTarget.getBoundingClientRect();
    const scaleX = pan.startViewBox.width / bounds.width;
    const scaleY = pan.startViewBox.height / bounds.height;
    const deltaX = (event.clientX - pan.startClientX) * scaleX;
    const deltaY = (event.clientY - pan.startClientY) * scaleY;

    setViewBox({
      ...pan.startViewBox,
      x: pan.startViewBox.x - deltaX,
      y: pan.startViewBox.y - deltaY,
    });
  }, [onMoveNode]);

  const handlePointerUp = useCallback((event) => {
    const drag = dragRef.current;

    if (drag && drag.pointerId === event.pointerId) {
      event.currentTarget.releasePointerCapture?.(event.pointerId);
      dragRef.current = null;
      onMoveNodeCommit?.(
        drag.nodeId,
        drag.latestX,
        drag.latestY,
      );
      return;
    }

    const pan = panRef.current;

    if (!pan || pan.pointerId !== event.pointerId) {
      return;
    }

    event.currentTarget.releasePointerCapture?.(event.pointerId);
    panRef.current = null;
    commitViewport();
  }, [commitViewport, onMoveNodeCommit]);

  const applyZoom = useCallback((zoomFactor) => {
    setViewBox((currentViewBox) => {
      const nextWidth =
        clamp(
          currentViewBox.width * zoomFactor,
          MIN_VIEW_BOX_WIDTH,
          MAX_VIEW_BOX_WIDTH,
        );

      if (nextWidth === currentViewBox.width) {
        return currentViewBox;
      }

      const aspectRatio =
        currentViewBox.height / currentViewBox.width;
      const nextHeight =
        nextWidth * aspectRatio;
      const centerX =
        currentViewBox.x + currentViewBox.width / 2;
      const centerY =
        currentViewBox.y + currentViewBox.height / 2;

      return {
        x: centerX - nextWidth / 2,
        y: centerY - nextHeight / 2,
        width: nextWidth,
        height: nextHeight,
      };
    });
    scheduleViewportCommit();
  }, [scheduleViewportCommit, setViewBox]);

  const handleZoomIn = useCallback(() => {
    applyZoom(ZOOM_IN_FACTOR);
  }, [applyZoom]);

  const handleZoomOut = useCallback(() => {
    applyZoom(ZOOM_OUT_FACTOR);
  }, [applyZoom]);

  if (nodes.length === 0) {
    return (
      <div className="diagram-overlay">
        The ER diagram is empty.
      </div>
    );
  }

  return (
    <div className="diagram-canvas-shell">
      <div className="diagram-zoom-controls" aria-label="ER diagram zoom controls">
        <button className="diagram-zoom-btn" type="button" onClick={handleZoomIn} aria-label="Zoom in">
          +
        </button>
        <button className="diagram-zoom-btn" type="button" onClick={handleZoomOut} aria-label="Zoom out">
          -
        </button>
      </div>
      <svg
        ref={svgRef}
        width="100%"
        height="100%"
        viewBox={`${viewBox.x} ${viewBox.y} ${viewBox.width} ${viewBox.height}`}
        role="img"
        aria-label="ER diagram"
        onPointerDown={handleCanvasPointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerUp}
        style={{ cursor: panRef.current ? 'grabbing' : 'grab', touchAction: 'none' }}
      >
        <defs>
          <marker
            id={ONE_CARDINALITY_MARKER_ID}
            viewBox="0 0 10 10"
            refX="8"
            refY="5"
            markerWidth="7"
            markerHeight="7"
            orient="auto-start-reverse"
          >
            <path d="M 0 0 L 10 5 L 0 10 z" fill="#64748b" />
          </marker>
        </defs>
        <rect
          x={viewBox.x}
          y={viewBox.y}
          width={viewBox.width}
          height={viewBox.height}
          fill="transparent"
        />
        {edges.map((edge) => renderEdge(edge, nodeMap))}
        {nodes.map((node) => (
          <g
            key={node.id}
            transform={`translate(${resolveX(node)}, ${resolveY(node)})`}
            onPointerDown={(event) => handleNodePointerDown(event, node)}
            style={{ cursor: 'grab', touchAction: 'none' }}
          >
            {renderNodeShape(node)}
            {renderNodeLabel(node)}
          </g>
        ))}
      </svg>
    </div>
  );
}, arePropsEquivalent);

function renderEdge(edge, nodeMap) {
  const fromNode = nodeMap.get(edge.from);
  const toNode = nodeMap.get(edge.to);

  if (!fromNode || !toNode) {
    return null;
  }

  const line = resolveEdgeLine(fromNode, toNode);
  const rendering = resolveEdgeRendering(
    edge?.sourceEndpoint,
    edge?.targetEndpoint,
  );

  if (rendering.doubleLine) {
    return renderDoubleEdge(edge, line, rendering);
  }

  return (
    <g key={edge.id}>
      {renderDiagramLine(line, {
        markerStart: rendering.markerStart,
        markerEnd: rendering.markerEnd,
      })}
    </g>
  );
}

function renderDoubleEdge(edge, line, rendering) {
  const [firstLine, secondLine] = resolveParallelLines(line);

  return (
    <g key={edge.id}>
      {renderDiagramLine(firstLine)}
      {renderDiagramLine(secondLine)}
      {renderMarkerCarrier(line, rendering)}
    </g>
  );
}

function renderDiagramLine(line, markers = {}) {
  return (
    <line
      x1={line.x1}
      y1={line.y1}
      x2={line.x2}
      y2={line.y2}
      stroke="#64748b"
      strokeWidth="2"
      markerStart={resolveMarker(markers.markerStart)}
      markerEnd={resolveMarker(markers.markerEnd)}
    />
  );
}

function renderMarkerCarrier(line, rendering) {
  if (!rendering.markerStart && !rendering.markerEnd) {
    return null;
  }

  return (
    <line
      x1={line.x1}
      y1={line.y1}
      x2={line.x2}
      y2={line.y2}
      stroke="transparent"
      strokeWidth="2"
      pointerEvents="none"
      markerStart={resolveMarker(rendering.markerStart)}
      markerEnd={resolveMarker(rendering.markerEnd)}
    />
  );
}

function resolveMarker(visible) {
  return visible
    ? `url(#${ONE_CARDINALITY_MARKER_ID})`
    : undefined;
}

function resolveEdgeLine(fromNode, toNode) {
  const fromCenter = resolveNodeCenter(fromNode);
  const toCenter = resolveNodeCenter(toNode);

  const sourcePoint = resolveBoundaryPoint(fromNode, toCenter);
  const targetPoint = resolveBoundaryPoint(toNode, fromCenter);

  return {
    x1: sourcePoint.x,
    y1: sourcePoint.y,
    x2: targetPoint.x,
    y2: targetPoint.y,
  };
}

function resolveBoundaryPoint(node, towardPoint) {
  const center = resolveNodeCenter(node);
  const width = resolveNodeWidth(node);
  const height = resolveNodeHeight(node);
  const dx = towardPoint.x - center.x;
  const dy = towardPoint.y - center.y;

  if (dx === 0 && dy === 0) {
    return center;
  }

  const style = resolveNodeStyle(node);

  if (isEllipseLikeShape(style.shape)) {
    return resolveEllipseBoundaryPoint(center, width, height, dx, dy);
  }

  if (style.shape === 'DIAMOND') {
    return resolveDiamondBoundaryPoint(center, width, height, dx, dy);
  }

  return resolveRectangleBoundaryPoint(center, width, height, dx, dy);
}

function resolveRectangleBoundaryPoint(center, width, height, dx, dy) {
  const halfWidth = width / 2;
  const halfHeight = height / 2;
  const scale = Math.min(
    Math.abs(halfWidth / dx),
    Math.abs(halfHeight / dy),
  );

  return {
    x: center.x + dx * scale,
    y: center.y + dy * scale,
  };
}

function resolveEllipseBoundaryPoint(center, width, height, dx, dy) {
  const radiusX = width / 2;
  const radiusY = height / 2;
  const scale = 1 / Math.sqrt(
    (dx * dx) / (radiusX * radiusX) +
    (dy * dy) / (radiusY * radiusY),
  );

  return {
    x: center.x + dx * scale,
    y: center.y + dy * scale,
  };
}

function resolveDiamondBoundaryPoint(center, width, height, dx, dy) {
  const halfWidth = width / 2;
  const halfHeight = height / 2;
  const denominator =
    Math.abs(dx) / halfWidth +
    Math.abs(dy) / halfHeight;

  if (denominator === 0) {
    return center;
  }

  const scale = 1 / denominator;

  return {
    x: center.x + dx * scale,
    y: center.y + dy * scale,
  };
}

function isEllipseLikeShape(shape) {
  return shape === 'ELLIPSE' || shape === 'CIRCLE';
}

function renderNodeShape(node) {
  const style = resolveNodeStyle(node);
  const width = resolveNodeWidth(node);
  const height = resolveNodeHeight(node);
  const fill = style.fillColor;
  const stroke = style.borderColor;

  switch (style.shape) {
    case 'CIRCLE': {
      const radius = Math.min(width, height) / 2;
      return (
        <circle
          cx={width / 2}
          cy={height / 2}
          r={radius}
          fill={fill}
          stroke={stroke}
          strokeWidth="2"
        />
      );
    }

    case 'ELLIPSE':
      return (
        <ellipse
          cx={width / 2}
          cy={height / 2}
          rx={width / 2}
          ry={height / 2}
          fill={fill}
          stroke={stroke}
          strokeWidth="2"
        />
      );

    case 'DIAMOND':
      return (
        <polygon
          points={`${width / 2},0 ${width},${height / 2} ${width / 2},${height} 0,${height / 2}`}
          fill={fill}
          stroke={stroke}
          strokeWidth="2"
        />
      );

    case 'ROUNDED_RECTANGLE':
      return (
        <rect
          width={width}
          height={height}
          rx="10"
          fill={fill}
          stroke={stroke}
          strokeWidth="2"
        />
      );

    case 'RECTANGLE':
    default:
      return (
        <rect
          width={width}
          height={height}
          fill={fill}
          stroke={stroke}
          strokeWidth="2"
        />
      );
  }
}

function renderNodeLabel(node) {
  const name = resolveNodeName(node);
  const centerX = resolveNodeWidth(node) / 2;
  const textBaselineY = resolveNodeHeight(node) / 2 + 5;
  const identifier = isIdentifierNode(node);

  return (
    <>
      <text
        x={centerX}
        y={textBaselineY}
        fill="#111827"
        fontSize="14"
        textAnchor="middle"
        textDecoration={identifier ? 'underline' : undefined}
        pointerEvents="none"
      >
        {name}
      </text>
    </>
  );
}

function isIdentifierNode(node) {
  const value = node?.labelUnderline ?? node?.identifier;

  if (typeof value === 'boolean') {
    return value;
  }

  if (typeof value === 'number') {
    return value === 1;
  }

  if (typeof value === 'string') {
    return value.trim().toLowerCase() === 'true';
  }

  return false;
}

function resolveNodeName(node) {
  return String(node.name ?? node.label ?? node.id);
}

function resolveX(node) {
  return normalizeCoordinate(node?.x, 80);
}

function resolveY(node) {
  return normalizeCoordinate(node?.y, 80);
}

function resolveCenterX(node) {
  return resolveX(node) + resolveNodeWidth(node) / 2;
}

function resolveCenterY(node) {
  return resolveY(node) + resolveNodeHeight(node) / 2;
}

function resolveNodeCenter(node) {
  return {
    x: resolveCenterX(node),
    y: resolveCenterY(node),
  };
}

function resolveNodeWidth(node) {
  return normalizePositiveNumber(node?.style?.width, defaultWidthOf(node));
}

function resolveNodeHeight(node) {
  return normalizePositiveNumber(node?.style?.height, defaultHeightOf(node));
}

function resolveNodeStyle(node) {
  const source = node?.style && typeof node.style === 'object'
    ? node.style
    : {};

  return {
    shape: normalizeShape(source.shape, node?.type),
    fillColor: normalizeColor(source.fillColor, '#ffffff'),
    borderColor: normalizeColor(source.borderColor, '#94a3b8'),
  };
}

function normalizeShape(shape, type) {
  const normalized = String(shape ?? '').trim().toUpperCase();

  if (['CIRCLE', 'ELLIPSE', 'RECTANGLE', 'ROUNDED_RECTANGLE', 'DIAMOND'].includes(normalized)) {
    return normalized;
  }

  return defaultShapeOf(type);
}

function defaultShapeOf(type) {
  switch (String(type ?? '').trim().toUpperCase()) {
    case 'ATTRIBUTE':
      return 'ELLIPSE';
    case 'RELATIONSHIP':
      return 'DIAMOND';
    case 'ENTITY':
    default:
      return 'RECTANGLE';
  }
}

function defaultWidthOf(node) {
  switch (String(node?.type ?? '').trim().toUpperCase()) {
    case 'ATTRIBUTE':
    case 'RELATIONSHIP':
      return 100;
    case 'ENTITY':
    default:
      return 120;
  }
}

function defaultHeightOf(node) {
  switch (String(node?.type ?? '').trim().toUpperCase()) {
    case 'ATTRIBUTE':
      return 50;
    case 'RELATIONSHIP':
    case 'ENTITY':
    default:
      return 60;
  }
}

function normalizeCoordinate(value, fallback) {
  const coordinate = Number(value);
  return Number.isFinite(coordinate) ? coordinate : fallback;
}

function normalizePositiveNumber(value, fallback) {
  const number = Number(value);
  return Number.isFinite(number) && number > 0 ? number : fallback;
}

function normalizeColor(value, fallback) {
  if (typeof value !== 'string') {
    return fallback;
  }

  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : fallback;
}

function clamp(value, min, max) {
  return Math.min(
    Math.max(value, min),
    max,
  );
}

function resolveViewport(viewport) {
  const x = normalizeCoordinate(viewport?.x, INITIAL_VIEW_BOX.x);
  const y = normalizeCoordinate(viewport?.y, INITIAL_VIEW_BOX.y);
  const width = normalizePositiveNumber(viewport?.width, INITIAL_VIEW_BOX.width);
  const height = normalizePositiveNumber(viewport?.height, INITIAL_VIEW_BOX.height);

  return {
    x,
    y,
    width,
    height,
  };
}

function toSvgPoint(event, svg) {
  const bounds = svg.getBoundingClientRect();
  const viewBox = svg.viewBox.baseVal;
  const scaleX = viewBox.width / bounds.width;
  const scaleY = viewBox.height / bounds.height;

  return {
    x: viewBox.x + (event.clientX - bounds.left) * scaleX,
    y: viewBox.y + (event.clientY - bounds.top) * scaleY,
  };
}

function arePropsEquivalent(previous, next) {
  return (
    previous.diagram === next.diagram &&
    previous.svgRef === next.svgRef &&
    previous.onMoveNode === next.onMoveNode &&
    previous.onMoveNodeCommit === next.onMoveNodeCommit &&
    previous.onViewportCommit === next.onViewportCommit
  );
}
