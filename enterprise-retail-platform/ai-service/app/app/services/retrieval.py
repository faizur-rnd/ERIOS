"""
RAG Retrieval Service using pgvector persistence
"""
import time
import uuid
from typing import Any, Dict, List, Optional

import structlog
from sqlalchemy import delete, func as sa_func, select, text
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.config import settings
from app.core.openai_client import get_openai_client
from app.models.documents import DocumentChunk
from app.models.workflows import AiTenantSettings
from app.services.audit import AuditAction, AuditSeverity, audit_service
from app.services.embeddings import EmbeddingService

logger = structlog.get_logger()


def compute_rrf_score(vector_rank: Optional[int], keyword_rank: Optional[int], k: int = 60) -> float:
    """Reciprocal Rank Fusion (RRF) score combining vector and full-text lexical ranks."""
    score = 0.0
    if vector_rank is not None and vector_rank > 0:
        score += 1.0 / (k + vector_rank)
    if keyword_rank is not None and keyword_rank > 0:
        score += 1.0 / (k + keyword_rank)
    return score


class SearchResult:
    """Search result item"""
    def __init__(
        self,
        chunk_id: str,
        document_id: str,
        content: str,
        score: float,
        metadata: Optional[Dict[str, Any]] = None,
    ):
        self.chunk_id = chunk_id
        self.document_id = document_id
        self.content = content
        self.score = score
        self.metadata = metadata or {}


_shared_embedding_service = EmbeddingService()


