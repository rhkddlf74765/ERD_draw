import { useCallback, useState } from 'react';
import { generateSql } from '../../../services/sqlApi.js';
import { createEmptySqlDocument } from '../../../domains/sql/sqlDocument.js';

const DEFAULT_SQL_API = {
  generate: generateSql,
};

export function useSqlGeneration({
  workspaceId,
  sqlApi = DEFAULT_SQL_API,
  onError,
} = {}) {
  const [document, setDocument] = useState(createEmptySqlDocument);
  const [loading, setLoading] = useState(false);
  const [lastError, setLastError] = useState(null);
  const [hasGenerated, setHasGenerated] = useState(false);

  const generate = useCallback(async () => {
    assertWorkspaceSelected(workspaceId);
    setLoading(true);

    try {
      const response = await sqlApi.generate(workspaceId);
      setDocument(response);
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
  }, [onError, sqlApi, workspaceId]);

  const copy = useCallback(async () => {
    if (!document.text || !navigator.clipboard) {
      return false;
    }

    await navigator.clipboard.writeText(document.text);
    return true;
  }, [document.text]);

  return {
    document,
    loading,
    lastError,
    hasGenerated,
    generate,
    copy,
  };
}

function assertWorkspaceSelected(workspaceId) {
  if (workspaceId == null || String(workspaceId).trim().length === 0) {
    throw new Error('workspaceId is required');
  }
}
