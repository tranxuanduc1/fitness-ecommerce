package store

import (
	"github.com/duc/fitness-ecommerce/iam-service/internal/domain"
	"github.com/duc/fitness-ecommerce/iam-service/internal/model"
)

type UserModel = model.User
type RoleModel = model.Role
type PermissionModel = model.Permission
type RefreshTokenModel = model.RefreshToken

func toDomainPermission(value PermissionModel) domain.Permission {
	return domain.Permission{
		ID: value.ID, Code: value.Code, Name: value.Name, Description: value.Description,
		System: value.System, CreatedAt: value.CreatedAt, UpdatedAt: value.UpdatedAt,
	}
}

func toDomainRole(value RoleModel) domain.Role {
	permissions := make([]domain.Permission, 0, len(value.Permissions))
	for _, permission := range value.Permissions {
		permissions = append(permissions, toDomainPermission(permission))
	}
	return domain.Role{
		ID: value.ID, Code: value.Code, Name: value.Name, Description: value.Description,
		System: value.System, Permissions: permissions, CreatedAt: value.CreatedAt, UpdatedAt: value.UpdatedAt,
	}
}

func toDomainUser(value UserModel) domain.User {
	roles := make([]domain.Role, 0, len(value.Roles))
	for _, role := range value.Roles {
		roles = append(roles, toDomainRole(role))
	}
	return domain.User{
		ID: value.ID, Email: value.Email, FullName: value.FullName, PasswordHash: value.PasswordHash,
		Status: domain.UserStatus(value.Status), Roles: roles, CreatedAt: value.CreatedAt, UpdatedAt: value.UpdatedAt,
	}
}
