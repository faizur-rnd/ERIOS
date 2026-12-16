"""
Agent models for AI agents management
"""
import uuid

from sqlalchemy import (
    ARRAY,
    JSON,
    DateTime,
    Float,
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


class Agent(Base):
    """AI Agent model"""
    __tablename__ = "agents"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    name = mapped_column(String(100), nullable=False)
    description = mapped_column(Text, nullable=True)
    type = mapped_column(
        String(50), nullable=False
    )  # assistant, analyst, forecaster, planner, optimizer
    model = mapped_column(String(100), default="gpt-4o", nullable=False)
    temperature = mapped_column(Float, default=0.1, nullable=False)
    max_tokens = mapped_column(Integer, default=4096, nullable=False)
    system_prompt = mapped_column(Text, nullable=True)
    tools = mapped_column(ARRAY(String), default=list)
    knowledge_base_ids = mapped_column(ARRAY(String), default=list)
    status = mapped_column(
        String(20), default="active", nullable=False
    )  # active, inactive, deleted
    config = mapped_column(JSON, default=dict)
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )
    updated_at = mapped_column(
        DateTime(timezone=True),
        server_default=func.now(),
        onupdate=func.now(),
        nullable=False,
    )

    # Relationships
    executions = relationship(
        "AgentExecution", back_populates="agent", cascade="all, delete-orphan"
    )

    __table_args__ = (
        Index("ix_agents_tenant_type", "tenant_id", "type"),
        Index("ix_agents_tenant_status", "tenant_id", "status"),
    )


class AgentExecution(Base):
    """Agent execution record"""
    __tablename__ = "agent_executions"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    agent_id = mapped_column(
        UUID(as_uuid=True),
        ForeignKey("agents.id", ondelete="CASCADE"),
        nullable=False,
        index=True,
    )
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    conversation_id = mapped_column(
        UUID(as_uuid=True), nullable=True, index=True
    )
    input = mapped_column(Text, nullable=False)
    output = mapped_column(Text, nullable=True)
    status = mapped_column(
        String(20), default="pending", nullable=False
    )  # pending, running, completed, failed
    tool_calls = mapped_column(JSON, default=list)
    token_usage = mapped_column(JSON, default=dict)
    processing_time_ms = mapped_column(Float, default=0.0, nullable=False)
    error = mapped_column(Text, nullable=True)
    context = mapped_column(JSON, default=dict)
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )
    completed_at = mapped_column(
        DateTime(timezone=True), nullable=True
    )

    # Relationships
    agent = relationship("Agent", back_populates="executions")

    __table_args__ = (
        Index("ix_executions_agent_created", "agent_id", "created_at"),
        Index("ix_executions_tenant_created", "tenant_id", "created_at"),
    )
