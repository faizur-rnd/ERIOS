"""
RAG Retrieval endpoints with JWT authentication
"""
from typing import Any, Dict, List, Optional

import structlog
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.auth import get_current_tenant
from app.core.database import get_db
from app.services.retrieval import RetrievalService

router = APIRouter()
logger = structlog.get_logger()


def get_retrieval_service(db: AsyncSession = Depends(get_db)) -> RetrievalService:
    return RetrievalService(db)


class SearchRequest(BaseModel):
    query: str = Field(..., min_length=1, max_length=2000)
    store_ids: Optional[List[str]] = None
    department_ids: Optional[List[str]] = None
    legal_entity_id: Optional[str] = None
    categories: Optional[List[str]] = None
    tags: Optional[List[str]] = None
    top_k: int = Field(default=10, ge=1, le=50)
    similarity_threshold: float = Field(default=0.7, ge=0.0, le=1.0)
    include_metadata: bool = True


class SearchResult(BaseModel):
    chunk_id: str
    document_id: str
    content: str
    score: float
    metadata: Optional[Dict[str, Any]] = None


class SearchResponse(BaseModel):
    results: List[SearchResult]
    query: str
    total_results: int
    processing_time_ms: float


class RAGQueryRequest(BaseModel):
    query: str = Field(..., min_length=1, max_length=2000)
    store_ids: Optional[List[str]] = None
    department_ids: Optional[List[str]] = None
    legal_entity_id: Optional[str] = None
    top_k: int = Field(default=5, ge=1, le=20)
    temperature: float = Field(default=0.1, ge=0.0, le=2.0)
    max_tokens: int = Field(default=2048, ge=100, le=8192)
    model: Optional[str] = None
    system_prompt: Optional[str] = None
    include_sources: bool = True


class RAGQueryResponse(BaseModel):
    answer: str
    sources: List[SearchResult]
    model: str
    token_usage: Dict[str, int]
    processing_time_ms: float


@router.post("/search", response_model=SearchResponse)
async def search_documents(
    request: SearchRequest,
    tenant_id: str = Depends(get_current_tenant),
    retrieval_service: RetrievalService = Depends(get_retrieval_service),
):
    """
    Search documents using vector similarity
    Tenant is extracted from validated JWT token
    """
    try:
        request_dict = request.model_dump()
        request_dict["tenant_id"] = tenant_id
        from types import SimpleNamespace
        search_request = SimpleNamespace(**request_dict)

        result = await retrieval_service.search(search_request)
        return result
    except Exception as e:
        logger.error("search_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Search failed")


@router.post("/rag/query", response_model=RAGQueryResponse)
async def rag_query(
    request: RAGQueryRequest,
    tenant_id: str = Depends(get_current_tenant),
    retrieval_service: RetrievalService = Depends(get_retrieval_service),
):
    """
    Perform RAG query with LLM generation
    Tenant is extracted from validated JWT token
    """
    try:
        request_dict = request.model_dump()
        request_dict["tenant_id"] = tenant_id
        from types import SimpleNamespace
        rag_request = SimpleNamespace(**request_dict)

        result = await retrieval_service.rag_query(rag_request)
        return result
    except Exception as e:
        logger.error("rag_query_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="RAG query failed")


@router.post("/search/hybrid")
async def hybrid_search(
    request: SearchRequest,
    tenant_id: str = Depends(get_current_tenant),
    retrieval_service: RetrievalService = Depends(get_retrieval_service),
):
    """
    Hybrid search combining vector and keyword search
    Tenant is extracted from validated JWT token
    """
    try:
        request_dict = request.model_dump()
        request_dict["tenant_id"] = tenant_id
        from types import SimpleNamespace
        search_request = SimpleNamespace(**request_dict)

        result = await retrieval_service.hybrid_search(search_request)
        return result
    except Exception as e:
        logger.error("hybrid_search_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Hybrid search failed")


@router.get("/documents/{document_id}/chunks")
async def get_document_chunks(
    document_id: str,
    tenant_id: str = Depends(get_current_tenant),
    retrieval_service: RetrievalService = Depends(get_retrieval_service),
):
    """Get all chunks for a document"""
    try:
        chunks = await retrieval_service.get_document_chunks(document_id, tenant_id)
        return {"chunks": chunks, "count": len(chunks)}
    except Exception as e:
        logger.error("get_chunks_failed", error=str(e), document_id=document_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to get document chunks")
