package auth

import (
	"context"
	"crypto/rand"
	"crypto/rsa"
	"crypto/x509"
	"encoding/pem"
	"os"
	"path/filepath"
	"testing"
	"time"

	"github.com/duc/fitness-ecommerce/iam-service/internal/domain"
	"github.com/google/uuid"
)

func TestPasswordHasherRoundTrip(t *testing.T) {
	hasher := PasswordHasher{Memory: 8 * 1024, Iterations: 1, Parallelism: 1, SaltLength: 16, KeyLength: 32}
	encoded, err := hasher.Hash(context.Background(), "correct horse battery staple")
	if err != nil {
		t.Fatalf("Hash() error = %v", err)
	}
	if !hasher.Verify(context.Background(), "correct horse battery staple", encoded) {
		t.Fatal("Verify() rejected the correct password")
	}
	if hasher.Verify(context.Background(), "wrong password", encoded) {
		t.Fatal("Verify() accepted an incorrect password")
	}
	if hasher.Verify(context.Background(), "password", "invalid") {
		t.Fatal("Verify() accepted an invalid encoded hash")
	}
}

func TestRefreshTokenUsesHash(t *testing.T) {
	plain, hash, err := NewRefreshToken()
	if err != nil {
		t.Fatalf("NewRefreshToken() error = %v", err)
	}
	if plain == "" || hash == "" || plain == hash {
		t.Fatalf("unexpected refresh values: plain=%q hash=%q", plain, hash)
	}
	if HashRefreshToken(plain) != hash {
		t.Fatal("refresh hash is not deterministic")
	}
}

func TestTokenIssuerRoundTrip(t *testing.T) {
	key, err := rsa.GenerateKey(rand.Reader, 2048)
	if err != nil {
		t.Fatalf("GenerateKey() error = %v", err)
	}
	encoded, err := x509.MarshalPKCS8PrivateKey(key)
	if err != nil {
		t.Fatalf("MarshalPKCS8PrivateKey() error = %v", err)
	}
	path := filepath.Join(t.TempDir(), "private.pem")
	if err := os.WriteFile(path, pem.EncodeToMemory(&pem.Block{Type: "PRIVATE KEY", Bytes: encoded}), 0o600); err != nil {
		t.Fatalf("WriteFile() error = %v", err)
	}
	issuer, err := NewTokenIssuer(path, "test-issuer", "test-audience", time.Minute, 0)
	if err != nil {
		t.Fatalf("NewTokenIssuer() error = %v", err)
	}
	userID := uuid.New()
	raw, _, err := issuer.Issue(domain.User{
		ID: userID, Status: domain.UserActive,
		Roles: []domain.Role{{
			Code:        "ADMIN",
			Permissions: []domain.Permission{{Code: "IAM_USER_READ"}},
		}},
	})
	if err != nil {
		t.Fatalf("Issue() error = %v", err)
	}
	claims, err := issuer.Parse(raw)
	if err != nil {
		t.Fatalf("Parse() error = %v", err)
	}
	if claims.Subject != userID.String() || len(claims.Roles) != 1 || claims.Roles[0] != "ADMIN" {
		t.Fatalf("unexpected claims: %#v", claims)
	}
	if len(claims.Permissions) != 1 || claims.Permissions[0] != "IAM_USER_READ" {
		t.Fatalf("unexpected permission claims: %#v", claims.Permissions)
	}
}
