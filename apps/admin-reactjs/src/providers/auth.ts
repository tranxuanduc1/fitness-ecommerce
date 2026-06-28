import type { AuthProvider } from "@refinedev/core";
import { adminAuth, clearSession, getSessionUser } from "./admin-api";

export const authProvider: AuthProvider = {
  login: async ({ email, password }) => {
    if (!email || !password) {
      return {
        success: false,
        error: {
          name: "LoginError",
          message: "Email and password are required",
        },
      };
    }

    try {
      await adminAuth.login(String(email), String(password));
      return {
        success: true,
        redirectTo: "/",
      };
    } catch (error) {
      return {
        success: false,
        error: {
          name: "LoginError",
          message: error instanceof Error ? error.message : "Invalid credentials",
        },
      };
    }
  },
  logout: async () => {
    await adminAuth.logout();
    return {
      success: true,
      redirectTo: "/login",
    };
  },
  check: async () => {
    if (getSessionUser()) {
      return {
        authenticated: true,
      };
    }

    return {
      authenticated: false,
      redirectTo: "/login",
    };
  },
  getPermissions: async () => null,
  getIdentity: async () => {
    const user = getSessionUser();
    if (user) {
      return user;
    }
    return null;
  },
  onError: async (error) => {
    if ((error as { statusCode?: number } | undefined)?.statusCode === 401) {
      clearSession();
      return { error, logout: true, redirectTo: "/login" };
    }
    console.error(error);
    return { error };
  },
};
