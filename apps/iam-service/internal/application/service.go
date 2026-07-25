package application

import (
	"context"
	"net/mail"
	"strings"
	"time"

	"github.com/duc/fitness-ecommerce/iam-service/internal/auth"
	"github.com/duc/fitness-ecommerce/iam-service/internal/domain"
	"github.com/google/uuid"
)

type Store interface {
	GetUserByEmail(context.Context, string) (domain.User, error)
	GetUserByID(context.Context, uuid.UUID) (domain.User, error)
	CreateUserWithSession(context.Context, domain.User, []string, domain.RefreshSession) (domain.User, error)
	CreateUser(context.Context, domain.User, []string) (domain.User, error)
	CreateSession(context.Context, domain.RefreshSession) error
	RotateSession(context.Context, string, domain.RefreshSession) (domain.User, error)
	RevokeSession(context.Context, string) error
	ListUsers(context.Context, string, string, int, int) ([]domain.User, int64, error)
	UpdateUserStatus(context.Context, uuid.UUID, domain.UserStatus) (domain.User, error)
	AddUserRole(context.Context, uuid.UUID, uuid.UUID) (domain.User, error)
	RemoveUserRole(context.Context, uuid.UUID, uuid.UUID) (domain.User, error)

	ListRoles(context.Context, string, int, int) ([]domain.Role, int64, error)
	GetRole(context.Context, uuid.UUID) (domain.Role, error)
	CreateRole(context.Context, domain.Role) (domain.Role, error)
	UpdateRole(context.Context, uuid.UUID, string, string) (domain.Role, error)
	DeleteRole(context.Context, uuid.UUID) error
	AddRolePermission(context.Context, uuid.UUID, uuid.UUID) (domain.Role, error)
	RemoveRolePermission(context.Context, uuid.UUID, uuid.UUID) (domain.Role, error)

	ListPermissions(context.Context, string, int, int) ([]domain.Permission, int64, error)
	GetPermission(context.Context, uuid.UUID) (domain.Permission, error)
	CreatePermission(context.Context, domain.Permission) (domain.Permission, error)
	UpdatePermission(context.Context, uuid.UUID, string, string) (domain.Permission, error)
	DeletePermission(context.Context, uuid.UUID) error
}

type Service struct {
	store      Store
	passwords  auth.PasswordHasher
	tokens     *auth.TokenIssuer
	refreshTTL time.Duration
	now        func() time.Time
}

type TokenResult struct {
	AccessToken      string
	RefreshToken     string
	ExpiresInSeconds int64
	User             domain.User
}

func NewService(store Store, passwords auth.PasswordHasher, tokens *auth.TokenIssuer, refreshTTL time.Duration) *Service {
	return &Service{store: store, passwords: passwords, tokens: tokens, refreshTTL: refreshTTL, now: time.Now}
}

func normalizeEmail(value string) (string, error) {
	value = strings.ToLower(strings.TrimSpace(value))
	parsed, err := mail.ParseAddress(value)
	if err != nil || parsed.Address != value || len(value) > 255 {
		return "", domain.ErrValidation
	}
	return value, nil
}

func validatePassword(value string) error {
	length := len([]rune(value))
	if length < 8 || length > 72 {
		return domain.ErrValidation
	}
	return nil
}

func validateName(value string) (string, error) {
	value = strings.TrimSpace(value)
	if value == "" || len([]rune(value)) > 255 {
		return "", domain.ErrValidation
	}
	return value, nil
}

func normalizeCode(value string) (string, error) {
	value = strings.ToUpper(strings.TrimSpace(value))
	if value == "" || len(value) > 100 {
		return "", domain.ErrValidation
	}
	for _, character := range value {
		if (character < 'A' || character > 'Z') && (character < '0' || character > '9') && character != '_' {
			return "", domain.ErrValidation
		}
	}
	return value, nil
}

func (s *Service) newTokens(user domain.User, sessionID uuid.UUID) (TokenResult, domain.RefreshSession, error) {
	access, expiresAt, err := s.tokens.Issue(user)
	if err != nil {
		return TokenResult{}, domain.RefreshSession{}, err
	}
	plain, hash, err := auth.NewRefreshToken()
	if err != nil {
		return TokenResult{}, domain.RefreshSession{}, err
	}
	now := s.now().UTC()
	session := domain.RefreshSession{
		ID: uuid.New(), UserID: user.ID, SessionID: sessionID,
		TokenHash: hash, ExpiresAt: now.Add(s.refreshTTL),
	}
	return TokenResult{
		AccessToken: access, RefreshToken: plain,
		ExpiresInSeconds: int64(time.Until(expiresAt).Seconds()), User: user,
	}, session, nil
}

