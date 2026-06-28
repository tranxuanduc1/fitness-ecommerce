import type {
  BaseRecord,
  CreateResponse,
  CustomResponse,
  DataProvider,
  DeleteOneResponse,
  GetListResponse,
  GetOneResponse,
  UpdateResponse,
} from "@refinedev/core";
import { API_URL } from "./constants";

const SESSION_STORAGE_KEY = "admin-session";

type ApiEnvelope<T> =
  | {
      success: true;
      data: T;
      meta?: {
        timestamp?: string;
      };
    }
  | {
      success: false;
      error: {
        code: string;
        message: string;
        details?: Array<{ field?: string; message: string }>;
      };
      meta?: {
        timestamp?: string;
      };
    };

type CurrentUserResponse = {
  subjectType: "ADMIN" | "CUSTOMER";
  subjectId: string;
  email: string;
  fullName: string;
  status: string;
  authorities: string[];
};

type AuthTokenResponse = {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  subjectType: "ADMIN" | "CUSTOMER";
  subjectId: string;
  email: string;
  fullName: string;
  authorities: string[];
};

type SessionState = {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  user: {
    id: string;
    name: string;
    email: string;
    status?: string;
    authorities: string[];
  };
};

type ApiError = Error & {
  statusCode?: number;
  errors?: Record<string, string | string[]>;
};

const RESOURCE_PATHS: Record<string, string> = {
  "products-commercial": "products-commercial",
  skus: "skus",
  "inventory-snapshots": "inventory-snapshots",
  "virtual-stock-rules": "virtual-stock-rules",
  customers: "customers",
  "customer-addresses": "customer-addresses",
  carts: "carts",
  "checkout-sessions": "checkout-sessions",
  bookings: "bookings",
  leads: "leads",
  promotions: "promotions",
  coupons: "coupons",
  "coupon-usages": "coupon-usages",
  "promotion-targets": "promotion-targets",
  "admin-users": "admin-users",
  roles: "roles",
  permissions: "permissions",
  "audit-logs": "audit-logs",
};

let refreshPromise: Promise<SessionState | null> | null = null;

const isBrowser = () => typeof window !== "undefined";

const getSession = () => {
  if (!isBrowser()) return null;
  const raw = window.localStorage.getItem(SESSION_STORAGE_KEY);
  if (!raw) return null;

  try {
    return JSON.parse(raw) as SessionState;
  } catch {
    return null;
  }
};

const setSession = (session: SessionState) => {
  if (!isBrowser()) return;
  window.localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(session));
};

export const clearSession = () => {
  if (!isBrowser()) return;
  window.localStorage.removeItem(SESSION_STORAGE_KEY);
};

export const getAccessToken = () => getSession()?.accessToken ?? null;
export const getRefreshToken = () => getSession()?.refreshToken ?? null;
export const getSessionUser = () => getSession()?.user ?? null;

const normalizeUrl = (path: string) => {
  if (path.startsWith("http://") || path.startsWith("https://")) {
    return path;
  }
  return `${API_URL}${path.startsWith("/") ? path : `/${path}`}`;
};

const readJson = async <T,>(response: Response): Promise<T | undefined> => {
  const contentLength = response.headers.get("content-length");
  if (response.status === 204 || contentLength === "0") {
    return undefined;
  }

  const text = await response.text();
  if (!text) return undefined;

  return JSON.parse(text) as T;
};

const createHttpError = (
  message: string,
  statusCode: number,
  errors?: Record<string, string | string[]>,
): ApiError => {
  const error = new Error(message) as ApiError;
  error.statusCode = statusCode;
  if (errors) {
    error.errors = errors;
  }
  return error;
};

const mapErrorDetails = (
  details?: Array<{ field?: string; message: string }>,
) => {
  if (!details?.length) return undefined;

  return details.reduce<Record<string, string | string[]>>((acc, item) => {
    if (!item.field) return acc;
    const current = acc[item.field];
    if (!current) {
      acc[item.field] = item.message;
      return acc;
    }
    acc[item.field] = Array.isArray(current)
      ? [...current, item.message]
      : [current, item.message];
    return acc;
  }, {});
};

