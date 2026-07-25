package httpapi

import (
	"context"
	"encoding/json"
	"errors"
	"log/slog"
	"net/http"
	"strconv"
	"strings"
	"time"

	"github.com/duc/fitness-ecommerce/iam-service/internal/application"
	"github.com/duc/fitness-ecommerce/iam-service/internal/auth"
	"github.com/duc/fitness-ecommerce/iam-service/internal/domain"
	"github.com/go-chi/chi/v5"
	"github.com/go-chi/chi/v5/middleware"
	"github.com/go-chi/cors"
	"github.com/google/uuid"
)

type Handler struct {
	service *application.Service
	tokens  *auth.TokenIssuer
	ready   func(context.Context) error
}

type contextKey string

const claimsKey contextKey = "claims"

func NewRouter(service *application.Service, tokens *auth.TokenIssuer, allowedOrigins []string, ready func(context.Context) error) http.Handler {
	handler := &Handler{service: service, tokens: tokens, ready: ready}
	router := chi.NewRouter()
	router.Use(middleware.RequestID, middleware.RealIP, middleware.Recoverer)
	router.Use(middleware.Timeout(30 * time.Second))
	router.Use(requestLogger)
	router.Use(cors.Handler(cors.Options{
		AllowedOrigins: allowedOrigins, AllowedMethods: []string{"GET", "POST", "PATCH", "DELETE", "OPTIONS"},
		AllowedHeaders: []string{"Accept", "Authorization", "Content-Type", "X-Request-Id"},
		MaxAge:         300,
	}))

	router.Get("/health/live", func(writer http.ResponseWriter, request *http.Request) {
		writeSuccess(writer, request, http.StatusOK, map[string]string{"status": "UP"}, nil)
	})
	router.Get("/health/ready", handler.readiness)

	router.Route("/api/v1", func(api chi.Router) {
		api.Route("/auth", func(route chi.Router) {
			route.Post("/register", handler.register)
			route.Post("/login", handler.login)
			route.Post("/refresh", handler.refresh)
			route.Post("/logout", handler.logout)
			route.With(handler.authenticate).Get("/me", handler.me)
		})
		api.Route("/admin", func(admin chi.Router) {
			admin.Use(handler.authenticate)
			admin.Route("/users", func(users chi.Router) {
				users.With(requirePermission("IAM_USER_READ")).Get("/", handler.listUsers)
				users.With(requirePermission("IAM_USER_READ")).Get("/{id}", handler.getUser)
				users.With(requirePermission("IAM_USER_CREATE")).Post("/", handler.createUser)
				users.With(requirePermission("IAM_USER_UPDATE")).Patch("/{id}/status", handler.updateUserStatus)
				users.With(requirePermission("IAM_USER_UPDATE")).Post("/{id}/roles/{roleId}", handler.addUserRole)
				users.With(requirePermission("IAM_USER_UPDATE")).Delete("/{id}/roles/{roleId}", handler.removeUserRole)
			})
			admin.Route("/roles", func(roles chi.Router) {
				roles.With(requirePermission("IAM_ROLE_READ")).Get("/", handler.listRoles)
				roles.With(requirePermission("IAM_ROLE_READ")).Get("/{id}", handler.getRole)
				roles.With(requirePermission("IAM_ROLE_CREATE")).Post("/", handler.createRole)
				roles.With(requirePermission("IAM_ROLE_UPDATE")).Patch("/{id}", handler.updateRole)
				roles.With(requirePermission("IAM_ROLE_DELETE")).Delete("/{id}", handler.deleteRole)
				roles.With(requirePermission("IAM_ROLE_UPDATE")).Post("/{id}/permissions/{permissionId}", handler.addRolePermission)
				roles.With(requirePermission("IAM_ROLE_UPDATE")).Delete("/{id}/permissions/{permissionId}", handler.removeRolePermission)
			})
			admin.Route("/permissions", func(permissions chi.Router) {
				permissions.With(requirePermission("IAM_PERMISSION_READ")).Get("/", handler.listPermissions)
				permissions.With(requirePermission("IAM_PERMISSION_READ")).Get("/{id}", handler.getPermission)
				permissions.With(requirePermission("IAM_PERMISSION_CREATE")).Post("/", handler.createPermission)
				permissions.With(requirePermission("IAM_PERMISSION_UPDATE")).Patch("/{id}", handler.updatePermission)
				permissions.With(requirePermission("IAM_PERMISSION_DELETE")).Delete("/{id}", handler.deletePermission)
			})
		})
	})
	router.NotFound(func(writer http.ResponseWriter, request *http.Request) {
		writeError(writer, request, http.StatusNotFound, "ENDPOINT_NOT_FOUND", "Endpoint not found", nil)
	})
	return router
}

