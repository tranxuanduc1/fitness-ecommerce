package httpapi

import (
	"net/http"

	"github.com/duc/fitness-ecommerce/iam-service/internal/domain"
	"github.com/google/uuid"
)

type createUserRequest struct {
	Email    string      `json:"email"`
	FullName string      `json:"fullName"`
	Password string      `json:"password"`
	RoleIDs  []uuid.UUID `json:"roleIds"`
}
type updateStatusRequest struct {
	Status domain.UserStatus `json:"status"`
}
type roleRequest struct {
	Code        string `json:"code"`
	Name        string `json:"name"`
	Description string `json:"description"`
}
type permissionRequest struct {
	Code        string `json:"code"`
	Name        string `json:"name"`
	Description string `json:"description"`
}
type permissionResponse struct {
	ID          string `json:"id"`
	Code        string `json:"code"`
	Name        string `json:"name"`
	Description string `json:"description"`
	System      bool   `json:"system"`
	CreatedAt   any    `json:"createdAt"`
	UpdatedAt   any    `json:"updatedAt"`
}
type roleResponse struct {
	ID          string               `json:"id"`
	Code        string               `json:"code"`
	Name        string               `json:"name"`
	Description string               `json:"description"`
	System      bool                 `json:"system"`
	Permissions []permissionResponse `json:"permissions"`
	CreatedAt   any                  `json:"createdAt"`
	UpdatedAt   any                  `json:"updatedAt"`
}
type pageMeta struct {
	Page       int   `json:"page"`
	PageSize   int   `json:"pageSize"`
	TotalItems int64 `json:"totalItems"`
	TotalPages int64 `json:"totalPages"`
}

func mapPermission(permission domain.Permission) permissionResponse {
	return permissionResponse{
		ID: permission.ID.String(), Code: permission.Code, Name: permission.Name,
		Description: permission.Description, System: permission.System,
		CreatedAt: permission.CreatedAt, UpdatedAt: permission.UpdatedAt,
	}
}
func mapRole(role domain.Role) roleResponse {
	permissions := make([]permissionResponse, 0, len(role.Permissions))
	for _, permission := range role.Permissions {
		permissions = append(permissions, mapPermission(permission))
	}
	return roleResponse{
		ID: role.ID.String(), Code: role.Code, Name: role.Name, Description: role.Description,
		System: role.System, Permissions: permissions, CreatedAt: role.CreatedAt, UpdatedAt: role.UpdatedAt,
	}
}
func meta(page, pageSize int, total int64) pageMeta {
	totalPages := total / int64(pageSize)
	if total%int64(pageSize) != 0 {
		totalPages++
	}
	return pageMeta{Page: page, PageSize: pageSize, TotalItems: total, TotalPages: totalPages}
}

func (h *Handler) listUsers(writer http.ResponseWriter, request *http.Request) {
	page, pageSize := pagination(request)
	users, total, err := h.service.ListUsers(
		request.Context(), request.URL.Query().Get("keyword"), request.URL.Query().Get("status"), page, pageSize,
	)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	result := make([]userResponse, 0, len(users))
	for _, user := range users {
		result = append(result, mapUser(user))
	}
	writeSuccess(writer, request, http.StatusOK, result, meta(page, pageSize, total))
}
func (h *Handler) getUser(writer http.ResponseWriter, request *http.Request) {
	id, err := pathUUID(request, "id")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	user, err := h.service.GetUser(request.Context(), id)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapUser(user), nil)
}
func (h *Handler) createUser(writer http.ResponseWriter, request *http.Request) {
	var input createUserRequest
	if !decode(writer, request, &input) {
		return
	}
	user, err := h.service.CreateUser(request.Context(), input.Email, input.FullName, input.Password, input.RoleIDs)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusCreated, mapUser(user), nil)
}
func (h *Handler) updateUserStatus(writer http.ResponseWriter, request *http.Request) {
	id, err := pathUUID(request, "id")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	var input updateStatusRequest
	if !decode(writer, request, &input) {
		return
	}
	user, err := h.service.UpdateUserStatus(request.Context(), id, input.Status)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapUser(user), nil)
}
func (h *Handler) addUserRole(writer http.ResponseWriter, request *http.Request) {
	h.mutateUserRole(writer, request, true)
}
func (h *Handler) removeUserRole(writer http.ResponseWriter, request *http.Request) {
	h.mutateUserRole(writer, request, false)
}
func (h *Handler) mutateUserRole(writer http.ResponseWriter, request *http.Request, add bool) {
	userID, err := pathUUID(request, "id")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	roleID, err := pathUUID(request, "roleId")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	var user domain.User
	if add {
		user, err = h.service.AddUserRole(request.Context(), userID, roleID)
	} else {
		user, err = h.service.RemoveUserRole(request.Context(), userID, roleID)
	}
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapUser(user), nil)
}

