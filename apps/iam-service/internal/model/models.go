package model

import (
	"time"

	"github.com/google/uuid"
)

type User struct {
	ID           uuid.UUID `gorm:"type:uuid;primaryKey"`
	Email        string    `gorm:"size:255;uniqueIndex;not null"`
	FullName     string    `gorm:"size:255;not null"`
	PasswordHash string    `gorm:"type:text;not null"`
	Status       string    `gorm:"size:20;not null;index"`
	Roles        []Role    `gorm:"many2many:user_roles;joinForeignKey:UserID;joinReferences:RoleID"`
	CreatedAt    time.Time
	UpdatedAt    time.Time
}

func (User) TableName() string { return "users" }

type Role struct {
	ID          uuid.UUID    `gorm:"type:uuid;primaryKey"`
	Code        string       `gorm:"size:100;uniqueIndex;not null"`
	Name        string       `gorm:"size:255;not null"`
	Description string       `gorm:"type:text;not null;default:''"`
	System      bool         `gorm:"not null;default:false"`
	Permissions []Permission `gorm:"many2many:role_permissions;joinForeignKey:RoleID;joinReferences:PermissionID"`
	CreatedAt   time.Time
	UpdatedAt   time.Time
}

func (Role) TableName() string { return "roles" }

type Permission struct {
	ID          uuid.UUID `gorm:"type:uuid;primaryKey"`
	Code        string    `gorm:"size:100;uniqueIndex;not null"`
	Name        string    `gorm:"size:255;not null"`
	Description string    `gorm:"type:text;not null;default:''"`
	System      bool      `gorm:"not null;default:false"`
	CreatedAt   time.Time
	UpdatedAt   time.Time
}

func (Permission) TableName() string { return "permissions" }

type RefreshToken struct {
	ID           uuid.UUID  `gorm:"type:uuid;primaryKey"`
	UserID       uuid.UUID  `gorm:"type:uuid;not null;index"`
	SessionID    uuid.UUID  `gorm:"type:uuid;not null;index"`
	TokenHash    string     `gorm:"size:64;uniqueIndex;not null"`
	ExpiresAt    time.Time  `gorm:"not null;index"`
	RevokedAt    *time.Time `gorm:"index"`
	ReplacedByID *uuid.UUID `gorm:"type:uuid"`
	CreatedAt    time.Time
	UpdatedAt    time.Time
}

func (RefreshToken) TableName() string { return "refresh_tokens" }
