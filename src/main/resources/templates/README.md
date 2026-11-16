# ERD Editor Frontend

## Entry Points
- `templates/landing.html` -> `/dist/assets/landing.js`
- `templates/signup.html` -> `/dist/assets/signup.js`
- `templates/workspace-select.html` -> `/dist/assets/workspaceSelect.js`
- `templates/index.html` -> `/dist/assets/workspace.js`

## Runtime JS Structure
- `static/src/services/authApi.js`: session, signup, logout
- `static/src/services/workspaceApi.js`: workspace fetch/create/update/select/delete
- `static/src/services/lineApi.js`: line command requests
- `static/src/services/erdDiagramApi.js`: ERD diagram persistence
- `static/src/services/adapters`: backend DTO normalization
- `static/src/views/workspace`: React workspace view, hooks, and components
- `static/dist/assets`: Vite build output loaded by Thymeleaf templates

## Build
- Run `npm install` under `src/main/resources/static` when dependencies change.
- Run `npm run build` under `src/main/resources/static` before serving the Spring Boot templates.

## Current API Surface
- `POST /api/workspaces/{workspaceId}/lines`
- `DELETE /api/workspaces/{workspaceId}/lines`
- `GET /api/workspaces`
- `POST /api/workspaces`
- `PUT /api/workspaces/{workspaceId}`
- `POST /api/workspaces/{workspaceId}/select`
- `DELETE /api/workspaces/{workspaceId}`
- `PUT /api/workspaces/{workspaceId}/diagrams/erd`
- `POST /api/workspaces/{workspaceId}/diagrams/relational`
- `PUT /api/workspaces/{workspaceId}/diagrams/relational`
- `POST /api/workspaces/{workspaceId}/sql`