func requestLogger(next http.Handler) http.Handler {
	return http.HandlerFunc(func(writer http.ResponseWriter, request *http.Request) {
		started := time.Now()
		next.ServeHTTP(writer, request)
		slog.Info("request", "requestId", middleware.GetReqID(request.Context()), "method", request.Method,
			"path", request.URL.Path, "durationMs", time.Since(started).Milliseconds())
	})
}

type envelope struct {
	Success bool         `json:"success"`
	Data    any          `json:"data,omitempty"`
	Error   *apiError    `json:"error,omitempty"`
	Meta    responseMeta `json:"meta"`
}
type apiError struct {
	Code    string        `json:"code"`
	Message string        `json:"message"`
	Details []errorDetail `json:"details,omitempty"`
}
type errorDetail struct {
	Field   string `json:"field,omitempty"`
	Message string `json:"message"`
}
type responseMeta struct {
	RequestID string    `json:"requestId"`
	Timestamp time.Time `json:"timestamp"`
	Extra     any       `json:"pagination,omitempty"`
}

func writeSuccess(writer http.ResponseWriter, request *http.Request, status int, data, pagination any) {
	writer.Header().Set("Content-Type", "application/json")
	writer.WriteHeader(status)
	_ = json.NewEncoder(writer).Encode(envelope{
		Success: true, Data: data,
		Meta: responseMeta{RequestID: middleware.GetReqID(request.Context()), Timestamp: time.Now().UTC(), Extra: pagination},
	})
}

func writeNoContent(writer http.ResponseWriter) { writer.WriteHeader(http.StatusNoContent) }

func writeError(writer http.ResponseWriter, request *http.Request, status int, code, message string, details []errorDetail) {
	writer.Header().Set("Content-Type", "application/json")
	writer.WriteHeader(status)
	_ = json.NewEncoder(writer).Encode(envelope{
		Success: false, Error: &apiError{Code: code, Message: message, Details: details},
		Meta: responseMeta{RequestID: middleware.GetReqID(request.Context()), Timestamp: time.Now().UTC()},
	})
}

func handleError(writer http.ResponseWriter, request *http.Request, err error) {
	switch {
	case errors.Is(err, domain.ErrValidation):
		writeError(writer, request, http.StatusBadRequest, "VALIDATION_ERROR", "Invalid request data", nil)
	case errors.Is(err, domain.ErrInvalidCredentials):
		writeError(writer, request, http.StatusUnauthorized, "INVALID_CREDENTIALS", "Invalid email or password", nil)
	case errors.Is(err, domain.ErrInvalidRefreshToken):
		writeError(writer, request, http.StatusUnauthorized, "INVALID_REFRESH_TOKEN", "Refresh token is invalid or expired", nil)
	case errors.Is(err, domain.ErrUnauthorized):
		writeError(writer, request, http.StatusUnauthorized, "UNAUTHORIZED", "Authentication is required", nil)
	case errors.Is(err, domain.ErrAccessDenied):
		writeError(writer, request, http.StatusForbidden, "ACCESS_DENIED", "You do not have permission to perform this action", nil)
	case errors.Is(err, domain.ErrNotFound):
		writeError(writer, request, http.StatusNotFound, "RESOURCE_NOT_FOUND", "Resource not found", nil)
	case errors.Is(err, domain.ErrConflict):
		writeError(writer, request, http.StatusConflict, "RESOURCE_CONFLICT", "Resource already exists or is still in use", nil)
	case errors.Is(err, domain.ErrProtectedResource):
		writeError(writer, request, http.StatusConflict, "PROTECTED_RESOURCE", "System resource cannot be changed", nil)
	default:
		slog.Error("request failed", "error", err, "requestId", middleware.GetReqID(request.Context()))
		writeError(writer, request, http.StatusInternalServerError, "INTERNAL_SERVER_ERROR", "An internal error occurred", nil)
	}
}

