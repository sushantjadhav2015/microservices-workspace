.PHONY: up down logs ps test frontend-install frontend-build frontend-dev catalog-dev orders-dev preview-catalog preview-orders e2e

up:
	docker compose up --build -d --wait

down:
	docker compose down

logs:
	docker compose logs -f --tail=100

ps:
	docker compose ps

test:
	mvn -B -ntp -f backend/pom.xml verify

frontend-install:
	npm --prefix frontend ci

frontend-build:
	npm --prefix frontend run build

frontend-dev:
	npm --prefix frontend start

catalog-dev:
	mvn -f backend/catalog-service/pom.xml spring-boot:run

orders-dev:
	mvn -f backend/orders-service/pom.xml spring-boot:run

preview-catalog:
	mvn -f backend/catalog-service/pom.xml spring-boot:test-run -Dspring-boot.run.profiles=test -Dspring-boot.run.arguments=--server.address=127.0.0.1

preview-orders:
	mvn -f backend/orders-service/pom.xml spring-boot:test-run -Dspring-boot.run.profiles=test -Dspring-boot.run.arguments=--server.address=127.0.0.1

e2e:
	npm --prefix frontend run test:e2e