import { useCallback, useEffect, useState } from 'react';
import { fetchSqlDialects } from '../../../services/sqlDialectApi.js';
import { updateWorkspace } from '../../../services/workspaceApi.js';

export function useWorkspaceSettings({
  workspaceId,
  initialDialect = '',
  onError,
} = {}) {
  const [sqlDialect, setSqlDialect] = useState(String(initialDialect || ''));
  const [dialects, setDialects] = useState([]);
  const [open, setOpen] = useState(false);
  const [loadingDialects, setLoadingDialects] = useState(false);
  const [dialectsLoadAttempted, setDialectsLoadAttempted] = useState(false);
  const [savingDialect, setSavingDialect] = useState(false);

  useEffect(() => {
    setSqlDialect(String(initialDialect || ''));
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
          setDialects(resolveDialectOptions(supportedDialects));
        }
      } catch (error) {
        if (active) {
          setDialects([]);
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
  }, [dialects.length, dialectsLoadAttempted, onError, open]);

  const toggle = useCallback(() => {
    setOpen((current) => !current);
  }, []);

  const close = useCallback(() => {
    setOpen(false);
  }, []);

  const changeDialect = useCallback(async (nextDialect) => {
    const requestedDialect = String(nextDialect || '');

    if (!requestedDialect || requestedDialect === sqlDialect) {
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

/**
 * 서버가 준 방언 목록을 정리한다. 고를 수 있는 방언의 기준은 서버 하나이므로 화면에서 값을 더하지 않는다.
 */
function resolveDialectOptions(supportedDialects) {
  return Array.isArray(supportedDialects)
    ? supportedDialects
      .filter((dialect) => dialect != null)
      .map((dialect) => String(dialect))
      .filter((dialect) => dialect.trim().length > 0)
    : [];
}
