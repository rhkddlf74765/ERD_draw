import { useCallback, useMemo, useState } from 'react';
import {
  generateRelationalDiagram,
  moveRelationalDiagramNode,
  saveRelationalCanvasViewport,
} from '../../../services/relationalDiagramApi.js';
import { createEmptyRelationalDiagram, validateRelationalDiagram } from '../../../domains/relational/relationalDiagram.js';
import { updateRelationalNodePosition } from '../../../domains/relational/relationalLayout.js';

const DEFAULT_RELATIONAL_DIAGRAM_API = {
  generate: generateRelationalDiagram,
  moveNode: moveRelationalDiagramNode,
  saveCanvasViewport: saveRelationalCanvasViewport,
};

export function useRelationalDiagram({
  workspaceId,
  relationalDiagramApi = DEFAULT_RELATIONAL_DIAGRAM_API,
  onError,
} = {}) {
  const [diagram, setDiagram] = useState(createEmptyRelationalDiagram);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [lastError, setLastError] = useState(null);
  const [hasGenerated, setHasGenerated] = useState(false);

  const isValid = useMemo(() => validateRelationalDiagram(diagram), [diagram]);

  const generate = useCallback(async () => {
    assertWorkspaceSelected(workspaceId);
    setLoading(true);

    try {
      const response = await relationalDiagramApi.generate(workspaceId);
      setDiagram(response);
      setHasGenerated(true);
      setLastError(null);
      return response;
    } catch (error) {
      setLastError(error);
      onError?.(error);
      throw error;
    } finally {
      setLoading(false);
    }
  }, [onError, relationalDiagramApi, workspaceId]);

  const moveNode = useCallback((nodeId, x, y) => {
    setDiagram((current) => updateRelationalNodePosition(current, nodeId, x, y));
  }, []);

  const commitNodePosition = useCallback(async (nodeId, x, y) => {
    assertWorkspaceSelected(workspaceId);
    setSaving(true);

    try {
      const response = await relationalDiagramApi.moveNode(workspaceId, nodeId, { x, y });
      setLastError(null);
      return response;
    } catch (error) {
      setLastError(error);
      onError?.(error);
      throw error;
    } finally {
      setSaving(false);
    }
  }, [onError, relationalDiagramApi, workspaceId]);

  const commitViewport = useCallback(async (viewport) => {
    assertWorkspaceSelected(workspaceId);
    setSaving(true);

    try {
      const response = await relationalDiagramApi.saveCanvasViewport(workspaceId, viewport);
      setLastError(null);
      return response;
    } catch (error) {
      setLastError(error);
      return null;
    } finally {
      setSaving(false);
    }
  }, [onError, relationalDiagramApi, workspaceId]);

  return {
    diagram,
    loading,
    saving,
    isValid,
    hasGenerated,
    lastError,
    generate,
    moveNode,
    commitNodePosition,
    commitViewport,
  };
}

function assertWorkspaceSelected(workspaceId) {
  if (workspaceId == null || String(workspaceId).trim().length === 0) {
    throw new Error('workspaceId is required');
  }
}
