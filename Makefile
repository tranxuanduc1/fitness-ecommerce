.PHONY: iam-dev iam-test iam-build iam-up iam-logs iam-stop iam-keygen commerce-core-dev order-payment-dev message-broker-start message-broker-stop data-start data-stop commerce-core-build commerce-core-test commerce-core-up commerce-core-restart commerce-core-logs commerce-core-stop build-commerce-core up-commerce-core restart-commerce-core logs-commerce-core stop-commerce-core dev

JAVA_HOME := /usr/lib/jvm/java-21-openjdk
SPRING_DATASOURCE_URL := jdbc:postgresql://localhost:5432/commerce_core_db
COMPOSE_FILE := infra/docker-compose/docker-compose.yml

iam-keygen:
	openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out apps/iam-service/keys/private.pem
	openssl rsa -pubout -in apps/iam-service/keys/private.pem -out apps/iam-service/keys/public.pem
	chmod 600 apps/iam-service/keys/private.pem

iam-dev:
	cd apps/iam-service && go run ./cmd/api

iam-test:
	cd apps/iam-service && go test ./...

iam-build:
	docker build -t fitness-ecommerce/iam-service:local apps/iam-service

iam-up:
	docker compose -f $(COMPOSE_FILE) --profile iam up -d iam-service

iam-logs:
	docker compose -f $(COMPOSE_FILE) --profile iam logs -f iam-service

iam-stop:
	docker compose -f $(COMPOSE_FILE) --profile iam stop iam-service

data-start:
	docker compose -f infra/docker-compose/docker-compose.yml start postgres adminer

data-stop:
	docker compose -f infra/docker-compose/docker-compose.yml stop postgres adminer

message-broker-stop:
	docker compose -f infra/docker-compose/docker-compose.yml stop redis rabbitmq
message-broker-start:
	docker compose -f infra/docker-compose/docker-compose.yml start redis rabbitmq

commerce-core-test:
	cd apps/commerce-core-service && set -a && . ./.env && set +a && JAVA_HOME=$(JAVA_HOME) ./gradlew clean test --no-daemon

commerce-core-dev:
	cd apps/commerce-core-service && set -a && . ./.env && set +a && JAVA_HOME=$(JAVA_HOME) ./gradlew bootRun --no-daemon

order-payment-dev:
	cd apps/order-payment-service && set -a && . ./.env && set +a && JAVA_HOME=$(JAVA_HOME) ./gradlew bootRun --no-daemon

commerce-core-build:
	docker compose -f $(COMPOSE_FILE) build commerce-core-service

commerce-core-up:
	docker compose -f $(COMPOSE_FILE) up -d commerce-core-service

commerce-core-restart:
	docker compose -f $(COMPOSE_FILE) restart commerce-core-service

commerce-core-logs:
	docker compose -f $(COMPOSE_FILE) logs -f commerce-core-service

commerce-core-stop:
	docker compose -f $(COMPOSE_FILE) stop commerce-core-service

build-commerce-core: commerce-core-build

up-commerce-core: commerce-core-up

restart-commerce-core: commerce-core-restart

logs-commerce-core: commerce-core-logs

dev: commerce-core-dev
