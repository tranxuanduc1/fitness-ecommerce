package application

import (
	"context"
	"crypto/rand"
	"crypto/rsa"
	"crypto/x509"
	"encoding/pem"
	"errors"
	"os"
	"path/filepath"
	"testing"
	"time"

	"github.com/duc/fitness-ecommerce/iam-service/internal/auth"
	"github.com/duc/fitness-ecommerce/iam-service/internal/domain"
	"github.com/google/uuid"
)

type fakeStore struct {
	user         domain.User
	createdRoles []string
	session      domain.RefreshSession
}

func (f *fakeStore) GetUserByEmail(context.Context, string) (domain.User, error) {
	if f.user.ID == uuid.Nil {
		return domain.User{}, domain.ErrNotFound
	}
	return f.user, nil
}
func (f *fakeStore) GetUserByID(context.Context, uuid.UUID) (domain.User, error) {
	return f.user, nil
}
func (f *fakeStore) CreateUserWithSession(_ context.Context, user domain.User, roles []string, session domain.RefreshSession) (domain.User, error) {
	user.Roles = []domain.Role{{Code: roles[0]}}
	f.user, f.createdRoles, f.session = user, roles, session
	return user, nil
}
func (f *fakeStore) CreateUser(_ context.Context, user domain.User, roles []string) (domain.User, error) {
	f.user, f.createdRoles = user, roles
	return user, nil
}
func (f *fakeStore) CreateSession(_ context.Context, session domain.RefreshSession) error {
	f.session = session
	return nil
}
func (f *fakeStore) RotateSession(context.Context, string, domain.RefreshSession) (domain.User, error) {
	return f.user, nil
}
func (f *fakeStore) RevokeSession(context.Context, string) error { return nil }
func (f *fakeStore) ListUsers(context.Context, string, string, int, int) ([]domain.User, int64, error) {
	return nil, 0, nil
}
func (f *fakeStore) UpdateUserStatus(context.Context, uuid.UUID, domain.UserStatus) (domain.User, error) {
	return f.user, nil
}
func (f *fakeStore) AddUserRole(context.Context, uuid.UUID, uuid.UUID) (domain.User, error) {
	return f.user, nil
}
func (f *fakeStore) RemoveUserRole(context.Context, uuid.UUID, uuid.UUID) (domain.User, error) {
	return f.user, nil
}
func (f *fakeStore) ListRoles(context.Context, string, int, int) ([]domain.Role, int64, error) {
	return nil, 0, nil
}
func (f *fakeStore) GetRole(context.Context, uuid.UUID) (domain.Role, error) {
	return domain.Role{}, nil
}
func (f *fakeStore) CreateRole(context.Context, domain.Role) (domain.Role, error) {
	return domain.Role{}, nil
}
func (f *fakeStore) UpdateRole(context.Context, uuid.UUID, string, string) (domain.Role, error) {
	return domain.Role{}, nil
}
func (f *fakeStore) DeleteRole(context.Context, uuid.UUID) error { return nil }
func (f *fakeStore) AddRolePermission(context.Context, uuid.UUID, uuid.UUID) (domain.Role, error) {
	return domain.Role{}, nil
}
func (f *fakeStore) RemoveRolePermission(context.Context, uuid.UUID, uuid.UUID) (domain.Role, error) {
	return domain.Role{}, nil
}
func (f *fakeStore) ListPermissions(context.Context, string, int, int) ([]domain.Permission, int64, error) {
	return nil, 0, nil
}
func (f *fakeStore) GetPermission(context.Context, uuid.UUID) (domain.Permission, error) {
	return domain.Permission{}, nil
}
func (f *fakeStore) CreatePermission(context.Context, domain.Permission) (domain.Permission, error) {
	return domain.Permission{}, nil
}
func (f *fakeStore) UpdatePermission(context.Context, uuid.UUID, string, string) (domain.Permission, error) {
	return domain.Permission{}, nil
}
func (f *fakeStore) DeletePermission(context.Context, uuid.UUID) error { return nil }

func testService(t *testing.T, store Store) (*Service, auth.PasswordHasher) {
	t.Helper()
	key, err := rsa.GenerateKey(rand.Reader, 2048)
	if err != nil {
		t.Fatal(err)
	}
	encoded, err := x509.MarshalPKCS8PrivateKey(key)
	if err != nil {
		t.Fatal(err)
	}
	path := filepath.Join(t.TempDir(), "private.pem")
	if err := os.WriteFile(path, pem.EncodeToMemory(&pem.Block{Type: "PRIVATE KEY", Bytes: encoded}), 0o600); err != nil {
		t.Fatal(err)
	}
	issuer, err := auth.NewTokenIssuer(path, "issuer", "audience", time.Minute, 0)
	if err != nil {
		t.Fatal(err)
	}
	hasher := auth.PasswordHasher{Memory: 8 * 1024, Iterations: 1, Parallelism: 1, SaltLength: 16, KeyLength: 32}
	return NewService(store, hasher, issuer, time.Hour), hasher
}

func TestRegisterNormalizesEmailAndAssignsCustomer(t *testing.T) {
	store := &fakeStore{}
	service, _ := testService(t, store)
	result, err := service.Register(context.Background(), "  DUC@Example.COM ", "Duc", "password123")
	if err != nil {
		t.Fatalf("Register() error = %v", err)
	}
	if result.User.Email != "duc@example.com" {
		t.Fatalf("email = %q", result.User.Email)
	}
	if len(store.createdRoles) != 1 || store.createdRoles[0] != "CUSTOMER" {
		t.Fatalf("roles = %#v", store.createdRoles)
	}
	if result.AccessToken == "" || result.RefreshToken == "" || store.session.TokenHash == result.RefreshToken {
		t.Fatal("register did not create a safe token pair")
	}
}

func TestLoginRejectsDisabledUser(t *testing.T) {
	store := &fakeStore{}
	service, hasher := testService(t, store)
	hash, err := hasher.Hash(context.Background(), "password123")
	if err != nil {
		t.Fatal(err)
	}
	store.user = domain.User{
		ID: uuid.New(), Email: "duc@example.com", PasswordHash: hash, Status: domain.UserDisabled,
	}
	_, err = service.Login(context.Background(), store.user.Email, "password123")
	if !errors.Is(err, domain.ErrUnauthorized) {
		t.Fatalf("Login() error = %v, want unauthorized", err)
	}
	if store.session.ID != uuid.Nil {
		t.Fatal("disabled login created a refresh session")
	}
}

func TestLoginDoesNotRevealUnknownEmail(t *testing.T) {
	store := &fakeStore{}
	service, _ := testService(t, store)
	_, err := service.Login(context.Background(), "missing@example.com", "password123")
	if !errors.Is(err, domain.ErrInvalidCredentials) {
		t.Fatalf("Login() error = %v, want invalid credentials", err)
	}
}
