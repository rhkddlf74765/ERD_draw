import { useCallback, useRef, useState } from 'react';

export function useToast() {
  const [toast, setToast] = useState(null);
  const timerRef = useRef(null);

  const showToast = useCallback((message, variant = 'info') => {
    window.clearTimeout(timerRef.current);
    setToast({
      message: String(message ?? ''),
      variant,
    });

    timerRef.current = window.setTimeout(() => {
      setToast(null);
    }, 3200);
  }, []);

  const clearToast = useCallback(() => {
    window.clearTimeout(timerRef.current);
    setToast(null);
  }, []);

  return {
    toast,
    showToast,
    clearToast,
  };
}
