"""
Conversation and message models
"""
import uuid

from sqlalchemy import (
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


class Conversation(Base):
    """Conversation model for chat history"""
    __tablename__ = "conversations"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    user_id = mapped_column(String(100), nullable=False, index=True)
    agent_id = mapped_column(
        UUID(as_uuid=True), nullable=True, index=True
    )
    title = mapped_column(String(500), nullable=True)
    system_prompt = mapped_column(Text, nullable=True)
    status = mapped_column(
        String(20), default="active", nullable=False
    )  # active, archived, deleted
    message_count = mapped_column(Integer, default=0, nullable=False)
    total_tokens = mapped_column(Integer, default=0, nullable=False)
    conversation_metadata = mapped_column(JSON, default=dict)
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
    messages = relationship(
        "Message", back_populates="conversation", cascade="all, delete-orphan"
    )

    __table_args__ = (
        Index("ix_conversations_tenant_user", "tenant_id", "user_id"),
        Index("ix_conversations_tenant_status", "tenant_id", "status"),
        Index("ix_conversations_tenant_updated", "tenant_id", "updated_at"),
    )


class Message(Base):
    """Message model for conversation history"""
    __tablename__ = "messages"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    conversation_id = mapped_column(
        UUID(as_uuid=True),
        ForeignKey("conversations.id", ondelete="CASCADE"),
        nullable=False,
        index=True,
    )
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    role = mapped_column(
        String(20), nullable=False
    )  # user, assistant, system, tool
    content = mapped_column(Text, nullable=False)
    tool_calls = mapped_column(JSON, nullable=True)
    tool_call_id = mapped_column(String(100), nullable=True)
    token_usage = mapped_column(JSON, nullable=True)
    conversation_metadata = mapped_column(JSON, default=dict)
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )

    # Relationships
    conversation = relationship(
        "Conversation", back_populates="messages"
    )

    __table_args__ = (
        Index("ix_messages_conversation_created", "conversation_id", "created_at"),
        Index("ix_messages_tenant_created", "tenant_id", "created_at"),
    )
