import React from 'react';
import ReactDOM from 'react-dom/client';
import { WorkspaceApp } from './react/workspace/WorkspaceApp';
import './react/workspace/workspace.css';

const root = document.getElementById('workspace-app-root');

if (!root) {
  throw new Error('workspace-app-root element is missing.');
}

ReactDOM.createRoot(root).render(
  <React.StrictMode>
    <WorkspaceApp />
  </React.StrictMode>,
);
