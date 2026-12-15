set dotenv-load

deps:
    docker compose up

full:
    SPRING_PROFILES_ACTIVE=dev docker compose --profile full up --build

live:
    docker compose --profile full --profile live up --build

down:
    docker compose --profile full --profile live down

build *services:
    docker compose --profile full build {{services}}

rebuild *services="backend nginx":
    docker compose --profile full up -d --build {{services}}

be:
    cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=dev

fe:
    npx serve frontend -l 4321

redis:
    docker compose exec -it redis redis-cli

# e.g. just tf plan
tf *args:
    terraform -chdir=infra {{args}}
