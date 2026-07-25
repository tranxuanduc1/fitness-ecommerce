package domain

import (
	"errors"
	"sort"
	"time"

	"github.com/google/uuid"
)

type UserStatus string

const (
	UserActive   UserStatus = "ACTIVE"
	UserDisabled UserStatus = "DISABLED"
)

type Permission struct {
	ID          uuid.UUID
	Code        string
	Name        string
	Description string
	System      bool
	CreatedAt   time.Time
	UpdatedAt   time.Time
}

type Role struct {
	ID          uuid.UUID
	Code        string
	Name        string
	Description string
	System      bool
	Permissions []Permission
	CreatedAt   time.Time
	UpdatedAt   time.Time
}

type User struct {
	ID           uuid.UUID
	Email        string
	FullName     string
	PasswordHash string
	Status       UserStatus
	Roles        []Role
	CreatedAt    time.Time
	UpdatedAt    time.Time
}

type RefreshSession struct {
	ID           uuid.UUID
	UserID       uuid.UUID
	SessionID    uuid.UUID
	TokenHash    string
	ExpiresAt    time.Time
	RevokedAt    *time.Time
	ReplacedByID *uuid.UUID
}

func (u User) RoleCodes() []string {
	result := make([]string, 0, len(u.Roles))
	for _, role := range u.Roles {
		result = append(result, role.Code)
	}
	sort.Strings(result)
	return result
}

func (u User) PermissionCodes() []string {
	seen := make(map[string]struct{})
	result := make([]string, 0)
	for _, role := range u.Roles {
		for _, permission := range role.Permissions {
			if _, ok := seen[permission.Code]; ok {
				continue
			}
			seen[permission.Code] = struct{}{}
			result = append(result, permission.Code)
		}
	}
	sort.Strings(result)
	return result
}

var (
	ErrNotFound            = errors.New("resource not found")
	ErrConflict            = errors.New("resource conflict")
	ErrInvalidCredentials  = errors.New("invalid credentials")
	ErrInvalidRefreshToken = errors.New("invalid refresh token")
	ErrUnauthorized        = errors.New("unauthorized")
	ErrAccessDenied        = errors.New("access denied")
	ErrValidation          = errors.New("validation error")
	ErrProtectedResource   = errors.New("protected system resource")
)