func decode(writer http.ResponseWriter, request *http.Request, target any) bool {
	request.Body = http.MaxBytesReader(writer, request.Body, 1<<20)
	decoder := json.NewDecoder(request.Body)
	decoder.DisallowUnknownFields()
	if err := decoder.Decode(target); err != nil {
		writeError(writer, request, http.StatusBadRequest, "VALIDATION_ERROR", "Invalid JSON request body", nil)
		return false
	}
	return true
}

func (h *Handler) authenticate(next http.Handler) http.Handler {
	return http.HandlerFunc(func(writer http.ResponseWriter, request *http.Request) {
		header := request.Header.Get("Authorization")
		if !strings.HasPrefix(header, "Bearer ") {
			handleError(writer, request, domain.ErrUnauthorized)
			return
		}
		claims, err := h.tokens.Parse(strings.TrimSpace(strings.TrimPrefix(header, "Bearer ")))
		if err != nil {
			handleError(writer, request, err)
			return
		}
		next.ServeHTTP(writer, request.WithContext(context.WithValue(request.Context(), claimsKey, claims)))
	})
}

func requirePermission(permission string) func(http.Handler) http.Handler {
	return func(next http.Handler) http.Handler {
		return http.HandlerFunc(func(writer http.ResponseWriter, request *http.Request) {
			claims, ok := request.Context().Value(claimsKey).(*auth.Claims)
			if !ok {
				handleError(writer, request, domain.ErrUnauthorized)
				return
			}
			for _, candidate := range claims.Permissions {
				if candidate == permission {
					next.ServeHTTP(writer, request)
					return
				}
			}
			handleError(writer, request, domain.ErrAccessDenied)
		})
	}
}

func currentUserID(request *http.Request) (uuid.UUID, error) {
	claims, ok := request.Context().Value(claimsKey).(*auth.Claims)
	if !ok {
		return uuid.Nil, domain.ErrUnauthorized
	}
	id, err := uuid.Parse(claims.Subject)
	if err != nil {
		return uuid.Nil, domain.ErrUnauthorized
	}
	return id, nil
}

func pathUUID(request *http.Request, name string) (uuid.UUID, error) {
	id, err := uuid.Parse(chi.URLParam(request, name))
	if err != nil {
		return uuid.Nil, domain.ErrValidation
	}
	return id, nil
}

func pagination(request *http.Request) (int, int) {
	page, _ := strconv.Atoi(request.URL.Query().Get("page"))
	pageSize, _ := strconv.Atoi(request.URL.Query().Get("pageSize"))
	if page < 1 {
		page = 1
	}
	if pageSize < 1 {
		pageSize = 20
	}
	if pageSize > 100 {
		pageSize = 100
	}
	return page, pageSize
}

func (h *Handler) readiness(writer http.ResponseWriter, request *http.Request) {
	ctx, cancel := context.WithTimeout(request.Context(), 2*time.Second)
	defer cancel()
	if err := h.ready(ctx); err != nil {
		writeError(writer, request, http.StatusServiceUnavailable, "NOT_READY", "Service is not ready", nil)
		return
	}
	writeSuccess(writer, request, http.StatusOK, map[string]string{"status": "UP"}, nil)
}