class RetrievalService:
    """Service for document retrieval and RAG with pgvector storage"""

    def __init__(self, db: AsyncSession):
        self.db = db
        self.embedding_service = _shared_embedding_service
        self.client = get_openai_client()

    async def _get_tenant_settings(self, tenant_id: str) -> Optional[AiTenantSettings]:
        try:
            res = await self.db.execute(
                select(AiTenantSettings).where(AiTenantSettings.tenant_id == tenant_id)
            )
            return res.scalar_one_or_none()
        except Exception:
            return None

    async def store_chunks(
        self, document_id: str, tenant_id: str, chunks: List[Dict[str, Any]]
    ) -> None:
        """Store document chunks with embeddings in PostgreSQL/pgvector"""
        for i, chunk in enumerate(chunks):
            chunk_id = chunk.get("chunk_id", str(uuid.uuid4()))
            text_content = chunk.get("text", chunk.get("content", ""))
            embedding = chunk.get("embedding")

            if not embedding:
                # Generate embedding if missing
                emb_res = await self.embedding_service.generate_embeddings([text_content])
                embedding = emb_res.embeddings[0]

            db_chunk = DocumentChunk(
                id=uuid.UUID(chunk_id) if isinstance(chunk_id, str) else chunk_id,
                document_id=uuid.UUID(document_id) if isinstance(document_id, str) else document_id,
                tenant_id=tenant_id,
                chunk_index=chunk.get("chunk_index", i),
                text=text_content,
                token_count=len(text_content.split()),
                embedding=embedding,
                chunk_metadata=chunk.get("metadata", {}),
            )
            self.db.add(db_chunk)

        await self.db.commit()
        logger.info("chunks_stored_in_pgvector", document_id=document_id, count=len(chunks))

    async def search(self, request: Any) -> Dict[str, Any]:
        """Vector similarity search using pgvector HNSW cosine distance"""
        start_time = time.time()
        user_id = getattr(request, "user_id", "system")

        tenant_cfg = await self._get_tenant_settings(request.tenant_id)
        ef_search = max(10, min(400, int(getattr(tenant_cfg, "hnsw_ef_search", 100) or 100)))
        try:
            await self.db.execute(text(f"SET LOCAL hnsw.ef_search = {ef_search}"))
        except Exception:
            pass

        # Generate query embedding
        query_embedding_result = await self.embedding_service.generate_embeddings([request.query])
        query_embedding = query_embedding_result.embeddings[0]

        distance_expr = DocumentChunk.embedding.cosine_distance(query_embedding)
        query_stmt = select(
            DocumentChunk,
            (1 - distance_expr).label("similarity")
        ).where(
            DocumentChunk.tenant_id == request.tenant_id
        )

        # Filters
        if getattr(request, "legal_entity_id", None):
            query_stmt = query_stmt.where(
                DocumentChunk.chunk_metadata["legal_entity_id"].as_string() == request.legal_entity_id
            )

        # Order directly by cosine_distance ASC so PostgreSQL can use ix_chunks_embedding_hnsw
        query_stmt = query_stmt.order_by(distance_expr.asc()).limit(request.top_k * 2)
        res = await self.db.execute(query_stmt)
        rows = res.all()

        results = []
        for chunk, sim in rows:
            similarity = float(sim) if sim is not None else 0.0
            if similarity >= request.similarity_threshold:
                meta = chunk.chunk_metadata or {}

                if getattr(request, "store_ids", None):
                    c_stores = meta.get("store_ids", [])
                    if not any(s in c_stores for s in request.store_ids):
                        continue

                if getattr(request, "department_ids", None):
                    c_depts = meta.get("department_ids", [])
                    if not any(d in c_depts for d in request.department_ids):
                        continue

                if getattr(request, "categories", None):
                    if meta.get("category") not in request.categories:
                        continue

                if getattr(request, "tags", None):
                    c_tags = meta.get("tags", [])
                    if not any(t in c_tags for t in request.tags):
                        continue

                results.append(
                    SearchResult(
                        chunk_id=str(chunk.id),
                        document_id=str(chunk.document_id),
                        content=chunk.text,
                        score=similarity,
                        metadata=chunk.chunk_metadata if getattr(request, "include_metadata", True) else None,
                    )
                )

        # Re-sort and cap
        results.sort(key=lambda x: x.score, reverse=True)
        results = results[: request.top_k]

        processing_time = (time.time() - start_time) * 1000

        # Audit log: document search
        await audit_service.log_event(
            tenant_id=request.tenant_id,
            user_id=user_id,
            action=AuditAction.DOCUMENT_SEARCH,
            success=True,
            severity=AuditSeverity.INFO,
            resource_type="search",
            resource_id=request.query[:100],
            metadata={
                "query_length": len(request.query),
                "results_count": len(results),
                "top_k": request.top_k,
                "similarity_threshold": request.similarity_threshold,
                "processing_time_ms": processing_time,
            },
        )

        return {
            "results": [
                {
                    "chunk_id": r.chunk_id,
                    "document_id": r.document_id,
                    "content": r.content,
                    "score": r.score,
                    "metadata": r.metadata,
                }
                for r in results
            ],
            "query": request.query,
            "total_results": len(results),
            "processing_time_ms": processing_time,
        }

    async def hybrid_search(self, request: Any) -> Dict[str, Any]:
        """Hybrid search combining pgvector HNSW similarity and PostgreSQL to_tsvector full-text via RRF"""
        start_time = time.perf_counter()
        vector_results = await self.search(request)

        # Full-text search via PostgreSQL ts_rank_cd(to_tsvector, plainto_tsquery)
        ts_vector = sa_func.to_tsvector("english", DocumentChunk.text)
        ts_query = sa_func.plainto_tsquery("english", request.query)
        fts_rank = sa_func.ts_rank_cd(ts_vector, ts_query).label("fts_score")

        keyword_stmt = (
            select(DocumentChunk, fts_rank)
            .where(
                DocumentChunk.tenant_id == request.tenant_id,
                ts_vector.op("@@")(ts_query),
            )
            .order_by(text("fts_score DESC"))
            .limit(request.top_k * 2)
        )

        kw_rows: List[Any] = []
        try:
            res = await self.db.execute(keyword_stmt)
            kw_rows = [(row[0], float(row[1] or 0.0)) for row in res.all()]
        except Exception:
            # Dialect fallback if non-PostgreSQL engine
            fallback_stmt = select(DocumentChunk).where(
                DocumentChunk.tenant_id == request.tenant_id,
                DocumentChunk.text.ilike(f"%{request.query}%"),
            ).limit(request.top_k)
            res = await self.db.execute(fallback_stmt)
            kw_rows = [(c, 0.5) for c in res.scalars().all()]

        vector_rank_map = {r["chunk_id"]: (idx + 1, r) for idx, r in enumerate(vector_results["results"])}
        kw_rank_map = {str(chunk.id): (idx + 1, chunk, score) for idx, (chunk, score) in enumerate(kw_rows)}

        all_ids = set(vector_rank_map.keys()) | set(kw_rank_map.keys())
        fused_results = []
        for cid in all_ids:
            v_entry = vector_rank_map.get(cid)
            k_entry = kw_rank_map.get(cid)
            rrf = compute_rrf_score(
                v_entry[0] if v_entry else None,
                k_entry[0] if k_entry else None,
            )
            if v_entry and k_entry:
                source = "hybrid_rrf"
            elif v_entry:
                source = "vector"
            else:
                source = "fulltext"

            if v_entry:
                item = {**v_entry[1], "score": round(rrf, 6), "vector_score": v_entry[1]["score"], "source": source}
            else:
                chunk = k_entry[1]
                item = {
                    "chunk_id": cid,
                    "document_id": str(chunk.document_id),
                    "content": chunk.text,
                    "score": round(rrf, 6),
                    "keyword_score": k_entry[2],
                    "metadata": chunk.chunk_metadata,
                    "source": source,
                }
            fused_results.append(item)

        fused_results.sort(key=lambda x: x["score"], reverse=True)
        fused_results = fused_results[: request.top_k]

        processing_time = (time.perf_counter() - start_time) * 1000

        await audit_service.log_event(
            tenant_id=request.tenant_id,
            user_id=getattr(request, "user_id", "system"),
            action=AuditAction.HYBRID_SEARCH,
            success=True,
            severity=AuditSeverity.INFO,
            resource_type="search",
            resource_id=request.query[:100],
            metadata={
                "query_length": len(request.query),
                "results_count": len(fused_results),
                "top_k": request.top_k,
                "fusion_algorithm": "rrf",
                "processing_time_ms": processing_time,
            },
        )

        return {
            "results": fused_results,
            "query": request.query,
            "total_results": len(fused_results),
            "processing_time_ms": processing_time,
        }

    async def rag_query(self, request: Any) -> Dict[str, Any]:
        """Perform RAG query with tenant-configured model/temperature/tokens and LLM generation"""
        start_time = time.time()
        user_id = getattr(request, "user_id", "system")
        tenant_cfg = await self._get_tenant_settings(request.tenant_id)

        effective_model = getattr(request, "model", None) or (
            tenant_cfg.chat_model if tenant_cfg else settings.OPENAI_MODEL
        )
        effective_temp = (
            getattr(request, "temperature", None)
            if getattr(request, "temperature", None) is not None
            else (tenant_cfg.temperature if tenant_cfg else 0.1)
        )
        effective_max_tokens = (
            getattr(request, "max_tokens", None)
            if getattr(request, "max_tokens", None) is not None
            else (tenant_cfg.max_tokens if tenant_cfg else 2048)
        )

        search_request = type(
            "SearchRequest",
            (),
            {
                "query": request.query,
                "tenant_id": request.tenant_id,
                "store_ids": getattr(request, "store_ids", None),
                "department_ids": getattr(request, "department_ids", None),
                "legal_entity_id": getattr(request, "legal_entity_id", None),
                "categories": None,
                "tags": None,
                "top_k": request.top_k,
                "similarity_threshold": 0.5,
                "include_metadata": True,
            },
        )()

        if tenant_cfg and not tenant_cfg.hybrid_search_enabled:
            search_result = await self.search(search_request)
        else:
            search_result = await self.hybrid_search(search_request)
        sources = search_result["results"]

        if not sources:
            return {
                "answer": "I couldn't find any relevant information to answer your question.",
                "sources": [],
                "model": effective_model,
                "token_usage": {"prompt_tokens": 0, "completion_tokens": 0, "total_tokens": 0},
                "processing_time_ms": (time.time() - start_time) * 1000,
            }

        context_parts = [f"[Source {i+1}] {s['content']}" for i, s in enumerate(sources)]
        context = "\n\n".join(context_parts)

        system_prompt = (
            getattr(request, "system_prompt", None)
            or (tenant_cfg.system_prompt if tenant_cfg and tenant_cfg.system_prompt else None)
            or (
                "You are a helpful AI assistant for a retail enterprise platform. "
                "Answer questions based on the provided context. "
                "If the context doesn't contain enough information, say so. "
                "Cite sources using [Source X] format."
            )
        )

        if not self.client:
            answer = f"Based on retrieved context:\n\n{context[:500]}..."
            token_usage = {"prompt_tokens": 100, "completion_tokens": 50, "total_tokens": 150}
        else:
            try:
                messages = [
                    {"role": "system", "content": system_prompt},
                    {"role": "user", "content": f"Context:\n{context}\n\nQuestion: {request.query}"},
                ]
                response = await self.client.chat.completions.create(
                    model=effective_model,
                    messages=messages,
                    temperature=effective_temp,
                    max_tokens=effective_max_tokens,
                )
                answer = response.choices[0].message.content
                token_usage = {
                    "prompt_tokens": response.usage.prompt_tokens,
                    "completion_tokens": response.usage.completion_tokens,
                    "total_tokens": response.usage.total_tokens,
                }
            except Exception as e:
                logger.error("llm_generation_failed", error=str(e))
                answer = "Error generating answer from LLM."
                token_usage = {"prompt_tokens": 0, "completion_tokens": 0, "total_tokens": 0}

        processing_time = (time.time() - start_time) * 1000

        await audit_service.log_event(
            tenant_id=request.tenant_id,
            user_id=user_id,
            action=AuditAction.RAG_QUERY,
            success=True,
            severity=AuditSeverity.INFO,
            resource_type="rag",
            resource_id=request.query[:100],
            metadata={
                "query_length": len(request.query),
                "sources_count": len(sources),
                "model": effective_model,
                "token_usage": token_usage,
                "processing_time_ms": processing_time,
            },
        )

        return {
            "answer": answer,
            "sources": sources if getattr(request, "include_sources", True) else [],
            "model": effective_model,
            "token_usage": token_usage,
            "processing_time_ms": processing_time,
        }

    async def get_document_chunks(self, document_id: str, tenant_id: str) -> List[Dict[str, Any]]:
        """Get chunks for document from PostgreSQL"""
        stmt = select(DocumentChunk).where(
            DocumentChunk.document_id == uuid.UUID(document_id),
            DocumentChunk.tenant_id == tenant_id
        ).order_by(DocumentChunk.chunk_index)

        res = await self.db.execute(stmt)
        chunks = res.scalars().all()

        return [
            {
                "chunk_id": str(c.id),
                "chunk_index": c.chunk_index,
                "content": c.text,
                "metadata": c.chunk_metadata,
            }
            for c in chunks
        ]

    async def delete_document_chunks(self, document_id: str, tenant_id: Optional[str] = None) -> bool:
        """Delete document chunks from PostgreSQL"""
        stmt = delete(DocumentChunk).where(
            DocumentChunk.document_id == uuid.UUID(document_id)
        )
        if tenant_id is not None:
            stmt = stmt.where(DocumentChunk.tenant_id == tenant_id)
        res = await self.db.execute(stmt)
        await self.db.commit()
        return res.rowcount > 0
