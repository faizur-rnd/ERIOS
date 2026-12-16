"""
Audit logging models for durable audit trail
"""
import uuid
from enum import Enum as PyEnum

from sqlalchemy import (
    JSON,
    Boolean,
    DateTime,
    Float,
    Index,
    Integer,
    String,
    Text,
    func,
)
from sqlalchemy import Enum as SQLEnum
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import mapped_column

from app.core.database import Base


class AuditAction(PyEnum):
    """Types of auditable actions"""
    # Authentication
    LOGIN = "login"
    LOGOUT = "logout"
    TOKEN_REFRESH = "token_refresh"
    AUTH_FAILED = "auth_failed"

    # Document operations
    DOCUMENT_INGEST = "document_ingest"
    DOCUMENT_DELETE = "document_delete"
    DOCUMENT_SEARCH = "document_search"
    DOCUMENT_ACCESS = "document_access"

    # RAG operations
    RAG_QUERY = "rag_query"
    HYBRID_SEARCH = "hybrid_search"
    EMBEDDING_GENERATE = "embedding_generate"

    # Conversation operations
    CONVERSATION_CREATE = "conversation_create"
    CONVERSATION_UPDATE = "conversation_update"
    CONVERSATION_DELETE = "conversation_delete"
    CONVERSATION_EXPORT = "conversation_export"
    MESSAGE_ADD = "message_add"

    # Agent operations
    AGENT_CREATE = "agent_create"
    AGENT_UPDATE = "agent_update"
    AGENT_DELETE = "agent_delete"
    AGENT_EXECUTE = "agent_execute"

    # Forecasting operations
    FORECAST_CREATE = "forecast_create"
    FORECAST_TRAIN = "forecast_train"
    MODEL_CREATE = "model_create"
    MODEL_DELETE = "model_delete"

    # Admin operations
    TENANT_CONFIG_CHANGE = "tenant_config_change"
    USER_ROLE_CHANGE = "user_role_change"
    SYSTEM_CONFIG_CHANGE = "system_config_change"


class AuditSeverity(PyEnum):
    """Audit event severity levels"""
    INFO = "info"
    WARNING = "warning"
    ERROR = "error"
    CRITICAL = "critical"


class AuditEvent(Base):
    """
    Immutable audit event log.
    Written once, never updated or deleted.
    """
    __tablename__ = "audit_events"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    # Core identification
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    user_id = mapped_column(String(100), nullable=False, index=True)
    session_id = mapped_column(String(100), nullable=True, index=True)
    request_id = mapped_column(String(100), nullable=True, index=True)

    # Action details
    action = mapped_column(
        SQLEnum(AuditAction), nullable=False, index=True
    )
    resource_type = mapped_column(String(50), nullable=True, index=True)
    resource_id = mapped_column(String(100), nullable=True, index=True)

    # Outcome
    success = mapped_column(Boolean, nullable=False, default=True, index=True)
    severity = mapped_column(
        SQLEnum(AuditSeverity), nullable=False, default=AuditSeverity.INFO
    )
    error_code = mapped_column(String(50), nullable=True)
    error_message = mapped_column(Text, nullable=True)

    # Context
    ip_address = mapped_column(String(45), nullable=True)
    user_agent = mapped_column(Text, nullable=True)
    event_metadata = mapped_column(JSON, default=dict)

    # Timestamps
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False, index=True
    )

    __table_args__ = (
        Index("ix_audit_tenant_created", "tenant_id", "created_at"),
        Index("ix_audit_user_created", "user_id", "created_at"),
        Index("ix_audit_action_created", "action", "created_at"),
        Index("ix_audit_tenant_action", "tenant_id", "action"),
        Index("ix_audit_success_created", "success", "created_at"),
    )


class AuditFailurePolicy(Base):
    """
    Configuration for audit failure handling policies.
    Determines system behavior when audit logging fails.
    """
    __tablename__ = "audit_failure_policies"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    tenant_id = mapped_column(
        String(100), nullable=True, index=True
    )  # None = global policy
    policy_name = mapped_column(String(100), nullable=False)
    description = mapped_column(Text, nullable=True)

    # Failure handling behavior
    # BLOCK: Block the operation if audit cannot be written (strict compliance)
    # ALOW: Allow operation but queue audit for async retry (availability)
    # DEGRADE: Allow with degraded functionality, alert on-call
    on_audit_failure = mapped_column(
        String(20), default="BLOCK", nullable=False
    )  # BLOCK, ALLOW, DEGRADE

    # Retry configuration
    max_retries = mapped_column(Integer, default=3, nullable=False)
    retry_delay_seconds = mapped_column(Integer, default=5, nullable=False)
    retry_backoff_multiplier = mapped_column(Float, default=2.0, nullable=False)

    # Alerting
    alert_on_failure = mapped_column(Boolean, default=True, nullable=False)
    alert_channels = mapped_column(JSON, default=list)  # email, pagerduty, slack, etc.

    # Escalation
    escalate_after_failures = mapped_column(Integer, default=5, nullable=False)
    escalation_policy_id = mapped_column(String(100), nullable=True)

    # State
    is_active = mapped_column(Boolean, default=True, nullable=False)
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )
    updated_at = mapped_column(
        DateTime(timezone=True),
        server_default=func.now(),
        onupdate=func.now(),
        nullable=False,
    )

    __table_args__ = (
        Index("ix_audit_policy_tenant_active", "tenant_id", "is_active"),
    )


class AuditWriteQueue(Base):
    """
    Queue for failed audit writes that need retry.
    Used when policy is ALLOW or DEGRADE.
    """
    __tablename__ = "audit_write_queue"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    event_data = mapped_column(JSON, nullable=False)
    retry_count = mapped_column(Integer, default=0, nullable=False)
    last_error = mapped_column(Text, nullable=True)
    status = mapped_column(
        String(20), default="pending", nullable=False
    )  # pending, processing, completed, dead_letter
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False, index=True
    )
    next_retry_at = mapped_column(
        DateTime(timezone=True), nullable=True, index=True
    )
    processed_at = mapped_column(
        DateTime(timezone=True), nullable=True
    )

    __table_args__ = (
        Index("ix_audit_queue_status_retry", "status", "next_retry_at"),
    )
