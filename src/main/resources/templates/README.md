# ERD Editor Frontend

## Entry Points
- `templates/index.html` -> `/js/features/workspace/bootstrap.js`
- `templates/signup.html` -> `/js/services/auth.js`

## Runtime JS Structure
- `js/services/auth.js`: session, signup, logout
- `js/services/api.js`: backend API calls
- `js/stores/projectStore.js`: workspace fetch/update/select helpers
- `js/renderers/diagramRenderer.js`: canvas-based diagram renderer
- `js/features/workspace/bootstrap.js`: workspace page bootstrap
- `js/features/workspace/editorSync.js`: line number and editor sync logic
- `js/features/workspace/repositoryView.js`: repository and diagram panel rendering helpers
- `js/features/workspace/dom.js`: DOM lookup helpers
- `js/features/workspace/constants.js`: workspace constants

## TypeScript Source
- `src/main/frontend` mirrors the frontend structure in TypeScript.
- `app.ts` is the TS entry point.

## Current API Surface
- `POST /api/workspaces/{workspaceId}/lines`
- `PATCH /api/workspaces/{workspaceId}/lines/{lineNumber}`
- `DELETE /api/workspaces/{workspaceId}/lines/{lineNumber}`
- `POST /api/workspaces/{workspaceId}/lines/{lineNumber}/insert`
- `DELETE /api/workspaces/{workspaceId}/lines/{lineNumber}/slot`
- `POST /api/workspaces/{workspaceId}/draw`
- `GET /api/workspaces`
- `POST /api/workspaces`
- `PUT /api/workspaces/{workspaceId}`
- `POST /api/workspaces/{workspaceId}/select`
- `DELETE /api/workspaces/{workspaceId}`
- `PUT /api/workspaces/{workspaceId}/diagrams/{diagramType}`