async function requestJson<T>(
  path: string,
  init: RequestInit = {},
  options: { retryOnUnauthorized?: boolean; skipAuth?: boolean } = {},
): Promise<T | undefined> {
  const url = normalizeUrl(path);
  const headers = new Headers(init.headers);
  headers.set("Accept", "application/json");

  if (!options.skipAuth) {
    const accessToken = getAccessToken();
    if (accessToken) {
      headers.set("Authorization", `Bearer ${accessToken}`);
    }
  }

  if (init.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  const response = await fetch(url, {
    ...init,
    headers,
  });

  const payload = (await readJson<ApiEnvelope<T>>(response)) ?? undefined;

  if (response.status === 401 && options.retryOnUnauthorized !== false) {
    const refreshed = await refreshSession();
    if (refreshed) {
      return requestJson<T>(path, init, {
        ...options,
        retryOnUnauthorized: false,
      });
    }

    throw createHttpError("Unauthorized", 401);
  }

  if (response.status === 204) {
    return undefined;
  }

  if (!payload) {
    if (!response.ok) {
      throw createHttpError(response.statusText || "Request failed", response.status);
    }
    return undefined;
  }

  if (!response.ok || !payload.success) {
    if (!payload.success) {
      throw createHttpError(
        payload.error.message,
        response.status,
        mapErrorDetails(payload.error.details),
      );
    }

    throw createHttpError(response.statusText || "Request failed", response.status);
  }

  return payload.data;
}

const refreshSession = async () => {
  if (!isBrowser()) return null;
  const refreshToken = getRefreshToken();
  if (!refreshToken) {
    clearSession();
    return null;
  }

  if (!refreshPromise) {
    refreshPromise = requestJson<AuthTokenResponse>(
      "/api/v1/auth/admin/refresh",
      {
        method: "POST",
        body: JSON.stringify({ refreshToken }),
      },
      {
        skipAuth: true,
        retryOnUnauthorized: false,
      },
    )
      .then((tokens) => {
        if (!tokens) {
          clearSession();
          return null;
        }

        const nextSession: SessionState = {
          accessToken: tokens.accessToken,
          refreshToken: tokens.refreshToken,
          tokenType: tokens.tokenType,
          user: {
            id: tokens.subjectId,
            name: tokens.fullName,
            email: tokens.email,
            authorities: tokens.authorities,
          },
        };
        setSession(nextSession);
        return nextSession;
      })
      .catch(() => {
        clearSession();
        return null;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }

  return refreshPromise;
};

const pathForResource = (resource: string) => {
  const mapped = RESOURCE_PATHS[resource];
  if (!mapped) {
    return resource;
  }
  return mapped;
};

const buildQuery = ({
  pagination,
  filters,
}: {
  pagination?: { current?: number; currentPage?: number; pageSize?: number };
  filters?: Array<{ field?: string; operator?: string; value?: unknown }>;
}) => {
  const params = new URLSearchParams();
  const page = pagination?.currentPage ?? pagination?.current ?? 1;
  const pageSize = pagination?.pageSize ?? 20;
  params.set("page", String(page));
  params.set("page_size", String(pageSize));

  for (const filter of filters ?? []) {
    if (!filter.field || filter.value === undefined || filter.value === null) {
      continue;
    }

    const value =
      Array.isArray(filter.value) && filter.operator === "in"
        ? filter.value.join(",")
        : String(filter.value);

    params.set(filter.field, value);
  }

  return params.toString();
};

const unwrapList = <T,>(payload: {
  items: T[];
  totalItems: number;
}): GetListResponse<T> => ({
  data: payload.items,
  total: payload.totalItems,
});

export const adminAuth = {
  async login(email: string, password: string) {
    const tokens = await requestJson<AuthTokenResponse>(
      "/api/v1/auth/admin/login",
      {
        method: "POST",
        body: JSON.stringify({ email, password }),
      },
      {
        skipAuth: true,
        retryOnUnauthorized: false,
      },
    );

    if (!tokens) {
      throw createHttpError("Invalid credentials", 401);
    }

    const session: SessionState = {
      accessToken: tokens.accessToken,
      refreshToken: tokens.refreshToken,
      tokenType: tokens.tokenType,
      user: {
        id: tokens.subjectId,
        name: tokens.fullName,
        email: tokens.email,
        authorities: tokens.authorities,
      },
    };

    setSession(session);
    return tokens;
  },
  async logout() {
    const refreshToken = getRefreshToken();
    try {
      if (refreshToken) {
        await requestJson(
          "/api/v1/auth/admin/logout",
          {
            method: "POST",
            body: JSON.stringify({ refreshToken }),
          },
          {
            skipAuth: true,
            retryOnUnauthorized: false,
          },
        );
      }
    } finally {
      clearSession();
    }
  },
  async me() {
    const session = getSession();
    if (session?.user) {
      return session.user;
    }

    const user = await requestJson<CurrentUserResponse>(
      "/api/v1/auth/admin/me",
      {
        method: "GET",
      },
      {
        retryOnUnauthorized: false,
      },
    );

    if (!user) return null;

    const identity = {
      id: user.subjectId,
      name: user.fullName,
      email: user.email,
      status: user.status,
      authorities: user.authorities,
    };

    if (session) {
      setSession({
        ...session,
        user: identity,
      });
    }

    return identity;
  },
};

export const dataProvider: DataProvider = {
  getList: async <TData extends BaseRecord = BaseRecord>(params: any) => {
    const query = buildQuery({
      pagination: {
        currentPage: params.pagination?.currentPage,
        pageSize: params.pagination?.pageSize,
      },
      filters: params.filters as Array<{
        field?: string;
        operator?: string;
        value?: unknown;
      }>,
    });
    const resourcePath = pathForResource(params.resource);
    const payload = await requestJson<{
      items: TData[];
      page: number;
      pageSize: number;
      totalItems: number;
      totalPages: number;
    }>(`/api/v1/admin/commerce/${resourcePath}?${query}`);

    if (!payload) {
      return { data: [], total: 0 };
    }

    return unwrapList<TData>(payload);
  },
  getOne: async <TData extends BaseRecord = BaseRecord>(params: any) => {
    const resourcePath = pathForResource(params.resource);
    const payload = await requestJson<TData>(
      `/api/v1/admin/commerce/${resourcePath}/${params.id}`,
    );

    if (!payload) {
      throw createHttpError("Not found", 404);
    }

    return { data: payload };
  },
  create: async <TData extends BaseRecord = BaseRecord>(params: any) => {
    const resourcePath = pathForResource(params.resource);
    const payload = await requestJson<TData>(
      `/api/v1/admin/commerce/${resourcePath}`,
      {
        method: "POST",
        body: JSON.stringify(params.variables),
      },
    );

    if (!payload) {
      throw createHttpError("Empty response", 500);
    }

    return { data: payload };
  },
  update: async <TData extends BaseRecord = BaseRecord>(params: any) => {
    const resourcePath = pathForResource(params.resource);
    const payload = await requestJson<TData>(
      `/api/v1/admin/commerce/${resourcePath}/${params.id}`,
      {
        method: "PATCH",
        body: JSON.stringify(params.variables),
      },
    );

    if (!payload) {
      throw createHttpError("Empty response", 500);
    }

    return { data: payload };
  },
  deleteOne: async <TData extends BaseRecord = BaseRecord>(params: any) => {
    const resourcePath = pathForResource(params.resource);
    await requestJson<DeleteOneResponse<TData>>(
      `/api/v1/admin/commerce/${resourcePath}/${params.id}`,
      {
        method: "DELETE",
      },
    );

    return { data: {} as TData };
  },
  getApiUrl: () => API_URL,
  custom: async <TData extends BaseRecord = BaseRecord>(params: any) => {
    const payload = await requestJson<TData>(params.url, {
      method: String(params.method).toUpperCase(),
      body:
        params.method === "delete" || params.payload === undefined
          ? undefined
          : JSON.stringify(params.payload),
    });

    return { data: payload as TData };
  },
};

export type { ApiError, AuthTokenResponse, CurrentUserResponse, SessionState };
