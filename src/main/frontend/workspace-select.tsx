import React from 'react';
import ReactDOM from 'react-dom/client';
import { WorkspaceSelectApp } from './react/workspace-select/WorkspaceSelectApp';
import './react/workspace-select/workspace-select.css';

const root = document.getElementById('workspace-select-app-root');

if (!root) {
  throw new Error('workspace-select-app-root element is missing.');
}

ReactDOM.createRoot(root).render(
  <React.StrictMode>
    <WorkspaceSelectApp />
  </React.StrictMode>,
);
