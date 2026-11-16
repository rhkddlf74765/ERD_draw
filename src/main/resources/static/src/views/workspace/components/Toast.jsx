export function Toast({ toast, onClose }) {
  if (!toast) {
    return null;
  }

  return (
    <div className={`toast workspace-toast--${toast.variant ?? 'info'}`} role="status">
      <span>{toast.message}</span>
      <button type="button" onClick={onClose} aria-label="close toast">X</button>
    </div>
  );
}
