# ERD Editor Frontend

## Entry Points
- `templates/landing.html` -> `/dist/assets/landing.js`
- `templates/signup.html` -> `/dist/assets/signup.js`
- `templates/workspace-select.html` -> `/dist/assets/workspaceSelect.js`
- `templates/index.html` -> `/dist/assets/workspace.js`

## Runtime JS Structure
- `frontend/src/services/authApi.js`: session, signup, logout
- `frontend/src/services/workspaceApi.js`: workspace fetch/create/update/delete, editor state
- `frontend/src/services/lineApi.js`: line command requests
- `frontend/src/services/erdDiagramApi.js`: ERD diagram persistence
- `frontend/src/services/adapters`: backend DTO normalization
- `frontend/src/views/workspace`: React workspace view, hooks, and components
- `static/dist/assets`: Vite build output (from `frontend/`) loaded by Thymeleaf templates. Not committed to git; the Docker image builds it.

## Build
- Run `npm install` under `frontend` when dependencies change.
- Run `npm run build` under `frontend` before running Spring Boot locally (output goes to `src/main/resources/static/dist`). Without it the pages load no JS.

## Current API Surface
- `POST /api/workspaces/{workspaceId}/lines`
- `DELETE /api/workspaces/{workspaceId}/lines`
- `GET /api/workspaces`
- `POST /api/workspaces`
- `PUT /api/workspaces/{workspaceId}`
- `GET /api/workspaces/{workspaceId}/editor-state`
- `DELETE /api/workspaces/{workspaceId}`
- `PUT /api/workspaces/{workspaceId}/diagrams/erd`
- `POST /api/workspaces/{workspaceId}/diagrams/relational`
- `PUT /api/workspaces/{workspaceId}/diagrams/relational`
- `POST /api/workspaces/{workspaceId}/sql`
