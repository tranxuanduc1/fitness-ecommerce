package store

import (
	"context"
	"errors"
	"fmt"
	"strings"
	"time"

	"github.com/duc/fitness-ecommerce/iam-service/internal/domain"
	"github.com/google/uuid"
	"gorm.io/gorm"
	"gorm.io/gorm/clause"
)

type Repository struct {
	db  *gorm.DB
	now func() time.Time
}

func New(db *gorm.DB) *Repository {
	return &Repository{db: db, now: time.Now}
}

func withUserGraph(query *gorm.DB) *gorm.DB {
	return query.Preload("Roles").Preload("Roles.Permissions")
}

func mapDBError(err error) error {
	if errors.Is(err, gorm.ErrRecordNotFound) {
		return domain.ErrNotFound
	}
	if err == nil {
		return nil
	}
	message := strings.ToLower(err.Error())
	if strings.Contains(message, "duplicate key") || strings.Contains(message, "unique constraint") ||
		strings.Contains(message, "violates foreign key") {
		return fmt.Errorf("%w: %v", domain.ErrConflict, err)
	}
	return err
}

func (r *Repository) GetUserByEmail(ctx context.Context, email string) (domain.User, error) {
	var model UserModel
	err := withUserGraph(r.db.WithContext(ctx)).Where("email = ?", email).First(&model).Error
	return toDomainUser(model), mapDBError(err)
}

func (r *Repository) GetUserByID(ctx context.Context, id uuid.UUID) (domain.User, error) {
	var model UserModel
	err := withUserGraph(r.db.WithContext(ctx)).First(&model, "id = ?", id).Error
	return toDomainUser(model), mapDBError(err)
}

func refreshModel(session domain.RefreshSession) RefreshTokenModel {
	return RefreshTokenModel{
		ID: session.ID, UserID: session.UserID, SessionID: session.SessionID,
		TokenHash: session.TokenHash, ExpiresAt: session.ExpiresAt,
		RevokedAt: session.RevokedAt, ReplacedByID: session.ReplacedByID,
	}
}

func (r *Repository) CreateUserWithSession(ctx context.Context, user domain.User, roleCodes []string, refresh domain.RefreshSession) (domain.User, error) {
	err := r.db.WithContext(ctx).Transaction(func(tx *gorm.DB) error {
		if err := createUserWithRoles(tx, user, roleCodes); err != nil {
			return err
		}
		return tx.Create(refreshModel(refresh)).Error
	})
	if err != nil {
		return domain.User{}, mapDBError(err)
	}
	return r.GetUserByID(ctx, user.ID)
}

func createUserWithRoles(tx *gorm.DB, user domain.User, roleCodes []string) error {
	model := UserModel{
		ID: user.ID, Email: user.Email, FullName: user.FullName,
		PasswordHash: user.PasswordHash, Status: string(user.Status),
	}
	if err := tx.Create(&model).Error; err != nil {
		return err
	}
	if len(roleCodes) > 0 {
		var roles []RoleModel
		if err := tx.Where("code IN ?", roleCodes).Find(&roles).Error; err != nil {
			return err
		}
		if len(roles) != len(roleCodes) {
			return domain.ErrNotFound
		}
		if err := tx.Model(&model).Association("Roles").Replace(roles); err != nil {
			return err
		}
	}
	return nil
}

func (r *Repository) CreateUser(ctx context.Context, user domain.User, roleCodes []string) (domain.User, error) {
	err := r.db.WithContext(ctx).Transaction(func(tx *gorm.DB) error {
		return createUserWithRoles(tx, user, roleCodes)
	})
	if err != nil {
		return domain.User{}, mapDBError(err)
	}
	return r.GetUserByID(ctx, user.ID)
}

func (r *Repository) CreateSession(ctx context.Context, token domain.RefreshSession) error {
	model := refreshModel(token)
	return mapDBError(r.db.WithContext(ctx).Create(&model).Error)
}

