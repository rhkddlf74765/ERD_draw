import { useCallback, useEffect, useState } from 'react';
import { fetchSqlDialects } from '../../../services/sqlDialectApi.js';
import { updateWorkspace } from '../../../services/workspaceApi.js';

export function useWorkspaceSettings({
  workspaceId,
  initialDialect = 'MYSQL',
  onError,
} = {}) {
  const [sqlDialect, setSqlDialect] = useState(String(initialDialect || 'MYSQL'));
  const [dialects, setDialects] = useState([]);
  const [open, setOpen] = useState(false);
  const [loadingDialects, setLoadingDialects] = useState(false);
  const [dialectsLoadAttempted, setDialectsLoadAttempted] = useState(false);
  const [savingDialect, setSavingDialect] = useState(false);

  useEffect(() => {
    setSqlDialect(String(initialDialect || 'MYSQL'));
  }, [initialDialect]);

  useEffect(() => {
    if (!open || dialects.length > 0 || dialectsLoadAttempted) {
      return;
    }

    let active = true;

    async function loadDialects() {
      setLoadingDialects(true);

      try {
        const supportedDialects = await fetchSqlDialects();

        if (active) {
          setDialects(resolveDialectOptions(supportedDialects, sqlDialect));
        }
      } catch (error) {
        if (active) {
          setDialects(resolveDialectOptions([], sqlDialect));
          onError?.(error);
        }
      } finally {
        if (active) {
          setDialectsLoadAttempted(true);
          setLoadingDialects(false);
        }
      }
    }

    loadDialects();

    return () => {
      active = false;
    };
  }, [dialects.length, dialectsLoadAttempted, onError, open, sqlDialect]);

  const toggle = useCallback(() => {
    setOpen((current) => !current);
  }, []);

  const close = useCallback(() => {
    setOpen(false);
  }, []);

  const changeDialect = useCallback(async (nextDialect) => {
    const requestedDialect = String(nextDialect || 'MYSQL');

    if (requestedDialect === sqlDialect) {
      return;
    }

    setSavingDialect(true);

    try {
      const updatedWorkspace = await updateWorkspace(workspaceId, {
        sqlDialect: requestedDialect,
      });

      setSqlDialect(String(updatedWorkspace.sqlDialect || requestedDialect));
    } catch (error) {
      onError?.(error);
    } finally {
      setSavingDialect(false);
    }
  }, [onError, sqlDialect, workspaceId]);

  return {
    sqlDialect,
    dialects,
    open,
    loadingDialects,
    savingDialect,
    toggle,
    close,
    changeDialect,
  };
}

function resolveDialectOptions(
  supportedDialects,
  currentDialect,
) {
  const normalizedDialects = Array.isArray(supportedDialects)
    ? supportedDialects
      .filter((dialect) => dialect != null)
      .map((dialect) => String(dialect))
      .filter((dialect) => dialect.trim().length > 0)
    : [];

  if (normalizedDialects.length > 0) {
    return normalizedDialects;
  }

  return [String(currentDialect || 'MYSQL')];
}
