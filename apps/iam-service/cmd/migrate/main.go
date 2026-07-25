package main

import (
	"log/slog"
	"os"

	"github.com/duc/fitness-ecommerce/iam-service/internal/config"
	"github.com/duc/fitness-ecommerce/iam-service/internal/database"
)

func main() {
	cfg, err := config.Load()
	if err != nil {
		slog.Error("load configuration", "error", err)
		os.Exit(1)
	}
	_, sqlDB, err := database.Open(cfg)
	if err != nil {
		slog.Error("open database", "error", err)
		os.Exit(1)
	}
	defer sqlDB.Close()
	if err := database.Migrate(sqlDB); err != nil {
		slog.Error("run migrations", "error", err)
		os.Exit(1)
	}
}
