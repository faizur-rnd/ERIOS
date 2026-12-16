"""
Document Ingestion Service with PostgreSQL persistence
"""
import uuid
from datetime import datetime
from typing import Any, Dict, List, Optional

import structlog
from sqlalchemy import select

from app.core.config import settings
from app.core.database import async_session_maker
from app.models.documents import Document
from app.services.audit import AuditAction, AuditSeverity, audit_service
from app.services.embeddings import EmbeddingService
from app.services.ingestion.processors import get_processor
from app.services.retrieval import RetrievalService

logger = structlog.get_logger()


class IngestionStatus:
    """Ingestion status constants"""
    PENDING = "pending"
    PROCESSING = "processing"
    COMPLETED = "completed"
    FAILED = "failed"


class IngestionService:
    """Service for document ingestion and processing with PostgreSQL storage"""

    def __init__(self):
        self.embedding_service = EmbeddingService()

    async def process_document(
        self,
        document_id: str,
        file_content: bytes,
        file_name: str,
        content_type: str,
        metadata: Any,
    ) -> None:
        """Process a document: extract text, chunk, embed, and store in PostgreSQL"""
        async with async_session_maker() as db:
            try:
                # Create or update document record in DB
                meta_dict = metadata if isinstance(metadata, dict) else metadata.model_dump()
                tenant_id = meta_dict.get("tenant_id", "system")
                user_id = meta_dict.get("user_id", "system")

                doc = Document(
                    id=uuid.UUID(document_id),
                    tenant_id=tenant_id,
                    title=meta_dict.get("title", file_name),
                    source=meta_dict.get("source"),
                    category=meta_dict.get("category"),
                    tags=meta_dict.get("tags", []),
                    store_ids=meta_dict.get("store_ids", []),
                    department_ids=meta_dict.get("department_ids", []),
                    legal_entity_id=meta_dict.get("legal_entity_id"),
                    confidentiality=meta_dict.get("confidentiality", "INTERNAL"),
                    file_name=file_name,
                    content_type=content_type,
                    file_size=len(file_content),
                    status=IngestionStatus.PROCESSING,
                    doc_metadata=meta_dict,
                )
                db.add(doc)
                await db.commit()

                # Extract text using appropriate processor
                processor = get_processor(content_type)
                if not processor:
                    raise ValueError(f"No processor for content type: {content_type}")

                extracted = await processor.extract(file_content, file_name)

                # Chunk the text
                chunks = self._chunk_text(extracted.text, extracted.metadata)
                doc.chunk_count = len(chunks)
                await db.commit()

                # Generate embeddings for chunks
                chunk_texts = [chunk["text"] for chunk in chunks]
                embedding_result = await self.embedding_service.generate_embeddings(chunk_texts)

                # Prepare chunk data for storage
                chunk_data = []
                for i, (chunk, embedding) in enumerate(zip(chunks, embedding_result.embeddings)):
                    chunk_data.append({
                        "chunk_id": str(uuid.uuid4()),
                        "document_id": document_id,
                        "chunk_index": i,
                        "text": chunk["text"],
                        "embedding": embedding,
                        "metadata": {
                            **chunk.get("metadata", {}),
                            "document_id": document_id,
                            "file_name": file_name,
                            "content_type": content_type,
                            "tenant_id": tenant_id,
                            "store_ids": meta_dict.get("store_ids", []),
                            "department_ids": meta_dict.get("department_ids", []),
                            "legal_entity_id": meta_dict.get("legal_entity_id"),
                            "confidentiality": meta_dict.get("confidentiality", "INTERNAL"),
                            "category": meta_dict.get("category"),
                            "tags": meta_dict.get("tags", []),
                            "title": meta_dict.get("title"),
                            "source": meta_dict.get("source"),
                        },
                    })

                # Store in vector database (PostgreSQL/pgvector)
                retrieval_service = RetrievalService(db)
                await retrieval_service.store_chunks(document_id, tenant_id, chunk_data)

                # Update document status to completed
                doc.status = IngestionStatus.COMPLETED
                doc.completed_at = datetime.utcnow()
                await db.commit()

                # Audit log: document ingestion completed
                await audit_service.log_event(
                    tenant_id=tenant_id,
                    user_id=user_id,
                    action=AuditAction.DOCUMENT_INGEST,
                    success=True,
                    severity=AuditSeverity.INFO,
                    resource_type="document",
                    resource_id=document_id,
                    metadata={
                        "file_name": file_name,
                        "content_type": content_type,
                        "file_size": len(file_content),
                        "chunks_created": len(chunks),
                    },
                )

                logger.info(
                    "document_processed_and_persisted",
                    document_id=document_id,
                    chunks_created=len(chunks),
                    file_name=file_name,
                    tenant_id=tenant_id,
                )

            except Exception as e:
                logger.error("document_processing_failed", document_id=document_id, error=str(e), exc_info=True)
                try:
                    # Update doc status to failed
                    result = await db.execute(select(Document).where(Document.id == uuid.UUID(document_id)))
                    doc_record = result.scalars().first()
                    if doc_record:
                        doc_record.status = IngestionStatus.FAILED
                        doc_record.error_message = str(e)
                        await db.commit()
                except Exception:
                    pass

                # Audit log: document ingestion failed
                await audit_service.log_event(
                    tenant_id=tenant_id,
                    user_id=user_id,
                    action=AuditAction.DOCUMENT_INGEST,
                    success=False,
                    severity=AuditSeverity.ERROR,
                    resource_type="document",
                    resource_id=document_id,
                    error_code="INGESTION_FAILED",
                    error_message=str(e),
                    metadata={
                        "file_name": file_name,
                        "content_type": content_type,
                        "file_size": len(file_content),
                    },
                )

    def _chunk_text(self, text: str, metadata: Dict[str, Any]) -> List[Dict[str, Any]]:
        """Split text into overlapping chunks"""
        chunks = []
        chunk_size = settings.CHUNK_SIZE
        overlap = settings.CHUNK_OVERLAP

        if len(text) <= chunk_size:
            chunks.append({"text": text, "metadata": metadata})
            return chunks

        start = 0
        while start < len(text):
            end = min(start + chunk_size, len(text))

            if end < len(text):
                last_period = text.rfind(".", start, end)
                last_newline = text.rfind("\n", start, end)
                break_point = max(last_period, last_newline)
                if break_point > start:
                    end = break_point + 1

            chunk_text = text[start:end].strip()
            if chunk_text:
                chunks.append({"text": chunk_text, "metadata": metadata.copy()})

            start = end - overlap
            if start >= len(text):
                break

        return chunks

    async def get_status(self, document_id: str) -> Optional[Dict[str, Any]]:
        """Get ingestion status from PostgreSQL"""
        async with async_session_maker() as db:
            result = await db.execute(select(Document).where(Document.id == uuid.UUID(document_id)))
            doc = result.scalars().first()
            if not doc:
                return None

            return {
                "document_id": str(doc.id),
                "tenant_id": doc.tenant_id,
                "status": doc.status,
                "message": doc.error_message or "Document processed successfully" if doc.status == IngestionStatus.COMPLETED else "Processing",
                "chunks_created": doc.chunk_count,
                "updated_at": doc.updated_at.isoformat() if doc.updated_at else None,
            }

    async def delete_document(self, document_id: str, tenant_id: str, user_id: str = "system") -> bool:
        """Delete a document and its embeddings from PostgreSQL"""
        async with async_session_maker() as db:
            try:
                result = await db.execute(select(Document).where(Document.id == uuid.UUID(document_id)))
                doc = result.scalars().first()
                if not doc:
                    return False

                await db.delete(doc)
                await db.commit()

                # Audit log: document deleted
                await audit_service.log_event(
                    tenant_id=tenant_id,
                    user_id=user_id,
                    action=AuditAction.DOCUMENT_DELETE,
                    success=True,
                    severity=AuditSeverity.INFO,
                    resource_type="document",
                    resource_id=document_id,
                    metadata={
                        "file_name": doc.file_name,
                        "content_type": doc.content_type,
                        "file_size": doc.file_size,
                    },
                )

                return True
            except Exception as e:
                logger.error("delete_document_failed", document_id=document_id, error=str(e))
                return False
