'use client';

import { createContext, useContext, useEffect, useState, ReactNode, useCallback } from 'react';
import { api, type AuthResult, type Profile } from '@/lib/api';

export type User = Profile;

interface AuthContextType {
  user: User | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string, displayName: string) => Promise<AuthResult['status']>;
  logout: () => void;
  completeSocialSignIn: () => Promise<void>;
  updateScoreSharing: (shared: boolean) => Promise<void>;
  updateShareName: (name: string) => Promise<void>;
  updateShareResume: (share: boolean) => Promise<void>;
  // Re-reads the signed-in user, e.g. after spending or earning an upload.
  refreshUser: () => Promise<void>;
  // Applies credit state returned by an action without another round trip.
  applyCredits: (resumeCredits: number, reportsToNextCredit: number) => void;
  isAuthenticated: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  const refreshUser = useCallback(async () => {
    try {
      setUser(await api.me());
    } catch {
      // Leave whatever we had; a failed refresh shouldn't sign anyone out.
    }
  }, []);

  useEffect(() => {
    api.restoreSession()
      .then((mayBeSignedIn) => (mayBeSignedIn ? api.me() : null))
      .then(setUser)
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const adopt = (data: AuthResult) => {
    setUser({ userId: data.userId, email: data.email, displayName: data.displayName });
    refreshUser();
  };

  const login = async (email: string, password: string) => {
    adopt(await api.login(email, password));
  };

  const register = async (email: string, password: string, displayName: string) => {
    const data = await api.register(email, password, displayName);
    if (data.status !== 'CHECK_EMAIL') adopt(data);
    return data.status;
  };

  const logout = () => {
    api.logout();
    setUser(null);
  };

  const completeSocialSignIn = useCallback(async () => {
    setUser(await api.me());
  }, []);

  const updateScoreSharing = async (shared: boolean) => {
    const data = await api.updateProfile({ profileVisibility: shared ? 'PUBLIC' : 'PRIVATE' });
    setUser((current) => current ? { ...current, profileVisibility: data.profileVisibility, shareResume: data.shareResume } : current);
  };

  const updateShareName = async (name: string) => {
    const data = await api.updateProfile({ shareName: name });
    setUser((current) => current ? { ...current, shareName: data.shareName } : current);
  };

  const updateShareResume = async (share: boolean) => {
    const data = await api.updateProfile({ shareResume: share });
    setUser((current) => current ? { ...current, shareResume: data.shareResume, profileVisibility: data.profileVisibility } : current);
  };

  const applyCredits = useCallback((resumeCredits: number, reportsToNextCredit: number) => {
    setUser((current) => current ? { ...current, resumeCredits, reportsToNextCredit } : current);
  }, []);

  const value: AuthContextType = {
    user,
    loading,
    login,
    register,
    logout,
    completeSocialSignIn,
    updateScoreSharing,
    updateShareName,
    updateShareResume,
    refreshUser,
    applyCredits,
    isAuthenticated: !!user,
  };

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
