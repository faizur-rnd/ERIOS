"""
Document and chunk models with pgvector support
"""
import uuid

from pgvector.sqlalchemy import Vector
from sqlalchemy import (
    ARRAY,
    JSON,
    DateTime,
    ForeignKey,
    Index,
    Integer,
    String,
    Text,
    func,
)
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import mapped_column, relationship

from app.core.database import Base


class Document(Base):
    """Document model for RAG ingestion"""
    __tablename__ = "documents"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    title = mapped_column(String(500), nullable=True)
    source = mapped_column(String(500), nullable=True)
    category = mapped_column(String(100), nullable=True)
    tags = mapped_column(ARRAY(String), default=list)
    store_ids = mapped_column(ARRAY(String), default=list)
    department_ids = mapped_column(ARRAY(String), default=list)
    legal_entity_id = mapped_column(String(100), nullable=True)
    confidentiality = mapped_column(
        String(20), default="INTERNAL", nullable=False
    )
    file_name = mapped_column(String(500), nullable=False)
    content_type = mapped_column(String(100), nullable=False)
    file_size = mapped_column(Integer, nullable=False)
    status = mapped_column(
        String(20), default="pending", nullable=False
    )  # pending, processing, completed, failed
    chunk_count = mapped_column(Integer, default=0, nullable=False)
    error_message = mapped_column(Text, nullable=True)
    doc_metadata = mapped_column(JSON, default=dict)
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )
    updated_at = mapped_column(
        DateTime(timezone=True),
        server_default=func.now(),
        onupdate=func.now(),
        nullable=False,
    )
    completed_at = mapped_column(
        DateTime(timezone=True), nullable=True
    )

    # Relationships
    chunks = relationship(
        "DocumentChunk", back_populates="document", cascade="all, delete-orphan"
    )

    __table_args__ = (
        Index("ix_documents_tenant_status", "tenant_id", "status"),
        Index("ix_documents_tenant_created", "tenant_id", "created_at"),
        Index("ix_documents_tenant_category", "tenant_id", "category"),
    )


class DocumentChunk(Base):
    """Document chunk with vector embedding for similarity search"""
    __tablename__ = "document_chunks"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    document_id = mapped_column(
        UUID(as_uuid=True),
        ForeignKey("documents.id", ondelete="CASCADE"),
        nullable=False,
        index=True,
    )
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    chunk_index = mapped_column(Integer, nullable=False)
    text = mapped_column(Text, nullable=False)
    token_count = mapped_column(Integer, default=0, nullable=False)
    embedding = mapped_column(
        Vector(1536), nullable=True
    )  # pgvector column
    chunk_metadata = mapped_column(JSON, default=dict)
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )

    # Relationships
    document = relationship(
        "Document", back_populates="chunks"
    )

    __table_args__ = (
        Index("ix_chunks_document_tenant", "document_id", "tenant_id"),
        Index("ix_chunks_embedding_hnsw", "embedding", postgresql_using="hnsw", postgresql_ops={"embedding": "vector_cosine_ops"}),
    )
