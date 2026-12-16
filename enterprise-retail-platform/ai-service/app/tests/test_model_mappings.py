"""SQLAlchemy metadata and mapper regression checks."""
from pgvector.sqlalchemy import Vector
from sqlalchemy.orm import configure_mappers

from app.core.database import Base
from app.models import (
    AuditEvent,
    Conversation,
    Document,
    DocumentChunk,
    ForecastModel,
    ForecastPrediction,
    Message,
)


def test_all_models_import_and_mappers_configure():
    configure_mappers()
    expected_tables = {
        "documents", "document_chunks", "conversations", "messages", "agents",
        "agent_executions", "forecast_models", "forecast_predictions", "audit_events",
        "audit_failure_policies", "audit_write_queue",
    }
    assert set(Base.metadata.tables) == expected_tables


def test_vector_column_is_1536_dimensions():
    column_type = DocumentChunk.__table__.c.embedding.type
    assert isinstance(column_type, Vector)
    assert column_type.dim == 1536


def test_renamed_json_attributes_are_mapped_columns():
    mappings = [
        (Document, "doc_metadata"),
        (DocumentChunk, "chunk_metadata"),
        (Conversation, "conversation_metadata"),
        (Message, "conversation_metadata"),
        (ForecastModel, "model_metadata"),
        (ForecastPrediction, "prediction_metadata"),
        (AuditEvent, "event_metadata"),
    ]
    for model, attribute in mappings:
        assert attribute in model.__mapper__.attrs
        assert attribute in model.__table__.c


def test_document_chunk_foreign_key_cascades():
    foreign_key = next(iter(DocumentChunk.__table__.c.document_id.foreign_keys))
    assert foreign_key.target_fullname == "documents.id"
    assert foreign_key.ondelete == "CASCADE"
