# Retail AI Service

FastAPI-based intelligence service for the Enterprise Retail Platform.

## Run locally

```bash
pip install -e ".[dev]"
uvicorn app.main:app --reload --port 8001
```

Health endpoints: `GET /health`, `GET /ready`, and `GET /api/v1/health/ready`.
