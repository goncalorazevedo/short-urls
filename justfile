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

# Deployment
deploy := "docker compose -f compose.yaml -f compose.deploy.yaml"

live:
    {{deploy}} pull
    {{deploy}} up

down:
    docker compose --profile full down

live-down:
    {{deploy}} down

# Utils
redis:
    docker compose exec -it redis redis-cli

tf *args:
    terraform -chdir=infra {{args}}
