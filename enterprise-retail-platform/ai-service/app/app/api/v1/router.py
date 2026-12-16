"""
API v1 Router
"""
from fastapi import APIRouter

from app.api.v1.endpoints import (
    agents,
    audit,
    conversations,
    embeddings,
    forecasting,
    health,
    ingestion,
    retrieval,
    workflows,
)

api_router = APIRouter()

api_router.include_router(health.router, prefix="/health", tags=["health"])
api_router.include_router(ingestion.router, prefix="/ingestion", tags=["ingestion"])
api_router.include_router(embeddings.router, prefix="/embeddings", tags=["embeddings"])
api_router.include_router(retrieval.router, prefix="/retrieval", tags=["retrieval"])
api_router.include_router(forecasting.router, prefix="/forecasting", tags=["forecasting"])
api_router.include_router(agents.router, prefix="/agents", tags=["agents"])
api_router.include_router(workflows.router, prefix="/workflows", tags=["workflows"])
api_router.include_router(conversations.router, prefix="/conversations", tags=["conversations"])
api_router.include_router(audit.router, prefix="/audit", tags=["audit"])
