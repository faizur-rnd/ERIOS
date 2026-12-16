"""
Forecasting models
"""
import uuid

from sqlalchemy import (
    JSON,
    DateTime,
    Float,
    ForeignKey,
    Index,
    String,
    func,
)
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import mapped_column, relationship

from app.core.database import Base


class ForecastModel(Base):
    """Forecasting model metadata"""
    __tablename__ = "forecast_models"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    name = mapped_column(String(100), nullable=False)
    type = mapped_column(String(50), nullable=False)  # ensemble, lightgbm, etc.
    status = mapped_column(
        String(20), default="ready", nullable=False
    )  # training, ready, failed, deleted
    metrics = mapped_column(JSON, default=dict)
    feature_importance = mapped_column(JSON, default=dict)
    model_metadata = mapped_column(JSON, default=dict)
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )
    last_trained_at = mapped_column(
        DateTime(timezone=True), nullable=True
    )

    # Relationships
    predictions = relationship(
        "ForecastPrediction", back_populates="model", cascade="all, delete-orphan"
    )

    __table_args__ = (
        Index("ix_forecast_models_tenant_status", "tenant_id", "status"),
    )


class ForecastPrediction(Base):
    """Forecast prediction record"""
    __tablename__ = "forecast_predictions"

    id = mapped_column(
        UUID(as_uuid=True), primary_key=True, default=uuid.uuid4
    )
    model_id = mapped_column(
        UUID(as_uuid=True),
        ForeignKey("forecast_models.id", ondelete="CASCADE"),
        nullable=False,
        index=True,
    )
    tenant_id = mapped_column(String(100), nullable=False, index=True)
    store_id = mapped_column(String(100), nullable=True, index=True)
    product_id = mapped_column(String(100), nullable=True, index=True)
    category_id = mapped_column(String(100), nullable=True, index=True)
    prediction_date = mapped_column(
        DateTime(timezone=True), nullable=False, index=True
    )
    value = mapped_column(Float, nullable=False)
    lower_bound = mapped_column(Float, nullable=True)
    upper_bound = mapped_column(Float, nullable=True)
    prediction_metadata = mapped_column(JSON, default=dict)
    created_at = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )

    # Relationships
    model = relationship("ForecastModel", back_populates="predictions")

    __table_args__ = (
        Index("ix_forecasts_tenant_date", "tenant_id", "prediction_date"),
        Index("ix_forecasts_tenant_product_date", "tenant_id", "product_id", "prediction_date"),
    )
