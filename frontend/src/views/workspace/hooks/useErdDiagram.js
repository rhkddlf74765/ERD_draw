import { useCallback, useMemo, useState } from 'react';
import {
  saveErdDiagram,
  updateErdNodePosition,
  saveErdCanvasViewport,
} from '../../../services/erdDiagramApi.js';
import { calculateAutoLayout, updateNodePosition } from '../../../domains/erd/erdLayout.js';
import { validateDiagram } from '../../../domains/erd/erdDiagram.js';

const DEFAULT_ERD_DIAGRAM_API = {
  save: saveErdDiagram,
  updateNodePosition: updateErdNodePosition,
  saveCanvasViewport: saveErdCanvasViewport,
};

export function useErdDiagram({
  workspaceId,
  erdData,
  onDiagramChange,
  erdDiagramApi = DEFAULT_ERD_DIAGRAM_API,
  layoutOptions,
  onError,
} = {}) {
  const [saving, setSaving] = useState(false);
  const [lastError, setLastError] = useState(null);

  const isValid = useMemo(() => validateDiagram(erdData), [erdData]);

  const moveNode = useCallback((nodeId, x, y) => {
    const nextDiagram = updateNodePosition(erdData, nodeId, x, y);

    if (nextDiagram !== erdData) {
      onDiagramChange?.(nextDiagram);
    }

    return nextDiagram;
  }, [erdData, onDiagramChange]);

  const arrange = useCallback(() => {
    const nextDiagram = calculateAutoLayout(erdData, layoutOptions);

    if (nextDiagram !== erdData) {
      onDiagramChange?.(nextDiagram);
    }

    return nextDiagram;
  }, [erdData, layoutOptions, onDiagramChange]);

  const persist = useCallback(async (diagram = erdData) => {
    assertWorkspaceSelected(workspaceId);
    setSaving(true);

    try {
      const response = await erdDiagramApi.save(workspaceId, diagram);
      setLastError(null);
      return response;
    } catch (error) {
      setLastError(error);
      onError?.(error);
      throw error;
    } finally {
      setSaving(false);
    }
  }, [erdData, erdDiagramApi, onError, workspaceId]);

  const commitNodePosition = useCallback(async (nodeId, x, y) => {
    assertWorkspaceSelected(workspaceId);
    setSaving(true);

    try {
      const response = await erdDiagramApi.updateNodePosition(workspaceId, nodeId, { x, y });
      setLastError(null);
      return response;
    } catch (error) {
      setLastError(error);
      onError?.(error);
      throw error;
    } finally {
      setSaving(false);
    }
  }, [erdDiagramApi, onError, workspaceId]);

  const commitViewport = useCallback(async (viewport) => {
    assertWorkspaceSelected(workspaceId);
    setSaving(true);

    try {
      const response = await erdDiagramApi.saveCanvasViewport(workspaceId, viewport);
      setLastError(null);
      return response;
    } catch (error) {
      setLastError(error);
      return null;
    } finally {
      setSaving(false);
    }
  }, [erdDiagramApi, onError, workspaceId]);

  return {
    erdData,
    isValid,
    saving,
    lastError,
    moveNode,
    commitNodePosition,
    commitViewport,
    arrange,
    persist,
  };
}

function assertWorkspaceSelected(workspaceId) {
  if (workspaceId == null || String(workspaceId).trim().length === 0) {
    throw new Error('workspaceId is required');
  }
}