func (r *Repository) RotateSession(ctx context.Context, oldHash string, replacement domain.RefreshSession) (domain.User, error) {
	var userID uuid.UUID
	err := r.db.WithContext(ctx).Transaction(func(tx *gorm.DB) error {
		var old RefreshTokenModel
		if err := tx.Clauses(clause.Locking{Strength: "UPDATE"}).Where("token_hash = ?", oldHash).First(&old).Error; err != nil {
			return err
		}
		now := r.now().UTC()
		if old.RevokedAt != nil || !old.ExpiresAt.After(now) {
			return domain.ErrInvalidRefreshToken
		}
		userID = old.UserID
		replacement.UserID = old.UserID
		replacement.SessionID = old.SessionID
		replacementModel := refreshModel(replacement)
		if err := tx.Create(&replacementModel).Error; err != nil {
			return err
		}
		old.RevokedAt = &now
		old.ReplacedByID = &replacement.ID
		return tx.Save(&old).Error
	})
	if err != nil {
		if errors.Is(err, gorm.ErrRecordNotFound) {
			return domain.User{}, domain.ErrInvalidRefreshToken
		}
		return domain.User{}, mapDBError(err)
	}
	return r.GetUserByID(ctx, userID)
}

func (r *Repository) RevokeSession(ctx context.Context, hash string) error {
	now := r.now().UTC()
	return r.db.WithContext(ctx).Model(&RefreshTokenModel{}).
		Where("token_hash = ? AND revoked_at IS NULL", hash).Update("revoked_at", now).Error
}

func (r *Repository) RevokeAllUserSessions(ctx context.Context, userID uuid.UUID) error {
	now := r.now().UTC()
	return r.db.WithContext(ctx).Model(&RefreshTokenModel{}).
		Where("user_id = ? AND revoked_at IS NULL", userID).Update("revoked_at", now).Error
}

func (r *Repository) ListUsers(ctx context.Context, keyword, status string, page, pageSize int) ([]domain.User, int64, error) {
	query := r.db.WithContext(ctx).Model(&UserModel{})
	if keyword != "" {
		like := "%" + strings.ToLower(keyword) + "%"
		query = query.Where("LOWER(email) LIKE ? OR LOWER(full_name) LIKE ?", like, like)
	}
	if status != "" {
		query = query.Where("status = ?", status)
	}
	var total int64
	if err := query.Count(&total).Error; err != nil {
		return nil, 0, err
	}
	var models []UserModel
	err := withUserGraph(query).Order("created_at DESC").Offset((page - 1) * pageSize).Limit(pageSize).Find(&models).Error
	result := make([]domain.User, 0, len(models))
	for _, model := range models {
		result = append(result, toDomainUser(model))
	}
	return result, total, err
}

func (r *Repository) UpdateUserStatus(ctx context.Context, id uuid.UUID, status domain.UserStatus) (domain.User, error) {
	err := r.db.WithContext(ctx).Transaction(func(tx *gorm.DB) error {
		if status == domain.UserDisabled {
			var isSuperAdmin bool
			if err := tx.Raw(`
				SELECT EXISTS (
					SELECT 1 FROM user_roles ur
					JOIN roles r ON r.id = ur.role_id
					WHERE ur.user_id = ? AND r.code = 'SUPER_ADMIN'
				)`, id).Scan(&isSuperAdmin).Error; err != nil {
				return err
			}
			if isSuperAdmin {
				var activeSuperAdmins int64
				if err := tx.Table("user_roles ur").
					Joins("JOIN roles r ON r.id = ur.role_id").
					Joins("JOIN users u ON u.id = ur.user_id").
					Where("r.code = ? AND u.status = ?", "SUPER_ADMIN", domain.UserActive).
					Count(&activeSuperAdmins).Error; err != nil {
					return err
				}
				if activeSuperAdmins <= 1 {
					return domain.ErrProtectedResource
				}
			}
		}
		result := tx.Model(&UserModel{}).Where("id = ?", id).Update("status", status)
		if result.Error != nil {
			return result.Error
		}
		if result.RowsAffected == 0 {
			return domain.ErrNotFound
		}
		if status == domain.UserDisabled {
			now := r.now().UTC()
			return tx.Model(&RefreshTokenModel{}).
				Where("user_id = ? AND revoked_at IS NULL", id).Update("revoked_at", now).Error
		}
		return nil
	})
	if err != nil {
		return domain.User{}, err
	}
	return r.GetUserByID(ctx, id)
}

