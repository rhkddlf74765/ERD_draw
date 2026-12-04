import { memo, useCallback, useEffect, useRef, useState } from 'react';
import { RELATIONAL_COLORS, themeRelationalStyle } from './diagramTheme.js';
import {
  curvePath,
  pointOnCurve,
  resolveCurveControlPoint,
  resolveEdgeCurveOffsets,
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

export const RelationalDiagramCanvas = memo(function RelationalDiagramCanvas({
  diagram,
  onMoveNode,
  onNodeMoveCommit,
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
  const edgeCurveOffsets = resolveEdgeCurveOffsets(edges);

  const setViewBox = useCallback((nextValue) => {
    setViewBoxState((current) => {
      const resolved = typeof nextValue === 'function'
        ? nextValue(current)
        : nextValue;

      viewBoxRef.current = resolved;
      return resolved;
    });
  }, []);

  const commitViewportPatch = useCallback((patch) => {
    onViewportCommit?.(patch);
  }, [onViewportCommit]);

  const scheduleViewportCommit = useCallback(() => {
    window.clearTimeout(wheelCommitTimerRef.current);
    wheelCommitTimerRef.current = window.setTimeout(() => {
      commitViewportPatch(viewBoxRef.current);
    }, 350);
  }, [commitViewportPatch]);

  // 서버가 준 화면 위치 값이 실제로 바뀔 때만 화면을 맞춘다.
  // viewport 객체가 새로 만들어졌다는 이유만으로 되돌리면, 사용자가 옮겨 둔 화면이 저장된 위치로 튄다
  const viewportX = diagram?.viewport?.x;
  const viewportY = diagram?.viewport?.y;
  const viewportWidth = diagram?.viewport?.width;
  const viewportHeight = diagram?.viewport?.height;

  useEffect(() => {
    const nextViewBox = resolveViewport({
      x: viewportX,
      y: viewportY,
      width: viewportWidth,
      height: viewportHeight,
    });
    viewBoxRef.current = nextViewBox;
    setViewBoxState(nextViewBox);
  }, [viewportX, viewportY, viewportWidth, viewportHeight]);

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
      onNodeMoveCommit?.(drag.nodeId, drag.latestX, drag.latestY);
      return;
    }

    const pan = panRef.current;

    if (!pan || pan.pointerId !== event.pointerId) {
      return;
    }

    event.currentTarget.releasePointerCapture?.(event.pointerId);
    panRef.current = null;
    commitViewportPatch({
      x: viewBoxRef.current.x,
      y: viewBoxRef.current.y,
    });
  }, [commitViewportPatch, onNodeMoveCommit]);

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
        Click Draw Relational to generate a relational model diagram.
      </div>
    );
  }

  return (
    <div className="diagram-canvas-shell">
      <div className="diagram-zoom-controls" aria-label="Relational diagram zoom controls">
        <button className="diagram-zoom-btn" type="button" onClick={handleZoomIn} aria-label="Zoom in">
          +
        </button>
        <button className="diagram-zoom-btn" type="button" onClick={handleZoomOut} aria-label="Zoom out">
          -
        </button>
      </div>
      <svg
        width="100%"
        height="100%"
        viewBox={`${viewBox.x} ${viewBox.y} ${viewBox.width} ${viewBox.height}`}
        role="img"
        aria-label="Relational model diagram"
        onPointerDown={handleCanvasPointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerUp}
        style={{ cursor: panRef.current ? 'grabbing' : 'grab', touchAction: 'none' }}
      >
        <rect
          x={viewBox.x}
          y={viewBox.y}
          width={viewBox.width}
          height={viewBox.height}
          fill="transparent"
        />
        {edges.map((edge) => renderEdge(edge, nodeMap, edgeCurveOffsets.get(edge.id) ?? 0))}
        {nodes.map((node) => renderNode(node, handleNodePointerDown))}
      </svg>
    </div>
  );
}, arePropsEquivalent);

function renderEdge(edge, nodeMap, curveOffset) {
  const fromNode = nodeMap.get(edge.from);
  const toNode = nodeMap.get(edge.to);

  if (!fromNode || !toNode) {
    return null;
  }
  const fromWidth = resolveNodeWidth(fromNode);
  const fromHeight = resolveNodeHeight(fromNode);
  const toHeight = resolveNodeHeight(toNode);
  const label = resolveEdgeLabel(edge);

  const start = { x: resolveX(fromNode) + fromWidth, y: resolveY(fromNode) + fromHeight / 2 };
  const end = { x: resolveX(toNode), y: resolveY(toNode) + toHeight / 2 };
  // 같은 두 테이블을 잇는 FK가 여러 개면(재귀 관계, 반복 참여) 곡선으로 벌려 겹치지 않게 한다
  const control = resolveCurveControlPoint(start, end, curveOffset);
  const curve = { x1: start.x, y1: start.y, cx: control.x, cy: control.y, x2: end.x, y2: end.y };
  const labelPoint = pointOnCurve(curve, 0.5);

  return (
    <g key={edge.id}>
      <path
        d={curvePath(curve)}
        fill="none"
        stroke={RELATIONAL_COLORS.edge}
        strokeWidth="2"
      />
      {label ? (
        <text
          x={labelPoint.x}
          y={labelPoint.y - 8}
          fill={RELATIONAL_COLORS.edge}
          fontSize="11"
          textAnchor="middle"
        >
          {label}
        </text>
      ) : null}
    </g>
  );
}

