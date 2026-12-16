# Contributing

Thanks for your interest in improving the Enterprise Retail Intelligence
Platform.

## Ground Rules

- All work happens on feature branches; open a pull request against `main`.
- Keep pull requests focused: one logical change per PR.
- Never commit secrets, credentials, `.env` files, or generated artifacts
  (`dist/`, `target/`, `.next/`, `__pycache__/`, logs, screenshots).
- Follow the existing code style in each package. Formatting is enforced by
  Prettier (frontend), Spotless-compatible Java conventions (backend), and
  Ruff (Python).

## Development Setup

```bash
# Infrastructure (PostgreSQL, Redis, RabbitMQ, Keycloak)
cp infrastructure/docker/.env.example infrastructure/docker/.env
# edit infrastructure/docker/.env with your secrets
docker compose -f infrastructure/docker/docker-compose.yml up -d

# Backend (Java 21, Maven)
cd backend/retail-platform && mvn spring-boot:run

# AI service (Python 3.11+)
cd ai-service/app && pip install -e '.[dev]' && uvicorn app.main:app --reload

# Frontend (Node 22+)
cd frontend/web-app && npm install && npm run dev
```

## Before You Push

Run the same checks CI runs:

```bash
# Frontend (repeat for corporate-website and shopmart)
npm run lint
npm run type-check
npm test

# Backend
mvn -B test

# AI service
cd ai-service/app && ruff check . && pytest
```

## Pull Request Checklist

- [ ] Builds and tests pass locally
- [ ] No new lint/type errors
- [ ] Database changes added as Flyway migrations with unique versions
      (never reuse an existing `V<n>__` version number)
- [ ] Secrets and credentials are environment variables only
- [ ] Documentation updated where behaviour changed

## Commit Messages

Use the imperative mood and keep subjects under 72 characters:

```
Add store transfer approval workflow
Fix tenant RLS context on inventory queries
```