func (r *Repository) AddUserRole(ctx context.Context, userID, roleID uuid.UUID) (domain.User, error) {
	var user UserModel
	var role RoleModel
	if err := r.db.WithContext(ctx).First(&user, "id = ?", userID).Error; err != nil {
		return domain.User{}, mapDBError(err)
	}
	if err := r.db.WithContext(ctx).First(&role, "id = ?", roleID).Error; err != nil {
		return domain.User{}, mapDBError(err)
	}
	if err := r.db.WithContext(ctx).Model(&user).Association("Roles").Append(&role); err != nil {
		return domain.User{}, mapDBError(err)
	}
	return r.GetUserByID(ctx, userID)
}

func (r *Repository) RemoveUserRole(ctx context.Context, userID, roleID uuid.UUID) (domain.User, error) {
	var role RoleModel
	if err := r.db.WithContext(ctx).First(&role, "id = ?", roleID).Error; err != nil {
		return domain.User{}, mapDBError(err)
	}
	if role.Code == "SUPER_ADMIN" {
		var count int64
		err := r.db.WithContext(ctx).Table("user_roles").
			Joins("JOIN users ON users.id = user_roles.user_id").
			Where("user_roles.role_id = ? AND users.status = ?", roleID, domain.UserActive).Count(&count).Error
		if err != nil {
			return domain.User{}, err
		}
		if count <= 1 {
			return domain.User{}, domain.ErrProtectedResource
		}
	}
	result := r.db.WithContext(ctx).Exec("DELETE FROM user_roles WHERE user_id = ? AND role_id = ?", userID, roleID)
	if result.Error != nil {
		return domain.User{}, result.Error
	}
	return r.GetUserByID(ctx, userID)
}

func (r *Repository) ListRoles(ctx context.Context, keyword string, page, pageSize int) ([]domain.Role, int64, error) {
	query := r.db.WithContext(ctx).Model(&RoleModel{})
	if keyword != "" {
		like := "%" + strings.ToLower(keyword) + "%"
		query = query.Where("LOWER(code) LIKE ? OR LOWER(name) LIKE ?", like, like)
	}
	var total int64
	if err := query.Count(&total).Error; err != nil {
		return nil, 0, err
	}
	var models []RoleModel
	err := query.Preload("Permissions").Order("created_at DESC").
		Offset((page - 1) * pageSize).Limit(pageSize).Find(&models).Error
	result := make([]domain.Role, 0, len(models))
	for _, model := range models {
		result = append(result, toDomainRole(model))
	}
	return result, total, err
}

func (r *Repository) GetRole(ctx context.Context, id uuid.UUID) (domain.Role, error) {
	var model RoleModel
	err := r.db.WithContext(ctx).Preload("Permissions").First(&model, "id = ?", id).Error
	return toDomainRole(model), mapDBError(err)
}

func (r *Repository) CreateRole(ctx context.Context, role domain.Role) (domain.Role, error) {
	model := RoleModel{
		ID: role.ID, Code: role.Code, Name: role.Name, Description: role.Description, System: role.System,
	}
	if err := r.db.WithContext(ctx).Create(&model).Error; err != nil {
		return domain.Role{}, mapDBError(err)
	}
	return r.GetRole(ctx, model.ID)
}

func (r *Repository) UpdateRole(ctx context.Context, id uuid.UUID, name, description string) (domain.Role, error) {
	result := r.db.WithContext(ctx).Model(&RoleModel{}).Where("id = ?", id).
		Updates(map[string]any{"name": name, "description": description})
	if result.Error != nil {
		return domain.Role{}, result.Error
	}
	if result.RowsAffected == 0 {
		return domain.Role{}, domain.ErrNotFound
	}
	return r.GetRole(ctx, id)
}

func (r *Repository) DeleteRole(ctx context.Context, id uuid.UUID) error {
	var model RoleModel
	if err := r.db.WithContext(ctx).First(&model, "id = ?", id).Error; err != nil {
		return mapDBError(err)
	}
	if model.System {
		return domain.ErrProtectedResource
	}
	var count int64
	if err := r.db.WithContext(ctx).Table("user_roles").Where("role_id = ?", id).Count(&count).Error; err != nil {
		return err
	}
	if count > 0 {
		return domain.ErrConflict
	}
	return mapDBError(r.db.WithContext(ctx).Delete(&model).Error)
}

