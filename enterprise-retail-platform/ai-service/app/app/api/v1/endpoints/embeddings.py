"""
Embeddings endpoints with JWT authentication
"""
from typing import List, Optional

import structlog
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.auth import get_current_tenant
from app.services.embeddings import EmbeddingService

router = APIRouter()
logger = structlog.get_logger()


class EmbeddingRequest(BaseModel):
    texts: List[str] = Field(..., min_length=1, max_length=100)
    model: Optional[str] = None


class EmbeddingResponse(BaseModel):
    embeddings: List[List[float]]
    model: str
    dimensions: int
    token_count: int


class SimilarityRequest(BaseModel):
    text: str
    candidates: List[str] = Field(..., min_length=1, max_length=50)
    model: Optional[str] = None
    top_k: int = Field(default=5, ge=1, le=20)


class SimilarityResponse(BaseModel):
    similarities: List[float]
    indices: List[int]
    model: str


@router.post("/generate", response_model=EmbeddingResponse)
async def generate_embeddings(
    request: EmbeddingRequest,
    tenant_id: str = Depends(get_current_tenant),
    embedding_service: EmbeddingService = Depends(),
):
    """
    Generate embeddings for a list of texts
    Requires valid JWT token
    """
    try:
        result = await embedding_service.generate_embeddings(
            texts=request.texts,
            model=request.model,
        )
        return result
    except Exception as e:
        logger.error("embedding_generation_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to generate embeddings")


@router.post("/similarity", response_model=SimilarityResponse)
async def compute_similarity(
    request: SimilarityRequest,
    tenant_id: str = Depends(get_current_tenant),
    embedding_service: EmbeddingService = Depends(),
):
    """
    Compute similarity between a text and candidates
    Requires valid JWT token
    """
    try:
        result = await embedding_service.compute_similarity(
            text=request.text,
            candidates=request.candidates,
            model=request.model,
            top_k=request.top_k,
        )
        return result
    except Exception as e:
        logger.error("similarity_computation_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to compute similarity")


@router.get("/models")
async def list_models(
    tenant_id: str = Depends(get_current_tenant),
    embedding_service: EmbeddingService = Depends(),
):
    """List available embedding models"""
    return await embedding_service.list_models()


@router.post("/batch")
async def generate_batch_embeddings(
    requests: List[EmbeddingRequest],
    tenant_id: str = Depends(get_current_tenant),
    embedding_service: EmbeddingService = Depends(),
):
    """Generate embeddings for multiple batches"""
    results = []
    for req in requests:
        result = await embedding_service.generate_embeddings(
            texts=req.texts,
            model=req.model,
        )
        results.append(result)
    return {"results": results, "count": len(results)}