func (s *Service) Register(ctx context.Context, email, fullName, password string) (TokenResult, error) {
	email, err := normalizeEmail(email)
	if err != nil {
		return TokenResult{}, err
	}
	fullName, err = validateName(fullName)
	if err != nil {
		return TokenResult{}, err
	}
	if err := validatePassword(password); err != nil {
		return TokenResult{}, err
	}
	hash, err := s.passwords.Hash(ctx, password)
	if err != nil {
		return TokenResult{}, err
	}
	user := domain.User{
		ID: uuid.New(), Email: email, FullName: fullName,
		PasswordHash: hash, Status: domain.UserActive,
		Roles: []domain.Role{{Code: "CUSTOMER"}},
	}
	result, session, err := s.newTokens(user, uuid.New())
	if err != nil {
		return TokenResult{}, err
	}
	created, err := s.store.CreateUserWithSession(ctx, user, []string{"CUSTOMER"}, session)
	if err != nil {
		return TokenResult{}, err
	}
	result.User = created
	// Re-sign so claims reflect the role and permission graph loaded from storage.
	result.AccessToken, _, err = s.tokens.Issue(created)
	return result, err
}

func (s *Service) Login(ctx context.Context, email, password string) (TokenResult, error) {
	email, err := normalizeEmail(email)
	if err != nil {
		return TokenResult{}, domain.ErrInvalidCredentials
	}
	user, err := s.store.GetUserByEmail(ctx, email)
	if err != nil || !s.passwords.Verify(ctx, password, user.PasswordHash) {
		return TokenResult{}, domain.ErrInvalidCredentials
	}
	if user.Status != domain.UserActive {
		return TokenResult{}, domain.ErrUnauthorized
	}
	result, session, err := s.newTokens(user, uuid.New())
	if err != nil {
		return TokenResult{}, err
	}
	if err := s.store.CreateSession(ctx, session); err != nil {
		return TokenResult{}, err
	}
	return result, nil
}

func (s *Service) Refresh(ctx context.Context, raw string) (TokenResult, error) {
	if strings.TrimSpace(raw) == "" {
		return TokenResult{}, domain.ErrInvalidRefreshToken
	}
	plain, hash, err := auth.NewRefreshToken()
	if err != nil {
		return TokenResult{}, err
	}
	replacement := domain.RefreshSession{
		ID: uuid.New(), TokenHash: hash, ExpiresAt: s.now().UTC().Add(s.refreshTTL),
	}
	user, err := s.store.RotateSession(ctx, auth.HashRefreshToken(raw), replacement)
	if err != nil {
		return TokenResult{}, err
	}
	if user.Status != domain.UserActive {
		return TokenResult{}, domain.ErrUnauthorized
	}
	access, expiresAt, err := s.tokens.Issue(user)
	if err != nil {
		return TokenResult{}, err
	}
	return TokenResult{
		AccessToken: access, RefreshToken: plain,
		ExpiresInSeconds: int64(time.Until(expiresAt).Seconds()), User: user,
	}, nil
}

func (s *Service) Logout(ctx context.Context, raw string) error {
	if strings.TrimSpace(raw) == "" {
		return nil
	}
	return s.store.RevokeSession(ctx, auth.HashRefreshToken(raw))
}

func (s *Service) Me(ctx context.Context, userID uuid.UUID) (domain.User, error) {
	user, err := s.store.GetUserByID(ctx, userID)
	if err != nil {
		return domain.User{}, err
	}
	if user.Status != domain.UserActive {
		return domain.User{}, domain.ErrUnauthorized
	}
	return user, nil
}

func (s *Service) CreateUser(ctx context.Context, email, fullName, password string, roleIDs []uuid.UUID) (domain.User, error) {
	email, err := normalizeEmail(email)
	if err != nil {
		return domain.User{}, err
	}
	fullName, err = validateName(fullName)
	if err != nil {
		return domain.User{}, err
	}
	if err := validatePassword(password); err != nil {
		return domain.User{}, err
	}
	hash, err := s.passwords.Hash(ctx, password)
	if err != nil {
		return domain.User{}, err
	}
	user := domain.User{ID: uuid.New(), Email: email, FullName: fullName, PasswordHash: hash, Status: domain.UserActive}
	roleCodes := make([]string, 0, len(roleIDs))
	for _, roleID := range roleIDs {
		role, err := s.store.GetRole(ctx, roleID)
		if err != nil {
			return domain.User{}, err
		}
		roleCodes = append(roleCodes, role.Code)
	}
	if len(roleCodes) == 0 {
		roleCodes = []string{"CUSTOMER"}
	}
	return s.store.CreateUser(ctx, user, roleCodes)
}