func (r *Repository) AddRolePermission(ctx context.Context, roleID, permissionID uuid.UUID) (domain.Role, error) {
	var role RoleModel
	var permission PermissionModel
	if err := r.db.WithContext(ctx).First(&role, "id = ?", roleID).Error; err != nil {
		return domain.Role{}, mapDBError(err)
	}
	if err := r.db.WithContext(ctx).First(&permission, "id = ?", permissionID).Error; err != nil {
		return domain.Role{}, mapDBError(err)
	}
	if err := r.db.WithContext(ctx).Model(&role).Association("Permissions").Append(&permission); err != nil {
		return domain.Role{}, mapDBError(err)
	}
	return r.GetRole(ctx, roleID)
}

func (r *Repository) RemoveRolePermission(ctx context.Context, roleID, permissionID uuid.UUID) (domain.Role, error) {
	var role RoleModel
	if err := r.db.WithContext(ctx).First(&role, "id = ?", roleID).Error; err != nil {
		return domain.Role{}, mapDBError(err)
	}
	if role.Code == "SUPER_ADMIN" {
		return domain.Role{}, domain.ErrProtectedResource
	}
	var permission PermissionModel
	if err := r.db.WithContext(ctx).First(&permission, "id = ?", permissionID).Error; err != nil {
		return domain.Role{}, mapDBError(err)
	}
	result := r.db.WithContext(ctx).Exec(
		"DELETE FROM role_permissions WHERE role_id = ? AND permission_id = ?", roleID, permissionID,
	)
	if result.Error != nil {
		return domain.Role{}, result.Error
	}
	return r.GetRole(ctx, roleID)
}

func (r *Repository) ListPermissions(ctx context.Context, keyword string, page, pageSize int) ([]domain.Permission, int64, error) {
	query := r.db.WithContext(ctx).Model(&PermissionModel{})
	if keyword != "" {
		like := "%" + strings.ToLower(keyword) + "%"
		query = query.Where("LOWER(code) LIKE ? OR LOWER(name) LIKE ?", like, like)
	}
	var total int64
	if err := query.Count(&total).Error; err != nil {
		return nil, 0, err
	}
	var models []PermissionModel
	err := query.Order("created_at DESC").Offset((page - 1) * pageSize).Limit(pageSize).Find(&models).Error
	result := make([]domain.Permission, 0, len(models))
	for _, model := range models {
		result = append(result, toDomainPermission(model))
	}
	return result, total, err
}

func (r *Repository) GetPermission(ctx context.Context, id uuid.UUID) (domain.Permission, error) {
	var model PermissionModel
	err := r.db.WithContext(ctx).First(&model, "id = ?", id).Error
	return toDomainPermission(model), mapDBError(err)
}

func (r *Repository) CreatePermission(ctx context.Context, permission domain.Permission) (domain.Permission, error) {
	err := r.db.WithContext(ctx).Transaction(func(tx *gorm.DB) error {
		model := PermissionModel{
			ID: permission.ID, Code: permission.Code, Name: permission.Name,
			Description: permission.Description, System: permission.System,
		}
		if err := tx.Create(&model).Error; err != nil {
			return err
		}
		var superAdmin RoleModel
		if err := tx.Where("code = ?", "SUPER_ADMIN").First(&superAdmin).Error; err != nil {
			return err
		}
		return tx.Model(&superAdmin).Association("Permissions").Append(&model)
	})
	if err != nil {
		return domain.Permission{}, mapDBError(err)
	}
	return r.GetPermission(ctx, permission.ID)
}

func (r *Repository) UpdatePermission(ctx context.Context, id uuid.UUID, name, description string) (domain.Permission, error) {
	result := r.db.WithContext(ctx).Model(&PermissionModel{}).Where("id = ?", id).
		Updates(map[string]any{"name": name, "description": description})
	if result.Error != nil {
		return domain.Permission{}, result.Error
	}
	if result.RowsAffected == 0 {
		return domain.Permission{}, domain.ErrNotFound
	}
	return r.GetPermission(ctx, id)
}

