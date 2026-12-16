"""
AI tenant settings and stateful workflow execution models
"""
import uuid

from sqlalchemy import Boolean, DateTime, Float, Index, Integer, JSON, String, Text, func
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import mapped_column

from app.core.database import Base


class AiTenantSettings(Base):
    """Per-tenant AI model, retrieval, and governance settings."""

    __tablename__ = "ai_tenant_settings"

    tenant_id = mapped_column(String(100), primary_key=True)
    chat_model = mapped_column(String(100), nullable=False, default="gpt-4o-mini")
    embedding_model = mapped_column(String(100), nullable=False, default="text-embedding-3-small")
    temperature = mapped_column(Float, nullable=False, default=0.2)
    max_tokens = mapped_column(Integer, nullable=False, default=2048)
    hybrid_search_enabled = mapped_column(Boolean, nullable=False, default=True)
    hnsw_ef_search = mapped_column(Integer, nullable=False, default=100)
    require_human_approval = mapped_column(Boolean, nullable=False, default=True)
    monthly_token_budget = mapped_column(Integer, nullable=False, default=2000000)
    system_prompt = mapped_column(Text, nullable=True)
    updated_by = mapped_column(String(100), nullable=True)
    created_at = mapped_column(DateTime(timezone=True), server_default=func.now(), nullable=False)
    updated_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), onupdate=func.now(), nullable=False
    )


class AiWorkflowExecution(Base):
    """Stateful LangGraph workflow execution with human-in-the-loop approval tracking."""

    __tablename__ = "ai_workflow_executions"

    id = mapped_column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    user_id = mapped_column(String(100), nullable=False)
    workflow_type = mapped_column(String(100), nullable=False)
    status = mapped_column(String(40), nullable=False, default="PENDING_APPROVAL")
    requires_approval = mapped_column(Boolean, nullable=False, default=True)
    input_payload = mapped_column(JSON, nullable=False, default=dict)
    analysis_summary = mapped_column(Text, nullable=True)
    proposed_actions = mapped_column(JSON, nullable=False, default=list)
    execution_result = mapped_column(JSON, nullable=False, default=dict)
    approved_by = mapped_column(String(100), nullable=True)
    decision_comment = mapped_column(String(1000), nullable=True)
    decided_at = mapped_column(DateTime(timezone=True), nullable=True)
    created_at = mapped_column(DateTime(timezone=True), server_default=func.now(), nullable=False)
    updated_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), onupdate=func.now(), nullable=False
    )

    __table_args__ = (
        Index("idx_ai_workflow_executions_tenant_status", "tenant_id", "status"),
    )
