set dotenv-load

# Dev
deps:
    docker compose up

be:
    cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=dev

fe:
    npx serve frontend -l 4321

full:
    SPRING_PROFILES_ACTIVE=dev docker compose --profile full up --build

build *services:
    docker compose --profile full build {{services}}

rebuild *services="backend nginx":
    docker compose --profile full up -d --build {{services}}

down:
    docker compose --profile full down

# Deployment
deploy := "docker compose -f compose.yaml -f compose.deploy.yaml"

live:
    {{deploy}} pull
    {{deploy}} up -d

live-logs *services:
    {{deploy}} logs -f {{services}}

live-down:
    {{deploy}} down

# Utils
redis:
    docker compose exec -it redis redis-cli

tf *args:
    terraform -chdir=infra {{args}}