func (r *Repository) DeletePermission(ctx context.Context, id uuid.UUID) error {
	return mapDBError(r.db.WithContext(ctx).Transaction(func(tx *gorm.DB) error {
		var model PermissionModel
		if err := tx.First(&model, "id = ?", id).Error; err != nil {
			return err
		}
		if model.System {
			return domain.ErrProtectedResource
		}
		var count int64
		if err := tx.Table("role_permissions rp").
			Joins("JOIN roles r ON r.id = rp.role_id").
			Where("rp.permission_id = ? AND r.code <> ?", id, "SUPER_ADMIN").Count(&count).Error; err != nil {
			return err
		}
		if count > 0 {
			return domain.ErrConflict
		}
		if err := tx.Exec("DELETE FROM role_permissions WHERE permission_id = ?", id).Error; err != nil {
			return err
		}
		return tx.Delete(&model).Error
	}))
}

func (r *Repository) Bootstrap(ctx context.Context, email, fullName, passwordHash string, createAdmin bool) error {
	permissions := []PermissionModel{
		{ID: uuid.New(), Code: "IAM_USER_READ", Name: "Read users", System: true},
		{ID: uuid.New(), Code: "IAM_USER_CREATE", Name: "Create users", System: true},
		{ID: uuid.New(), Code: "IAM_USER_UPDATE", Name: "Update users", System: true},
		{ID: uuid.New(), Code: "IAM_ROLE_READ", Name: "Read roles", System: true},
		{ID: uuid.New(), Code: "IAM_ROLE_CREATE", Name: "Create roles", System: true},
		{ID: uuid.New(), Code: "IAM_ROLE_UPDATE", Name: "Update roles", System: true},
		{ID: uuid.New(), Code: "IAM_ROLE_DELETE", Name: "Delete roles", System: true},
		{ID: uuid.New(), Code: "IAM_PERMISSION_READ", Name: "Read permissions", System: true},
		{ID: uuid.New(), Code: "IAM_PERMISSION_CREATE", Name: "Create permissions", System: true},
		{ID: uuid.New(), Code: "IAM_PERMISSION_UPDATE", Name: "Update permissions", System: true},
		{ID: uuid.New(), Code: "IAM_PERMISSION_DELETE", Name: "Delete permissions", System: true},
	}
	return r.db.WithContext(ctx).Transaction(func(tx *gorm.DB) error {
		for index := range permissions {
			if err := tx.Clauses(clause.OnConflict{
				Columns:   []clause.Column{{Name: "code"}},
				DoUpdates: clause.Assignments(map[string]any{"name": permissions[index].Name, "system": true}),
			}).Create(&permissions[index]).Error; err != nil {
				return err
			}
		}
		roles := []RoleModel{
			{ID: uuid.New(), Code: "CUSTOMER", Name: "Customer", System: true},
			{ID: uuid.New(), Code: "SUPER_ADMIN", Name: "Super administrator", System: true},
		}
		for index := range roles {
			if err := tx.Clauses(clause.OnConflict{
				Columns:   []clause.Column{{Name: "code"}},
				DoUpdates: clause.Assignments(map[string]any{"name": roles[index].Name, "system": true}),
			}).Create(&roles[index]).Error; err != nil {
				return err
			}
		}
		var superAdmin RoleModel
		if err := tx.Where("code = ?", "SUPER_ADMIN").First(&superAdmin).Error; err != nil {
			return err
		}
		var allPermissions []PermissionModel
		if err := tx.Find(&allPermissions).Error; err != nil {
			return err
		}
		if err := tx.Model(&superAdmin).Association("Permissions").Replace(allPermissions); err != nil {
			return err
		}
		if !createAdmin {
			return nil
		}
		var existing UserModel
		err := tx.Where("email = ?", email).First(&existing).Error
		if err == nil {
			return tx.Model(&existing).Association("Roles").Append(&superAdmin)
		}
		if !errors.Is(err, gorm.ErrRecordNotFound) {
			return err
		}
		user := UserModel{
			ID: uuid.New(), Email: email, FullName: fullName,
			PasswordHash: passwordHash, Status: string(domain.UserActive),
		}
		if err := tx.Create(&user).Error; err != nil {
			return err
		}
		return tx.Model(&user).Association("Roles").Append(&superAdmin)
	})
}
