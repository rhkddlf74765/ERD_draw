import { memo, useCallback, useRef } from 'react';
import { ErdDiagramCanvas } from './ErdDiagramCanvas.jsx';
import { downloadCurrentViewSvg } from './erdSvgExport.js';

export const ErdDiagramPanel = memo(function ErdDiagramPanel({
  diagram,
  valid = false,
  onMoveNode,
  onMoveNodeCommit,
  onViewportCommit,
}) {
  const svgRef = useRef(null);

  const handleExportCurrentView = useCallback(() => {
    downloadCurrentViewSvg(svgRef.current);
  }, []);

  return (
    <section className="diagram-section card-surface">
      <div className="section-topline">
        <div>
          <div className="section-title">ER-Diagram</div>
        </div>
        <div className="section-actions">
          <button
            className="toolbar-btn section-action-btn"
            type="button"
            disabled={!valid}
            onClick={handleExportCurrentView}
          >
            Export SVG
          </button>
        </div>
      </div>
      <div className="collapsible-content">
        <div className="diagram-root">
          <ErdDiagramCanvas
            svgRef={svgRef}
            diagram={diagram}
            onMoveNode={onMoveNode}
            onMoveNodeCommit={onMoveNodeCommit}
            onViewportCommit={onViewportCommit}
          />
        </div>
      </div>
    </section>
  );
}, arePropsEquivalent);

function arePropsEquivalent(previous, next) {
  return (
    previous.diagram === next.diagram &&
    previous.valid === next.valid &&
    previous.onMoveNode === next.onMoveNode &&
    previous.onMoveNodeCommit === next.onMoveNodeCommit &&
    previous.onViewportCommit === next.onViewportCommit
  );
}
