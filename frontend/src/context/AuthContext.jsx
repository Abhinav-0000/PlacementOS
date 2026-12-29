import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { configureAuthInterceptors } from '@/api/axiosClient';
import { fetchCurrentUser, loginUser, registerUser } from '@/api/authApi';
import { AuthContext } from './contexts';

const TOKEN_STORAGE_KEY = 'placementos_access_token';

/**
 * Storage helper for persistent login across page refreshes in Phase 3.
 * Trade-off: localStorage survives refreshes without refresh-token cookies,
 * but is readable by JS if an XSS vulnerability ever existed. A future auth
 * hardening phase will move access tokens strictly to memory backed by
 * Secure, HttpOnly refresh cookies.
 */
function readStoredToken() {
  try {
    return window.localStorage.getItem(TOKEN_STORAGE_KEY) || null;
  } catch {
    return null;
  }
}

function writeStoredToken(token) {
  try {
    if (token) {
      window.localStorage.setItem(TOKEN_STORAGE_KEY, token);
    } else {
      window.localStorage.removeItem(TOKEN_STORAGE_KEY);
    }
  } catch {
    // Ignore storage quota/privacy mode failures
  }
}

export function AuthProvider({ children }) {
  const accessTokenRef = useRef(readStoredToken());
  const [user, setUser] = useState(null);
  const [isInitializing, setIsInitializing] = useState(() => Boolean(accessTokenRef.current));

  const persistSession = useCallback((accessToken, nextUser) => {
    accessTokenRef.current = accessToken;
    writeStoredToken(accessToken);
    setUser(nextUser);
  }, []);

  const logout = useCallback(() => {
    accessTokenRef.current = null;
    writeStoredToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    configureAuthInterceptors({
      getAccessToken: () => accessTokenRef.current,
      onUnauthorized: () => {
        // Automatically clear session on expired or invalid JWT
        logout();
      },
    });
  }, [logout]);

  useEffect(() => {
    let active = true;
    const token = accessTokenRef.current;

    if (!token) {
      setIsInitializing(false);
      return undefined;
    }

    fetchCurrentUser()
      .then((currentUser) => {
        if (active) {
          setUser(currentUser);
        }
      })
      .catch(() => {
        if (active) {
          logout();
        }
      })
      .finally(() => {
        if (active) {
          setIsInitializing(false);
        }
      });

    return () => {
      active = false;
    };
  }, [logout]);

  const login = useCallback(
    async (credentials) => {
      const authData = await loginUser(credentials);
      persistSession(authData.accessToken, authData.user);
      return authData.user;
    },
    [persistSession]
  );

  const register = useCallback(
    async (payload) => {
      const authData = await registerUser(payload);
      persistSession(authData.accessToken, authData.user);
      return authData.user;
    },
    [persistSession]
  );

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isInitializing,
      login,
      register,
      logout,
    }),
    [user, isInitializing, login, register, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
