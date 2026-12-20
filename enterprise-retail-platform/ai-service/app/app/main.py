"""
AI Intelligence Service for Enterprise Retail Platform
"""
import hmac
import os
import time
from contextlib import asynccontextmanager

import structlog
from fastapi import FastAPI, Request, Response
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from prometheus_client import CONTENT_TYPE_LATEST, Counter, Histogram, generate_latest

from app.api.v1.router import api_router
from app.core.config import settings
from app.core.database import close_db, init_db
from app.core.redis import close_redis, init_redis
from app.services.audit import audit_service

HTTP_REQUEST_COUNT = Counter(
    "erios_ai_http_requests_total",
    "Total HTTP requests processed by the AI service",
    ["method", "path", "status"],
)
HTTP_REQUEST_LATENCY = Histogram(
    "erios_ai_http_request_duration_seconds",
    "HTTP request duration in seconds for the AI service",
    ["method", "path"],
)

structlog.configure(
    processors=[
        structlog.stdlib.filter_by_level,
        structlog.stdlib.add_logger_name,
        structlog.stdlib.add_log_level,
        structlog.stdlib.PositionalArgumentsFormatter(),
        structlog.processors.TimeStamper(fmt="iso"),
        structlog.processors.StackInfoRenderer(),
        structlog.processors.format_exc_info,
        structlog.processors.UnicodeDecoder(),
        structlog.processors.JSONRenderer(),
    ],
    context_class=dict,
    logger_factory=structlog.stdlib.LoggerFactory(),
    cache_logger_on_first_use=True,
)

logger = structlog.get_logger()


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Application lifespan manager"""
    logger.info("starting_ai_service", version=settings.VERSION)

    # Initialize database
    await init_db()
    logger.info("database_initialized")

    # Initialize Redis
    await init_redis()
    logger.info("redis_initialized")

    # Start audit queue worker
    await audit_service.start_worker()
    logger.info("audit_queue_worker_started")

    yield

    # Stop audit queue worker
    await audit_service.stop_worker()
    logger.info("audit_queue_worker_stopped")

    # Cleanup
    await close_db()
    await close_redis()
    logger.info("ai_service_shutdown")


app = FastAPI(
    title="Retail AI Service",
    description="AI Intelligence Service for Enterprise Retail Platform",
    version=settings.VERSION,
    docs_url="/docs" if settings.ENVIRONMENT != "production" else None,
    redoc_url="/redoc" if settings.ENVIRONMENT != "production" else None,
    lifespan=lifespan,
)

# CORS
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.CORS_ORIGINS,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.middleware("http")
async def add_request_id_and_metrics(request: Request, call_next):
    """Add request ID to responses and record Prometheus HTTP metrics."""
    import uuid

    request_id = request.headers.get("X-Request-ID") or str(uuid.uuid4())
    request.state.request_id = request_id
    started = time.perf_counter()
    status_code = 500
    try:
        response = await call_next(request)
        status_code = response.status_code
        response.headers["X-Request-ID"] = request_id
        return response
    finally:
        elapsed = time.perf_counter() - started
        route = request.scope.get("route")
        route_path = getattr(route, "path", request.url.path)
        HTTP_REQUEST_COUNT.labels(request.method, route_path, str(status_code)).inc()
        HTTP_REQUEST_LATENCY.labels(request.method, route_path).observe(elapsed)


@app.middleware("http")
async def enforce_service_auth(request: Request, call_next):
    """Require the platform service API key for all non-health API routes."""
    path = request.url.path
    if path.startswith("/api/v1") and not path.startswith("/api/v1/health"):
        configured_key = settings.RETAIL_PLATFORM_API_KEY
        if not configured_key:
            if settings.ENVIRONMENT == "production":
                return JSONResponse(
                    status_code=503,
                    content={"error": "service authentication not configured"},
                )
        elif not hmac.compare_digest(request.headers.get("X-API-Key", ""), configured_key):
            return JSONResponse(status_code=401, content={"error": "unauthorized"})
    return await call_next(request)


@app.exception_handler(Exception)
async def global_exception_handler(request: Request, exc: Exception):
    """Global exception handler"""
    logger.error(
        "unhandled_exception",
        path=request.url.path,
        method=request.method,
        error=str(exc),
        exc_info=True,
    )
    return JSONResponse(
        status_code=500,
        content={"error": "Internal server error", "request_id": getattr(request.state, "request_id", None)},
    )


@app.get("/health")
async def health_check():
    """Health check endpoint"""
    return {
        "status": "healthy",
        "service": "ai-service",
        "version": settings.VERSION,
    }


@app.get("/ready")
async def readiness_check():
    """Readiness check endpoint"""
    from sqlalchemy import text
    from app.core.database import async_session_maker
    from app.core.redis import get_redis

    checks = {}
    try:
        async with async_session_maker() as session:
            await session.execute(text("SELECT 1"))
        checks["database"] = "healthy"
    except Exception:
        checks["database"] = "unhealthy"

    try:
        client = await get_redis()
        await client.ping()
        checks["redis"] = "healthy"
    except Exception:
        checks["redis"] = "unhealthy"

    all_healthy = all(v == "healthy" for v in checks.values())
    return JSONResponse(
        status_code=200 if all_healthy else 503,
        content={
            "status": "ready" if all_healthy else "not ready",
            "service": "ai-service",
            "version": settings.VERSION,
            "checks": checks,
        },
    )


@app.get("/metrics", include_in_schema=False)
async def prometheus_metrics():
    """Expose Prometheus telemetry for internal cluster scraping."""
    return Response(content=generate_latest(), media_type=CONTENT_TYPE_LATEST)


def _configure_opentelemetry(fastapi_app: FastAPI) -> None:
    if not os.getenv("OTEL_EXPORTER_OTLP_ENDPOINT"):
        return
    try:
        from opentelemetry import trace
        from opentelemetry.exporter.otlp.proto.http.trace_exporter import OTLPSpanExporter
        from opentelemetry.instrumentation.fastapi import FastAPIInstrumentor
        from opentelemetry.sdk.resources import Resource
        from opentelemetry.sdk.trace import TracerProvider
        from opentelemetry.sdk.trace.export import BatchSpanProcessor

        provider = TracerProvider(resource=Resource.create({"service.name": "erios-ai-service"}))
        provider.add_span_processor(BatchSpanProcessor(OTLPSpanExporter()))
        trace.set_tracer_provider(provider)
        FastAPIInstrumentor.instrument_app(fastapi_app)
    except Exception as exc:
        logger.warning("otel_init_skipped", reason=str(exc))


_configure_opentelemetry(app)
app.include_router(api_router, prefix="/api/v1")


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(
        "app.main:app",
        host="0.0.0.0",
        port=8001,
        reload=settings.ENVIRONMENT == "development",
    )
