import { describe, expect, it } from 'vitest';
import {
  changeDialect,
  createWorkspace,
  loadDetails,
  resolveDialectChoices,
  toggleSelect,
  updateSettings,
} from '../workspace.js';

describe('workspace domain', () => {
  it('creates an unloaded workspace when only metadata is provided', () => {
    const workspace = createWorkspace({
      id: 'workspace-1',
      name: '  Project A  ',
      selected: true,
      sqlDialect: 'postgresql',
    });

    expect(workspace).toEqual({
      id: 'workspace-1',
      name: 'Project A',
      selected: true,
      sqlDialect: 'POSTGRESQL',
      isLoaded: false,
      settings: {},
      editorState: null,
      erdState: null,
    });
  });

  it('creates a loaded workspace when details are included', () => {
    const lines = [
      { id: 'line-1', sortKey: 10, text: 'entity User' },
      { id: 'line-2', sortKey: 20, text: 'entity Order' },
    ];
    const lineMappings = [
      { lineId: 'line-1', elementId: 'node-1' },
    ];
    const nodes = [
      { id: 'node-1', label: 'User' },
    ];
    const edges = [
      { id: 'edge-1', from: 'node-1', to: 'node-2' },
    ];

    const workspace = createWorkspace({
      id: 'workspace-1',
      name: '',
      lines,
      lineMappings,
      nodes,
      edges,
    });

    expect(workspace.id).toBe('workspace-1');
    expect(workspace.name).toBe('Untitled Workspace');
    expect(workspace.isLoaded).toBe(true);
    expect(workspace.editorState).toEqual({
      lines,
      lineMappings,
    });
    expect(workspace.editorState.lines).toBe(lines);
    expect(workspace.editorState.lineMappings).toBe(lineMappings);
    expect(workspace.erdState).toEqual({
      nodes,
      edges,
    });
    expect(workspace.erdState.nodes).toBe(nodes);
    expect(workspace.erdState.edges).toBe(edges);
  });

  it('uses the fast path for already normalized workspace objects', () => {
    const editorState = {
      lines: [{ id: 'line-1', sortKey: 10, text: 'entity User' }],
      lineMappings: [],
    };
    const erdState = {
      nodes: [{ id: 'node-1', label: 'User' }],
      edges: [],
    };
    const settings = {
      showGrid: true,
    };
    const normalized = {
      id: 'workspace-1',
      name: 'Workspace',
      selected: true,
      sqlDialect: 'MYSQL',
      isLoaded: true,
      settings,
      editorState,
      erdState,
    };

    const result = createWorkspace(normalized);

    expect(result).not.toBe(normalized);
    expect(result).toEqual(normalized);
    expect(result.settings).toBe(settings);
    expect(result.editorState).toBe(editorState);
    expect(result.erdState).toBe(erdState);
  });

  it('loads details into an unloaded workspace shell', () => {
    const shell = createWorkspace({
      id: 'workspace-1',
      name: 'Workspace',
    });
    const lines = [
      { id: 'line-1', sortKey: 10, text: 'entity User' },
    ];
    const nodes = [
      { id: 'node-1', label: 'User' },
    ];
    const edges = [];

    const result = loadDetails(shell, {
      lines,
      nodes,
      edges,
    });

    expect(result).not.toBe(shell);
    expect(result.id).toBe(shell.id);
    expect(result.name).toBe(shell.name);
    expect(result.selected).toBe(shell.selected);
    expect(result.sqlDialect).toBe(shell.sqlDialect);
    expect(result.isLoaded).toBe(true);
    expect(result.editorState).toEqual({
      lines,
      lineMappings: [],
    });
    expect(result.editorState.lines).toBe(lines);
    expect(result.erdState).toEqual({
      nodes,
      edges,
    });
    expect(result.erdState.nodes).toBe(nodes);
    expect(result.erdState.edges).toBe(edges);
  });

  it('changes selected state while preserving heavy state references', () => {
    const editorState = {
      lines: [{ id: 'line-1', sortKey: 10, text: 'entity User' }],
      lineMappings: [],
    };
    const erdState = {
      nodes: [{ id: 'node-1', label: 'User' }],
      edges: [],
    };
    const workspace = createWorkspace({
      id: 'workspace-1',
      name: 'Workspace',
      selected: false,
      isLoaded: true,
      settings: {},
      editorState,
      erdState,
    });

    const result = toggleSelect(workspace, true);

    expect(result).not.toBe(workspace);
    expect(result.selected).toBe(true);
    expect(result.editorState).toBe(workspace.editorState);
    expect(result.erdState).toBe(workspace.erdState);
  });

  it('returns the original workspace reference when selected state is unchanged', () => {
    const workspace = createWorkspace({
      id: 'workspace-1',
      name: 'Workspace',
      selected: true,
      isLoaded: true,
      settings: {},
      editorState: { lines: [], lineMappings: [] },
      erdState: { nodes: [], edges: [] },
    });

    expect(toggleSelect(workspace, true)).toBe(workspace);
  });

  it('changes SQL dialect while preserving heavy state references', () => {
    const editorState = {
      lines: [{ id: 'line-1', sortKey: 10, text: 'entity User' }],
      lineMappings: [],
    };
    const erdState = {
      nodes: [{ id: 'node-1', label: 'User' }],
      edges: [],
    };
    const workspace = createWorkspace({
      id: 'workspace-1',
      name: 'Workspace',
      sqlDialect: 'mysql',
      isLoaded: true,
      settings: {},
      editorState,
      erdState,
    });

    const result = changeDialect(workspace, 'postgresql');

    expect(result).not.toBe(workspace);
    expect(result.sqlDialect).toBe('POSTGRESQL');
    expect(result.editorState).toBe(workspace.editorState);
    expect(result.erdState).toBe(workspace.erdState);
  });

  it('returns the original workspace reference when SQL dialect is unchanged', () => {
    const workspace = createWorkspace({
      id: 'workspace-1',
      name: 'Workspace',
      sqlDialect: 'MYSQL',
      isLoaded: true,
      settings: {},
      editorState: { lines: [], lineMappings: [] },
      erdState: { nodes: [], edges: [] },
    });

    expect(changeDialect(workspace, 'mysql')).toBe(workspace);
  });

  it('partially patches settings while preserving heavy state references', () => {
    const editorState = {
      lines: [{ id: 'line-1', sortKey: 10, text: 'entity User' }],
      lineMappings: [],
    };
    const erdState = {
      nodes: [{ id: 'node-1', label: 'User' }],
      edges: [],
    };
    const workspace = createWorkspace({
      id: 'workspace-1',
      name: 'Workspace',
      isLoaded: true,
      settings: {
        showGrid: true,
        snapToGrid: false,
      },
      editorState,
      erdState,
    });

    const result = updateSettings(workspace, {
      snapToGrid: true,
    });

    expect(result).not.toBe(workspace);
    expect(result.settings).toEqual({
      showGrid: true,
      snapToGrid: true,
    });
    expect(result.settings).not.toBe(workspace.settings);
    expect(result.editorState).toBe(workspace.editorState);
    expect(result.erdState).toBe(workspace.erdState);
  });
});

describe('dialect choices', () => {
  it('offers only the dialects the server supports', () => {
    const choices = resolveDialectChoices(['POSTGRESQL'], 'POSTGRESQL');

    expect(choices).toEqual([{ value: 'POSTGRESQL', label: 'POSTGRESQL', disabled: false }]);
  });

  it('shows a stored dialect the server does not support as a disabled choice', () => {
    const choices = resolveDialectChoices(['POSTGRESQL'], 'MYSQL');

    expect(choices).toEqual([
      { value: 'MYSQL', label: 'MYSQL (not supported)', disabled: true },
      { value: 'POSTGRESQL', label: 'POSTGRESQL', disabled: false },
    ]);
  });

  it('does not invent a dialect when the workspace has none', () => {
    const choices = resolveDialectChoices(['POSTGRESQL'], '');

    expect(choices.map((choice) => choice.value)).toEqual(['POSTGRESQL']);
  });
});
