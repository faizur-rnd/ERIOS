"""
AI Intelligence Service for Enterprise Retail Platform
"""
from contextlib import asynccontextmanager

import structlog
from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from app.api.v1.router import api_router
from app.core.config import settings
from app.core.database import close_db, init_db
from app.core.redis import close_redis, init_redis
from app.services.audit import audit_service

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
async def add_request_id(request: Request, call_next):
    """Add request ID to all responses"""
    import uuid
    request_id = str(uuid.uuid4())
    request.state.request_id = request_id
    response = await call_next(request)
    response.headers["X-Request-ID"] = request_id
    return response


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
        elif request.headers.get("X-API-Key") != configured_key:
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
        content={"error": "Internal server error", "request_id": request.state.request_id},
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
    # Check database, redis, etc.
    return {
        "status": "ready",
        "service": "ai-service",
        "version": settings.VERSION,
    }


app.include_router(api_router, prefix="/api/v1")


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(
        "app.main:app",
        host="0.0.0.0",
        port=8001,
        reload=settings.ENVIRONMENT == "development",
    )