function renderNode(node, handleNodePointerDown) {
  const style = resolveNodeStyle(node);
  const columns = resolveColumns(node);
  const width = resolveNodeWidth(node);
  const height = resolveNodeHeight(node);
  const headerHeight = resolveHeaderHeight(node);
  const rowHeight = resolveRowHeight(node);

  return (
    <g
      key={node.id}
      transform={`translate(${resolveX(node)}, ${resolveY(node)})`}
      onPointerDown={(event) => handleNodePointerDown(event, node)}
      style={{ cursor: 'grab', touchAction: 'none' }}
    >
      <rect
        width={width}
        height={height}
        rx="6"
        fill={style.fillColor}
        stroke={style.borderColor}
      />
      <rect
        width={width}
        height={headerHeight}
        rx="6"
        fill={style.headerFillColor}
        stroke={style.borderColor}
      />
      <line
        x1="0"
        y1={headerHeight}
        x2={width}
        y2={headerHeight}
        stroke={style.borderColor}
      />
      <text
        x="12"
        y={Math.min(24, headerHeight - 10)}
        fill={style.headerTextColor}
        fontSize="13"
        fontWeight="700"
      >
        {resolveNodeName(node)}
      </text>
      {columns.map((column, index) => (
        <g key={`${node.id}-${column.key}-${index}`}>
          <line
            x1="0"
            y1={headerHeight + index * rowHeight}
            x2={width}
            y2={headerHeight + index * rowHeight}
            stroke={style.gridColor}
          />
          <text
            x="12"
            y={headerHeight + index * rowHeight + Math.min(20, rowHeight - 6)}
            fill={style.textColor}
            fontSize="12"
          >
            {column.label}
          </text>
        </g>
      ))}
    </g>
  );
}

function resolveNodeName(node) {
  return String(node.name ?? node.label ?? node.id);
}

function resolveColumns(node) {
  const columns = node.columns ?? node.attributes ?? node.items ?? [];

  if (!Array.isArray(columns)) {
    return [];
  }

  return columns.slice(0, 12).map((column) => {
    if (typeof column === 'string') {
      return {
        key: column,
        label: column,
      };
    }

    const name = String(column?.name ?? column?.columnName ?? column?.id ?? '');
    const dataType = String(column?.dataType ?? column?.type ?? '').trim();
    const markers = resolveColumnMarkers(column);
    const typeSuffix = dataType ? ` ${dataType}` : '';
    const markerPrefix = markers ? `${markers} ` : '';

    return {
      key: String(column?.schemaId ?? column?.id ?? name),
      label: `${markerPrefix}${name}${typeSuffix}`,
    };
  }).filter((column) => column.label.trim().length > 0);
}

function resolveNodeHeight(node) {
  return Math.max(
    normalizePositiveNumber(node?.style?.height, 0),
    resolveHeaderHeight(node) + Math.max(1, resolveColumns(node).length) * resolveRowHeight(node),
  );
}

function resolveNodeWidth(node) {
  return normalizePositiveNumber(node?.style?.width, 220);
}

function resolveHeaderHeight(node) {
  const styleHeight = normalizePositiveNumber(node?.style?.height, 0);

  if (styleHeight > 0) {
    return Math.max(34, Math.min(48, styleHeight * 0.45));
  }

  return 36;
}

function resolveRowHeight(node) {
  const styleHeight = normalizePositiveNumber(node?.style?.height, 0);

  if (styleHeight > 0) {
    return Math.max(22, Math.min(34, styleHeight * 0.35));
  }

  return 26;
}

function resolveNodeStyle(node) {
  const style = node?.style && typeof node.style === 'object' ? node.style : {};
  const fillColor = normalizeColor(style.fillColor, '#ffffff');
  const borderColor = normalizeColor(style.borderColor, '#0f766e');

  // 기본 색 표만 어두운 화면에 맞는 색으로 그린다. 저장된 스타일은 바꾸지 않는다
  return themeRelationalStyle({
    fillColor,
    borderColor,
    headerFillColor: normalizeColor(style.headerFillColor, '#ccfbf1'),
    headerTextColor: normalizeColor(style.headerTextColor, '#134e4a'),
    textColor: normalizeColor(style.textColor, '#334155'),
    gridColor: normalizeColor(style.gridColor, '#d1d5db'),
  });
}

function resolveColumnMarkers(column) {
  const markers = [];

  if (column?.primaryKey === true) {
    markers.push('PK');
  }

  if (column?.foreignKey === true) {
    markers.push('FK');
  }

  return markers.join('/');
}

function resolveEdgeLabel(edge) {
  const label = edge?.label;

  if (!label || typeof label !== 'object') {
    return '';
  }

  return String(label.middle ?? label.name ?? '').trim();
}

function resolveX(node) {
  return normalizeCoordinate(node?.x, 80);
}

function resolveY(node) {
  return normalizeCoordinate(node?.y, 80);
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
  if (typeof value !== 'string' || value.trim().length === 0) {
    return fallback;
  }

  return value;
}

function resolveViewport(viewport) {
  return {
    x: normalizeCoordinate(viewport?.x, INITIAL_VIEW_BOX.x),
    y: normalizeCoordinate(viewport?.y, INITIAL_VIEW_BOX.y),
    width: normalizePositiveNumber(viewport?.width, INITIAL_VIEW_BOX.width),
    height: normalizePositiveNumber(viewport?.height, INITIAL_VIEW_BOX.height),
  };
}

function clamp(value, min, max) {
  return Math.min(
    Math.max(value, min),
    max,
  );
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
    previous.onMoveNode === next.onMoveNode &&
    previous.onNodeMoveCommit === next.onNodeMoveCommit &&
    previous.onViewportCommit === next.onViewportCommit
  );
}
