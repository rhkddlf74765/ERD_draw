export function SettingsMenu({
  open,
  sqlDialect,
  dialects = [],
  loading = false,
  saving = false,
  onDialectChange,
  onClose,
}) {
  if (!open) {
    return null;
  }

  return (
    <aside className="dropdown-menu settings-dropdown workspace-settings-popover">
      <div className="dropdown-header">SQL Settings</div>
      <label className="settings-field">
        <span>SQL Dialect</span>
        <select
          className="control-input"
          value={sqlDialect}
          disabled={loading || saving || dialects.length === 0}
          onChange={(event) => onDialectChange?.(event.target.value)}
        >
          {dialects.length === 0 ? (
            <option value={sqlDialect}>{loading ? 'Loading...' : sqlDialect}</option>
          ) : null}
          {dialects.map((dialect) => (
            <option key={dialect} value={dialect}>{dialect}</option>
          ))}
        </select>
      </label>
      <button
        className="toolbar-btn primary settings-save-btn"
        type="button"
        disabled={saving}
        onClick={onClose}
      >
        {saving ? 'Saving...' : 'Close'}
      </button>
    </aside>
  );
}
