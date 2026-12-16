"""
RAG Retrieval Service using pgvector persistence
"""
import time
import uuid
from typing import Any, Dict, List, Optional

import structlog
from openai import AsyncOpenAI
from sqlalchemy import delete, select, text
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.config import settings
from app.models.documents import DocumentChunk
from app.services.audit import AuditAction, AuditSeverity, audit_service
from app.services.embeddings import EmbeddingService

logger = structlog.get_logger()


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


class RetrievalService:
    """Service for document retrieval and RAG with pgvector storage"""

    def __init__(self, db: AsyncSession):
        self.db = db
        self.embedding_service = EmbeddingService()
        self.client = AsyncOpenAI(api_key=settings.OPENAI_API_KEY) if settings.OPENAI_API_KEY else None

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
        """Vector similarity search using pgvector cosine distance"""
        start_time = time.time()
        user_id = getattr(request, "user_id", "system")

        # Generate query embedding
        query_embedding_result = await self.embedding_service.generate_embeddings([request.query])
        query_embedding = query_embedding_result.embeddings[0]

        # Build pgvector cosine distance query: 1 - (embedding <=> query_vec) as similarity
        # Cosine distance operator is '<=>' in pgvector
        query_stmt = select(
            DocumentChunk,
            (1 - DocumentChunk.embedding.cosine_distance(query_embedding)).label("similarity")
        ).where(
            DocumentChunk.tenant_id == request.tenant_id
        )

        # Filters
        if getattr(request, "legal_entity_id", None):
            query_stmt = query_stmt.where(
                DocumentChunk.chunk_metadata["legal_entity_id"].as_string() == request.legal_entity_id
            )

        # Execute query sorted by similarity descending
        query_stmt = query_stmt.order_by(text("similarity DESC")).limit(request.top_k * 2)
        res = await self.db.execute(query_stmt)
        rows = res.all()

        results = []
        for chunk, sim in rows:
            similarity = float(sim) if sim is not None else 0.0
            if similarity >= request.similarity_threshold:
                # Apply JSON/array metadata filters manually if needed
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
        """Hybrid search combining pgvector similarity and ILIKE/TSVECTOR keyword search"""
        vector_results = await self.search(request)

        # Keyword search via SQL ILIKE
        keyword_stmt = select(DocumentChunk).where(
            DocumentChunk.tenant_id == request.tenant_id,
            DocumentChunk.text.ilike(f"%{request.query}%")
        ).limit(request.top_k)

        res = await self.db.execute(keyword_stmt)
        kw_chunks = res.scalars().all()

        combined = {}
        for r in vector_results["results"]:
            combined[r["chunk_id"]] = {**r, "source": "vector"}

        for chunk in kw_chunks:
            cid = str(chunk.id)
            if cid in combined:
                combined[cid]["score"] = min(1.0, combined[cid]["score"] + 0.1)
                combined[cid]["source"] = "hybrid"
            else:
                combined[cid] = {
                    "chunk_id": cid,
                    "document_id": str(chunk.document_id),
                    "content": chunk.text,
                    "score": 0.5,
                    "metadata": chunk.chunk_metadata,
                    "source": "keyword",
                }

        sorted_results = sorted(combined.values(), key=lambda x: x["score"], reverse=True)
        sorted_results = sorted_results[: request.top_k]

        processing_time = vector_results["processing_time_ms"]

        # Audit log: hybrid search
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
                "results_count": len(sorted_results),
                "top_k": request.top_k,
                "processing_time_ms": processing_time,
            },
        )

        return {
            "results": sorted_results,
            "query": request.query,
            "total_results": len(sorted_results),
            "processing_time_ms": processing_time,
        }

    async def rag_query(self, request: Any) -> Dict[str, Any]:
        """Perform RAG query with LLM generation"""
        start_time = time.time()
        user_id = getattr(request, "user_id", "system")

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

        search_result = await self.search(search_request)
        sources = search_result["results"]

        if not sources:
            return {
                "answer": "I couldn't find any relevant information to answer your question.",
                "sources": [],
                "model": getattr(request, "model", None) or settings.OPENAI_MODEL,
                "token_usage": {"prompt_tokens": 0, "completion_tokens": 0, "total_tokens": 0},
                "processing_time_ms": (time.time() - start_time) * 1000,
            }

        context_parts = [f"[Source {i+1}] {s['content']}" for i, s in enumerate(sources)]
        context = "\n\n".join(context_parts)

        system_prompt = getattr(request, "system_prompt", None) or (
            "You are a helpful AI assistant for a retail enterprise platform. "
            "Answer questions based on the provided context. "
            "If the context doesn't contain enough information, say so. "
            "Cite sources using [Source X] format."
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
                    model=getattr(request, "model", None) or settings.OPENAI_MODEL,
                    messages=messages,
                    temperature=getattr(request, "temperature", 0.1),
                    max_tokens=getattr(request, "max_tokens", 2048),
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

        # Audit log: RAG query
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
                "model": getattr(request, "model", None) or settings.OPENAI_MODEL,
                "token_usage": token_usage,
                "processing_time_ms": processing_time,
            },
        )

        return {
            "answer": answer,
            "sources": sources if getattr(request, "include_sources", True) else [],
            "model": getattr(request, "model", None) or settings.OPENAI_MODEL,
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

    async def delete_document_chunks(self, document_id: str) -> bool:
        """Delete document chunks from PostgreSQL"""
        stmt = delete(DocumentChunk).where(
            DocumentChunk.document_id == uuid.UUID(document_id)
        )
        res = await self.db.execute(stmt)
        await self.db.commit()
        return res.rowcount > 0
