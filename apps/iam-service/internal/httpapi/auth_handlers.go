package httpapi

import (
	"net/http"

	"github.com/duc/fitness-ecommerce/iam-service/internal/application"
	"github.com/duc/fitness-ecommerce/iam-service/internal/domain"
)

type credentialsRequest struct {
	Email    string `json:"email"`
	FullName string `json:"fullName"`
	Password string `json:"password"`
}
type loginRequest struct {
	Email    string `json:"email"`
	Password string `json:"password"`
}
type refreshRequest struct {
	RefreshToken string `json:"refreshToken"`
}
type tokenResponse struct {
	AccessToken      string       `json:"accessToken"`
	RefreshToken     string       `json:"refreshToken"`
	TokenType        string       `json:"tokenType"`
	ExpiresInSeconds int64        `json:"expiresInSeconds"`
	User             userResponse `json:"user"`
}
type userResponse struct {
	ID          string   `json:"id"`
	Email       string   `json:"email"`
	FullName    string   `json:"fullName"`
	Status      string   `json:"status"`
	Roles       []string `json:"roles"`
	Permissions []string `json:"permissions"`
	CreatedAt   any      `json:"createdAt,omitempty"`
	UpdatedAt   any      `json:"updatedAt,omitempty"`
}

func mapUser(user domain.User) userResponse {
	return userResponse{
		ID: user.ID.String(), Email: user.Email, FullName: user.FullName, Status: string(user.Status),
		Roles: user.RoleCodes(), Permissions: user.PermissionCodes(),
		CreatedAt: user.CreatedAt, UpdatedAt: user.UpdatedAt,
	}
}

func mapToken(result application.TokenResult) tokenResponse {
	return tokenResponse{
		AccessToken: result.AccessToken, RefreshToken: result.RefreshToken, TokenType: "Bearer",
		ExpiresInSeconds: result.ExpiresInSeconds, User: mapUser(result.User),
	}
}

func (h *Handler) register(writer http.ResponseWriter, request *http.Request) {
	var input credentialsRequest
	if !decode(writer, request, &input) {
		return
	}
	result, err := h.service.Register(request.Context(), input.Email, input.FullName, input.Password)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusCreated, mapToken(result), nil)
}

func (h *Handler) login(writer http.ResponseWriter, request *http.Request) {
	var input loginRequest
	if !decode(writer, request, &input) {
		return
	}
	result, err := h.service.Login(request.Context(), input.Email, input.Password)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapToken(result), nil)
}

func (h *Handler) refresh(writer http.ResponseWriter, request *http.Request) {
	var input refreshRequest
	if !decode(writer, request, &input) {
		return
	}
	result, err := h.service.Refresh(request.Context(), input.RefreshToken)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapToken(result), nil)
}

func (h *Handler) logout(writer http.ResponseWriter, request *http.Request) {
	var input refreshRequest
	if !decode(writer, request, &input) {
		return
	}
	if err := h.service.Logout(request.Context(), input.RefreshToken); err != nil {
		handleError(writer, request, err)
		return
	}
	writeNoContent(writer)
}

func (h *Handler) me(writer http.ResponseWriter, request *http.Request) {
	userID, err := currentUserID(request)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	user, err := h.service.Me(request.Context(), userID)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapUser(user), nil)
}
