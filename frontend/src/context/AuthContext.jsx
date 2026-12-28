import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { configureAuthInterceptors } from '@/api/axiosClient';
import { AuthContext } from './contexts';

/**
 * Phase 1 AuthContext scaffold.
 * - Access tokens are kept STRICTLY in memory via a ref (never localStorage).
 * - Refresh tokens will travel via Secure, HttpOnly cookies once Phase 2 backend APIs exist.
 */
export function AuthProvider({ children }) {
  const accessTokenRef = useRef(null);
  const [user, setUser] = useState(null);
  const [isInitializing] = useState(false);

  const setAccessToken = useCallback((token) => {
    accessTokenRef.current = token;
  }, []);

  const clearSession = useCallback(() => {
    accessTokenRef.current = null;
    setUser(null);
  }, []);

  useEffect(() => {
    configureAuthInterceptors({
      getAccessToken: () => accessTokenRef.current,
      // Wired to POST /api/v1/auth/refresh in Phase 2
      onRefresh: null,
    });
  }, []);

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isInitializing,
      setUser,
      setAccessToken,
      clearSession,
    }),
    [user, isInitializing, setAccessToken, clearSession]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