func (s *Service) ListUsers(ctx context.Context, keyword, status string, page, pageSize int) ([]domain.User, int64, error) {
	return s.store.ListUsers(ctx, strings.TrimSpace(keyword), strings.ToUpper(strings.TrimSpace(status)), page, pageSize)
}
func (s *Service) GetUser(ctx context.Context, id uuid.UUID) (domain.User, error) {
	return s.store.GetUserByID(ctx, id)
}
func (s *Service) UpdateUserStatus(ctx context.Context, id uuid.UUID, status domain.UserStatus) (domain.User, error) {
	if status != domain.UserActive && status != domain.UserDisabled {
		return domain.User{}, domain.ErrValidation
	}
	return s.store.UpdateUserStatus(ctx, id, status)
}
func (s *Service) AddUserRole(ctx context.Context, userID, roleID uuid.UUID) (domain.User, error) {
	return s.store.AddUserRole(ctx, userID, roleID)
}
func (s *Service) RemoveUserRole(ctx context.Context, userID, roleID uuid.UUID) (domain.User, error) {
	return s.store.RemoveUserRole(ctx, userID, roleID)
}

func (s *Service) ListRoles(ctx context.Context, keyword string, page, pageSize int) ([]domain.Role, int64, error) {
	return s.store.ListRoles(ctx, strings.TrimSpace(keyword), page, pageSize)
}
func (s *Service) GetRole(ctx context.Context, id uuid.UUID) (domain.Role, error) {
	return s.store.GetRole(ctx, id)
}
func (s *Service) CreateRole(ctx context.Context, code, name, description string) (domain.Role, error) {
	code, err := normalizeCode(code)
	if err != nil {
		return domain.Role{}, err
	}
	name, err = validateName(name)
	if err != nil {
		return domain.Role{}, err
	}
	return s.store.CreateRole(ctx, domain.Role{ID: uuid.New(), Code: code, Name: name, Description: strings.TrimSpace(description)})
}
func (s *Service) UpdateRole(ctx context.Context, id uuid.UUID, name, description string) (domain.Role, error) {
	name, err := validateName(name)
	if err != nil {
		return domain.Role{}, err
	}
	return s.store.UpdateRole(ctx, id, name, strings.TrimSpace(description))
}
func (s *Service) DeleteRole(ctx context.Context, id uuid.UUID) error {
	return s.store.DeleteRole(ctx, id)
}
func (s *Service) AddRolePermission(ctx context.Context, roleID, permissionID uuid.UUID) (domain.Role, error) {
	return s.store.AddRolePermission(ctx, roleID, permissionID)
}
func (s *Service) RemoveRolePermission(ctx context.Context, roleID, permissionID uuid.UUID) (domain.Role, error) {
	return s.store.RemoveRolePermission(ctx, roleID, permissionID)
}

func (s *Service) ListPermissions(ctx context.Context, keyword string, page, pageSize int) ([]domain.Permission, int64, error) {
	return s.store.ListPermissions(ctx, strings.TrimSpace(keyword), page, pageSize)
}
func (s *Service) GetPermission(ctx context.Context, id uuid.UUID) (domain.Permission, error) {
	return s.store.GetPermission(ctx, id)
}
func (s *Service) CreatePermission(ctx context.Context, code, name, description string) (domain.Permission, error) {
	code, err := normalizeCode(code)
	if err != nil {
		return domain.Permission{}, err
	}
	name, err = validateName(name)
	if err != nil {
		return domain.Permission{}, err
	}
	return s.store.CreatePermission(ctx, domain.Permission{
		ID: uuid.New(), Code: code, Name: name, Description: strings.TrimSpace(description),
	})
}
func (s *Service) UpdatePermission(ctx context.Context, id uuid.UUID, name, description string) (domain.Permission, error) {
	name, err := validateName(name)
	if err != nil {
		return domain.Permission{}, err
	}
	return s.store.UpdatePermission(ctx, id, name, strings.TrimSpace(description))
}
func (s *Service) DeletePermission(ctx context.Context, id uuid.UUID) error {
	return s.store.DeletePermission(ctx, id)
}
