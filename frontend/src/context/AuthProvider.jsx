import { useCallback, useEffect, useMemo, useState } from 'react';
import { ensureCsrfCookie, fetchCurrentUser, logoutUser } from '../services/authService';
import { AuthContext } from './authContext';

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loadingAuth, setLoadingAuth] = useState(true);

  const refreshUser = useCallback(async () => {
    try {
      const response = await fetchCurrentUser();
      setUser(response?.data || null);
    } catch {
      setUser(null);
      ensureCsrfCookie().catch(() => {});
    } finally {
      setLoadingAuth(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    fetchCurrentUser()
      .then((response) => {
        if (active) setUser(response?.data || null);
      })
      .catch(() => {
        if (active) setUser(null);
        ensureCsrfCookie().catch(() => {});
      })
      .finally(() => {
        if (active) setLoadingAuth(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const logout = useCallback(async () => {
    try {
      await logoutUser();
    } catch {
      // Clear local auth state even if session already expired
    } finally {
      setUser(null);
    }
  }, []);

  const value = useMemo(
    () => ({
      user,
      role: user?.role || null,
      isAuthenticated: Boolean(user),
      loadingAuth,
      setUser,
      refreshUser,
      logout,
    }),
    [user, loadingAuth, refreshUser, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
