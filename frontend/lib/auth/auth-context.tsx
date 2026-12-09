"use client";

import { createContext, useCallback, useContext, useEffect, useState } from "react";
import type {
  AuthUser,
  ForgotPasswordPayload,
  LoginPayload,
  RegisterPayload,
  ResetPasswordPayload,
  UserProfile,
  UpdateProfilePayload,
} from "@/lib/auth/types";

interface AuthContextValue {
  user: UserProfile | null;
  isLoading: boolean;
  login: (payload: LoginPayload) => Promise<AuthUser>;
  register: (payload: RegisterPayload) => Promise<void>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
  forgotPassword: (payload: ForgotPasswordPayload) => Promise<void>;
  resetPassword: (payload: ResetPasswordPayload) => Promise<void>;
  updateProfile: (payload: UpdateProfilePayload) => Promise<UserProfile>;
  changePassword: (oldPassword: string, newPassword: string) => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

async function readError(res: Response, fallback: string): Promise<string> {
  const data = await res.json().catch(() => null);
  return data?.message ?? fallback;
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  const refreshUser = useCallback(async () => {
    const res = await fetch("/api/auth/me");
    if (!res.ok) throw new Error(await readError(res, "Unable to load your account"));
    const data = await res.json();
    setUser(data.user ?? null);
  }, []);

  useEffect(() => {
    async function loadInitialUser() {
      try { await refreshUser(); }
      catch { setUser(null); }
      finally { setIsLoading(false); }
    }
    void loadInitialUser();
  }, [refreshUser]);

  const login = useCallback(async (payload: LoginPayload) => {
    const res = await fetch("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) {
      throw new Error(await readError(res, "Login failed"));
    }
    const data = await res.json();
    await refreshUser();
    return data.user as AuthUser;
  }, [refreshUser]);

  const register = useCallback(async (payload: RegisterPayload) => {
    const res = await fetch("/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) {
      throw new Error(await readError(res, "Registration failed"));
    }
  }, []);

  const logout = useCallback(async () => {
    await fetch("/api/auth/logout", { method: "POST" });
    setUser(null);
  }, []);

  const forgotPassword = useCallback(async (payload: ForgotPasswordPayload) => {
    const res = await fetch("/api/auth/forgot-password", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) throw new Error(await readError(res, "Unable to request a reset link"));
  }, []);

  const updateProfile = useCallback(async (payload: UpdateProfilePayload) => {
    const res = await fetch("/api/auth/me", {
      method: "PATCH", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload),
    });
    if (!res.ok) throw new Error(await readError(res, "Unable to save your profile"));
    const data = await res.json() as { user: UserProfile };
    setUser(data.user);
    return data.user;
  }, []);

  const changePassword = useCallback(async (oldPassword: string, newPassword: string) => {
    const res = await fetch("/api/auth/change-password", {
      method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ oldPassword, newPassword }),
    });
    if (!res.ok) throw new Error(await readError(res, "Unable to change your password"));
    setUser(null);
  }, []);

  const resetPassword = useCallback(async (payload: ResetPasswordPayload) => {
    const res = await fetch("/api/auth/reset-password", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) {
      throw new Error(await readError(res, "Password reset failed"));
    }
  }, []);

  return (
    <AuthContext.Provider
      value={{ user, isLoading, login, register, logout, refreshUser, forgotPassword, resetPassword, updateProfile, changePassword }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return ctx;
}
