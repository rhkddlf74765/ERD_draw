import { memo } from 'react';
import { RelationalDiagramCanvas } from './RelationalDiagramCanvas.jsx';

export const RelationalDiagramPanel = memo(function RelationalDiagramPanel({
  diagram,
  loading = false,
  onGenerate,
  onMoveNode,
  onNodeMoveCommit,
  onViewportCommit,
}) {
  return (
    <div className="repo-col repo-primary card-surface">
      <div className="section-topline">
        <div>
          <div className="section-title">Relational Model</div>
        </div>
        <div className="section-actions">
          <button className="toolbar-btn section-action-btn" type="button" disabled={loading} onClick={onGenerate}>
            {loading ? 'Generating' : 'Generate'}
          </button>
        </div>
      </div>
      <div className="collapsible-content">
        <div className="diagram-root relational-diagram-root">
          <RelationalDiagramCanvas
            diagram={diagram}
            onMoveNode={onMoveNode}
            onNodeMoveCommit={onNodeMoveCommit}
            onViewportCommit={onViewportCommit}
          />
        </div>
      </div>
    </div>
  );
}, arePropsEquivalent);

function arePropsEquivalent(previous, next) {
  return (
    previous.diagram === next.diagram &&
    previous.loading === next.loading &&
    previous.onGenerate === next.onGenerate &&
    previous.onMoveNode === next.onMoveNode &&
    previous.onNodeMoveCommit === next.onNodeMoveCommit &&
    previous.onViewportCommit === next.onViewportCommit
  );
}
