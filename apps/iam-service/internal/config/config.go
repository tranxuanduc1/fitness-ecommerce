package config

import (
	"fmt"
	"os"
	"strconv"
	"strings"
	"time"
)

type Config struct {
	Environment         string
	ServerAddress       string
	DatabaseURL         string
	DatabaseMaxOpen     int
	DatabaseMaxIdle     int
	DatabaseMaxLifetime time.Duration
	AutoMigrate         bool
	JWTPrivateKeyPath   string
	JWTIssuer           string
	JWTAudience         string
	AccessTokenTTL      time.Duration
	JWTClockSkew        time.Duration
	RefreshTokenTTL     time.Duration
	CORSAllowedOrigins  []string
	BootstrapEnabled    bool
	BootstrapEmail      string
	BootstrapPassword   string
	BootstrapFullName   string
}

func Load() (Config, error) {
	cfg := Config{
		Environment:         env("APP_ENV", "development"),
		ServerAddress:       env("SERVER_ADDRESS", ":8083"),
		DatabaseURL:         env("DATABASE_URL", "postgres://postgres:postgres@localhost:5432/auth_iam_db?sslmode=disable"),
		DatabaseMaxOpen:     envInt("DATABASE_MAX_OPEN_CONNECTIONS", 20),
		DatabaseMaxIdle:     envInt("DATABASE_MAX_IDLE_CONNECTIONS", 10),
		DatabaseMaxLifetime: envDuration("DATABASE_CONNECTION_MAX_LIFETIME", 30*time.Minute),
		AutoMigrate:         envBool("DATABASE_MIGRATE_ON_START", true),
		JWTPrivateKeyPath:   env("JWT_PRIVATE_KEY_PATH", "keys/private.pem"),
		JWTIssuer:           env("JWT_ISSUER", "fitness-ecommerce-iam"),
		JWTAudience:         env("JWT_AUDIENCE", "fitness-ecommerce"),
		AccessTokenTTL:      envDuration("JWT_ACCESS_TOKEN_TTL", 15*time.Minute),
		JWTClockSkew:        envDuration("JWT_CLOCK_SKEW", 30*time.Second),
		RefreshTokenTTL:     envDuration("REFRESH_TOKEN_TTL", 30*24*time.Hour),
		CORSAllowedOrigins:  splitCSV(env("CORS_ALLOWED_ORIGINS", "http://localhost:8000,http://localhost:5173")),
		BootstrapEnabled:    envBool("BOOTSTRAP_SUPER_ADMIN_ENABLED", false),
		BootstrapEmail:      strings.TrimSpace(strings.ToLower(os.Getenv("BOOTSTRAP_SUPER_ADMIN_EMAIL"))),
		BootstrapPassword:   os.Getenv("BOOTSTRAP_SUPER_ADMIN_PASSWORD"),
		BootstrapFullName:   env("BOOTSTRAP_SUPER_ADMIN_FULL_NAME", "Super Admin"),
	}
	if cfg.JWTIssuer == "" || cfg.JWTAudience == "" {
		return Config{}, fmt.Errorf("JWT_ISSUER and JWT_AUDIENCE must not be empty")
	}
	if cfg.AccessTokenTTL <= 0 || cfg.RefreshTokenTTL <= 0 || cfg.JWTClockSkew < 0 {
		return Config{}, fmt.Errorf("token TTL values must be positive")
	}
	if cfg.BootstrapEnabled && (cfg.BootstrapEmail == "" || len(cfg.BootstrapPassword) < 8) {
		return Config{}, fmt.Errorf("bootstrap super admin requires an email and password of at least 8 characters")
	}
	return cfg, nil
}

func env(key, fallback string) string {
	if value := strings.TrimSpace(os.Getenv(key)); value != "" {
		return value
	}
	return fallback
}

func envBool(key string, fallback bool) bool {
	value := strings.TrimSpace(os.Getenv(key))
	if value == "" {
		return fallback
	}
	parsed, err := strconv.ParseBool(value)
	if err != nil {
		return fallback
	}
	return parsed
}

func envInt(key string, fallback int) int {
	value := strings.TrimSpace(os.Getenv(key))
	if value == "" {
		return fallback
	}
	parsed, err := strconv.Atoi(value)
	if err != nil {
		return fallback
	}
	return parsed
}

func envDuration(key string, fallback time.Duration) time.Duration {
	value := strings.TrimSpace(os.Getenv(key))
	if value == "" {
		return fallback
	}
	parsed, err := time.ParseDuration(value)
	if err != nil {
		return fallback
	}
	return parsed
}

func splitCSV(value string) []string {
	result := make([]string, 0)
	for _, part := range strings.Split(value, ",") {
		if trimmed := strings.TrimSpace(part); trimmed != "" {
			result = append(result, trimmed)
		}
	}
	return result
}
