"""
Embedding Service
"""
from typing import Any, Dict, List, Optional

import numpy as np
import structlog
from openai import AsyncOpenAI

from app.core.config import settings
from app.services.audit import AuditAction, AuditSeverity, audit_service

logger = structlog.get_logger()


class EmbeddingResult:
    """Result of embedding generation"""
    def __init__(self, embeddings: List[List[float]], model: str, dimensions: int, token_count: int):
        self.embeddings = embeddings
        self.model = model
        self.dimensions = dimensions
        self.token_count = token_count


class EmbeddingService:
    """Service for generating and managing embeddings"""

    def __init__(self):
        self.client = AsyncOpenAI(api_key=settings.OPENAI_API_KEY) if settings.OPENAI_API_KEY else None
        self._model_cache: Dict[str, Dict[str, Any]] = {}

    async def generate_embeddings(
        self,
        texts: List[str],
        model: Optional[str] = None,
        tenant_id: str = "system",
        user_id: str = "system",
    ) -> EmbeddingResult:
        """Generate embeddings for a list of texts"""
        model = model or settings.OPENAI_EMBEDDING_MODEL

        if not self.client:
            # Return mock embeddings for development
            return self._mock_embeddings(texts, model)

        try:
            # Process in batches to avoid token limits
            batch_size = 100
            all_embeddings = []
            total_tokens = 0

            for i in range(0, len(texts), batch_size):
                batch = texts[i:i + batch_size]
                response = await self.client.embeddings.create(
                    model=model,
                    input=batch,
                    encoding_format="float",
                )
                all_embeddings.extend([data.embedding for data in response.data])
                total_tokens += response.usage.total_tokens

            dimensions = len(all_embeddings[0]) if all_embeddings else 0

            result = EmbeddingResult(
                embeddings=all_embeddings,
                model=model,
                dimensions=dimensions,
                token_count=total_tokens,
            )

            # Audit log: embedding generation
            await audit_service.log_event(
                tenant_id=tenant_id,
                user_id=user_id,
                action=AuditAction.EMBEDDING_GENERATE,
                success=True,
                severity=AuditSeverity.INFO,
                resource_type="embedding",
                resource_id=model,
                metadata={
                    "text_count": len(texts),
                    "model": model,
                    "dimensions": dimensions,
                    "token_count": total_tokens,
                },
            )

            return result

        except Exception as e:
            logger.error("embedding_generation_failed", error=str(e), model=model)
            await audit_service.log_event(
                tenant_id=tenant_id,
                user_id=user_id,
                action=AuditAction.EMBEDDING_GENERATE,
                success=False,
                severity=AuditSeverity.ERROR,
                resource_type="embedding",
                resource_id=model,
                error_code="EMBEDDING_GENERATION_FAILED",
                error_message=str(e),
                metadata={
                    "text_count": len(texts),
                    "model": model,
                },
            )
            raise

    async def compute_similarity(
        self,
        text: str,
        candidates: List[str],
        model: Optional[str] = None,
        top_k: int = 5,
    ) -> Dict[str, Any]:
        """Compute similarity between text and candidates"""
        # Generate embeddings for text and candidates
        all_texts = [text, *candidates]
        result = await self.generate_embeddings(all_texts, model)

        query_embedding = np.array(result.embeddings[0])
        candidate_embeddings = np.array(result.embeddings[1:])

        # Compute cosine similarity
        similarities = []
        for cand_emb in candidate_embeddings:
            sim = np.dot(query_embedding, cand_emb) / (
                np.linalg.norm(query_embedding) * np.linalg.norm(cand_emb)
            )
            similarities.append(float(sim))

        # Get top-k indices
        top_indices = np.argsort(similarities)[::-1][:top_k]
        top_similarities = [similarities[i] for i in top_indices]

        return {
            "similarities": top_similarities,
            "indices": top_indices.tolist(),
            "model": result.model,
        }

    async def list_models(self) -> List[Dict[str, Any]]:
        """List available embedding models"""
        return [
            {
                "id": "text-embedding-3-large",
                "name": "OpenAI text-embedding-3-large",
                "dimensions": 3072,
                "max_tokens": 8191,
                "provider": "openai",
            },
            {
                "id": "text-embedding-3-small",
                "name": "OpenAI text-embedding-3-small",
                "dimensions": 1536,
                "max_tokens": 8191,
                "provider": "openai",
            },
            {
                "id": "text-embedding-ada-002",
                "name": "OpenAI text-embedding-ada-002",
                "dimensions": 1536,
                "max_tokens": 8191,
                "provider": "openai",
            },
        ]

    def _mock_embeddings(self, texts: List[str], model: str) -> EmbeddingResult:
        """Generate mock embeddings for development"""
        dimensions = 3072 if "large" in model else 1536
        embeddings = []
        for text in texts:
            # Create deterministic pseudo-random embedding based on text hash
            np.random.seed(hash(text) % 2**32)
            emb = np.random.normal(0, 1, dimensions).astype(np.float32)
            emb = emb / np.linalg.norm(emb)
            embeddings.append(emb.tolist())

        return EmbeddingResult(
            embeddings=embeddings,
            model=model,
            dimensions=dimensions,
            token_count=sum(len(t.split()) for t in texts),
        )