func (h *Handler) listRoles(writer http.ResponseWriter, request *http.Request) {
	page, pageSize := pagination(request)
	roles, total, err := h.service.ListRoles(request.Context(), request.URL.Query().Get("keyword"), page, pageSize)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	result := make([]roleResponse, 0, len(roles))
	for _, role := range roles {
		result = append(result, mapRole(role))
	}
	writeSuccess(writer, request, http.StatusOK, result, meta(page, pageSize, total))
}
func (h *Handler) getRole(writer http.ResponseWriter, request *http.Request) {
	id, err := pathUUID(request, "id")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	role, err := h.service.GetRole(request.Context(), id)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapRole(role), nil)
}
func (h *Handler) createRole(writer http.ResponseWriter, request *http.Request) {
	var input roleRequest
	if !decode(writer, request, &input) {
		return
	}
	role, err := h.service.CreateRole(request.Context(), input.Code, input.Name, input.Description)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusCreated, mapRole(role), nil)
}
func (h *Handler) updateRole(writer http.ResponseWriter, request *http.Request) {
	id, err := pathUUID(request, "id")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	var input roleRequest
	if !decode(writer, request, &input) {
		return
	}
	role, err := h.service.UpdateRole(request.Context(), id, input.Name, input.Description)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapRole(role), nil)
}
func (h *Handler) deleteRole(writer http.ResponseWriter, request *http.Request) {
	id, err := pathUUID(request, "id")
	if err == nil {
		err = h.service.DeleteRole(request.Context(), id)
	}
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeNoContent(writer)
}
func (h *Handler) addRolePermission(writer http.ResponseWriter, request *http.Request) {
	h.mutateRolePermission(writer, request, true)
}
func (h *Handler) removeRolePermission(writer http.ResponseWriter, request *http.Request) {
	h.mutateRolePermission(writer, request, false)
}
func (h *Handler) mutateRolePermission(writer http.ResponseWriter, request *http.Request, add bool) {
	roleID, err := pathUUID(request, "id")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	permissionID, err := pathUUID(request, "permissionId")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	var role domain.Role
	if add {
		role, err = h.service.AddRolePermission(request.Context(), roleID, permissionID)
	} else {
		role, err = h.service.RemoveRolePermission(request.Context(), roleID, permissionID)
	}
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapRole(role), nil)
}

func (h *Handler) listPermissions(writer http.ResponseWriter, request *http.Request) {
	page, pageSize := pagination(request)
	permissions, total, err := h.service.ListPermissions(request.Context(), request.URL.Query().Get("keyword"), page, pageSize)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	result := make([]permissionResponse, 0, len(permissions))
	for _, permission := range permissions {
		result = append(result, mapPermission(permission))
	}
	writeSuccess(writer, request, http.StatusOK, result, meta(page, pageSize, total))
}
func (h *Handler) getPermission(writer http.ResponseWriter, request *http.Request) {
	id, err := pathUUID(request, "id")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	permission, err := h.service.GetPermission(request.Context(), id)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapPermission(permission), nil)
}
func (h *Handler) createPermission(writer http.ResponseWriter, request *http.Request) {
	var input permissionRequest
	if !decode(writer, request, &input) {
		return
	}
	permission, err := h.service.CreatePermission(request.Context(), input.Code, input.Name, input.Description)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusCreated, mapPermission(permission), nil)
}
func (h *Handler) updatePermission(writer http.ResponseWriter, request *http.Request) {
	id, err := pathUUID(request, "id")
	if err != nil {
		handleError(writer, request, err)
		return
	}
	var input permissionRequest
	if !decode(writer, request, &input) {
		return
	}
	permission, err := h.service.UpdatePermission(request.Context(), id, input.Name, input.Description)
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeSuccess(writer, request, http.StatusOK, mapPermission(permission), nil)
}
func (h *Handler) deletePermission(writer http.ResponseWriter, request *http.Request) {
	id, err := pathUUID(request, "id")
	if err == nil {
		err = h.service.DeletePermission(request.Context(), id)
	}
	if err != nil {
		handleError(writer, request, err)
		return
	}
	writeNoContent(writer)
}
