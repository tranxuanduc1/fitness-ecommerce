package main

import (
	"context"
	"errors"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"

	"github.com/duc/fitness-ecommerce/iam-service/internal/application"
	"github.com/duc/fitness-ecommerce/iam-service/internal/auth"
	"github.com/duc/fitness-ecommerce/iam-service/internal/config"
	"github.com/duc/fitness-ecommerce/iam-service/internal/database"
	"github.com/duc/fitness-ecommerce/iam-service/internal/httpapi"
	"github.com/duc/fitness-ecommerce/iam-service/internal/store"
)

func main() {
	cfg, err := config.Load()
	if err != nil {
		slog.Error("load configuration", "error", err)
		os.Exit(1)
	}
	tokenIssuer, err := auth.NewTokenIssuer(
		cfg.JWTPrivateKeyPath, cfg.JWTIssuer, cfg.JWTAudience, cfg.AccessTokenTTL, cfg.JWTClockSkew,
	)
	if err != nil {
		slog.Error("initialize JWT", "error", err)
		os.Exit(1)
	}
	db, sqlDB, err := database.Open(cfg)
	if err != nil {
		slog.Error("initialize database", "error", err)
		os.Exit(1)
	}
	defer sqlDB.Close()
	if cfg.AutoMigrate {
		if err := database.Migrate(sqlDB); err != nil {
			slog.Error("run database migrations", "error", err)
			os.Exit(1)
		}
	}

	repository := store.New(db)
	passwords := auth.DefaultPasswordHasher()
	var bootstrapHash string
	if cfg.BootstrapEnabled {
		bootstrapHash, err = passwords.Hash(context.Background(), cfg.BootstrapPassword)
		if err != nil {
			slog.Error("hash bootstrap password", "error", err)
			os.Exit(1)
		}
	}
	if err := repository.Bootstrap(
		context.Background(), cfg.BootstrapEmail, cfg.BootstrapFullName, bootstrapHash, cfg.BootstrapEnabled,
	); err != nil {
		slog.Error("bootstrap IAM data", "error", err)
		os.Exit(1)
	}

	service := application.NewService(repository, passwords, tokenIssuer, cfg.RefreshTokenTTL)
	router := httpapi.NewRouter(service, tokenIssuer, cfg.CORSAllowedOrigins, sqlDB.PingContext)
	server := &http.Server{
		Addr: cfg.ServerAddress, Handler: router,
		ReadHeaderTimeout: 5 * time.Second, ReadTimeout: 15 * time.Second,
		WriteTimeout: 30 * time.Second, IdleTimeout: 60 * time.Second,
	}

	go func() {
		slog.Info("IAM service listening", "address", cfg.ServerAddress, "environment", cfg.Environment)
		if err := server.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
			slog.Error("HTTP server stopped unexpectedly", "error", err)
			os.Exit(1)
		}
	}()

	stop := make(chan os.Signal, 1)
	signal.Notify(stop, syscall.SIGINT, syscall.SIGTERM)
	<-stop
	ctx, cancel := context.WithTimeout(context.Background(), 10*time.Second)
	defer cancel()
	if err := server.Shutdown(ctx); err != nil {
		slog.Error("graceful shutdown failed", "error", err)
	}
}
