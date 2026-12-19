# short-urls

[![images](https://github.com/goncalorazevedo/short-urls/actions/workflows/images.yml/badge.svg)](https://github.com/goncalorazevedo/short-urls/actions/workflows/images.yml)
[![test](https://github.com/goncalorazevedo/short-urls/actions/workflows/test.yml/badge.svg?branch=main)](https://github.com/goncalorazevedo/short-urls/actions/workflows/test.yml?query=branch%3Amain)

A self-hosted URL shortener with pronounceable links like `/bakomitu`. Add `+` to a link to see its details. Only allowlisted GitHub accounts can create links, which can have a custom name and can expire after 24 hours.

## Setup

Needs Docker and [just](https://github.com/casey/just).

1. Create a [GitHub OAuth app](https://github.com/settings/developers) with callback `http://localhost:8080/login/oauth2/code/github` (your public URL when live).
2. `cp .env.example .env` and fill in the GitHub values. `ALLOWED_GITHUB_IDS` takes numeric IDs, from `https://api.github.com/users/<username>`.
3. For local runs, remove `PUBLIC_URL` from `.env`.

## Run

```sh
just full   # http://localhost:8080, stop with: just down
```

Without containers for the app (needs Java 21, Maven and Node), in separate terminals:

```sh
just deps  # Redis and Grafana (:3000)
just be    # backend on :8080
just fe    # frontend on :4321
```

## Deploy

Set `PUBLIC_DOMAIN` and `CLOUDFLARE_TUNNEL_TOKEN` in `.env` (tunnel to `http://nginx:8080`, or create it with [Terraform](infra/README.md)), then:

```sh
just live              # pulls the latest images from GHCR
TAG=1.2.0 just live    # or a specific version
just live-down
```

Images are published to GHCR when creating GitHub releases.