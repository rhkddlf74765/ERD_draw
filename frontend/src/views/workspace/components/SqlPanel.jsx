export function SqlPanel({
  document,
  loading = false,
  hasGenerated = false,
  onGenerate,
  onCopy,
}) {
  const text = document?.text ?? '';

  return (
    <div className="repo-col repo-secondary card-surface">
      <div className="section-topline">
        <div>
          <div className="section-title">SQL</div>
          <div className="section-meta">{document?.dialect ?? 'MYSQL'}</div>
        </div>
        <div className="section-actions">
          <button className="toolbar-btn section-action-btn" type="button" disabled={loading} onClick={onGenerate}>
            {loading ? 'Generating' : 'Get SQL'}
          </button>
          <button className="toolbar-btn" type="button" disabled={!text} onClick={onCopy}>Copy</button>
        </div>
      </div>

      <div className="collapsible-content">
        <div className="repo-view">
          {hasGenerated && text ? (
            <pre className="sql-output">{text}</pre>
          ) : (
            <p className="repo-empty">No SQL has been generated yet.</p>
          )}
        </div>
      </div>
    </div>
  );
}
