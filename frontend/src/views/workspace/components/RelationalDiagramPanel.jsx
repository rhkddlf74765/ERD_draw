import { memo } from 'react';
import { RelationalDiagramCanvas } from './RelationalDiagramCanvas.jsx';

export const RelationalDiagramPanel = memo(function RelationalDiagramPanel({
  diagram,
  valid = false,
  loading = false,
  saving = false,
  hasGenerated = false,
  onGenerate,
  onArrange,
  onPersist,
  onMoveNode,
  onNodeMoveCommit,
  onViewportCommit,
}) {
  return (
    <div className="repo-col repo-primary card-surface">
      <div className="section-topline">
        <div>
          <div className="section-title">Relational Model</div>
          <div className="section-meta">{resolveStatus(valid, hasGenerated, loading)}</div>
        </div>
        <div className="section-actions">
          <button className="toolbar-btn section-action-btn" type="button" disabled={loading} onClick={onGenerate}>
            {loading ? 'Generating' : 'Generate'}
          </button>
          <button className="toolbar-btn section-action-btn" type="button" disabled={!hasGenerated} onClick={onArrange}>Arrange</button>
          <button className="toolbar-btn section-action-btn" type="button" disabled={!hasGenerated || saving} onClick={onPersist}>
            {saving ? 'Saving' : 'Save'}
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

function resolveStatus(valid, hasGenerated, loading) {
  if (loading) {
    return 'Generating';
  }

  if (!hasGenerated) {
    return 'Not requested';
  }

  return valid ? 'Ready' : 'Empty';
}

function arePropsEquivalent(previous, next) {
  return (
    previous.diagram === next.diagram &&
    previous.valid === next.valid &&
    previous.loading === next.loading &&
    previous.saving === next.saving &&
    previous.hasGenerated === next.hasGenerated &&
    previous.onGenerate === next.onGenerate &&
    previous.onArrange === next.onArrange &&
    previous.onPersist === next.onPersist &&
    previous.onMoveNode === next.onMoveNode &&
    previous.onNodeMoveCommit === next.onNodeMoveCommit &&
    previous.onViewportCommit === next.onViewportCommit
  );
}
