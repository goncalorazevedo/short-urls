set dotenv-load

deps:
    docker-compose up

full:
    docker-compose --profile full up --build

live:
    docker-compose --profile full --profile live up --build

build *services:
    docker-compose --profile full build {{services}}

rebuild *services="backend frontend":
    docker-compose --profile full up -d --build {{services}}

be:
    cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=dev

fe:
    npx serve frontend -l 1111
