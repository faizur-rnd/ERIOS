"""
Forecasting endpoints with JWT authentication
"""
from datetime import date
from typing import Any, Dict, List, Optional

import structlog
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.auth import get_current_tenant
from app.services.forecasting import ForecastingService

router = APIRouter()
logger = structlog.get_logger()


class ForecastRequest(BaseModel):
    store_ids: Optional[List[str]] = None
    product_ids: Optional[List[str]] = None
    category_ids: Optional[List[str]] = None
    horizon_days: int = Field(default=30, ge=1, le=365)
    frequency: str = Field(default="D", pattern="^(D|W|M)$")
    model: Optional[str] = None  # lightgbm, xgboost, prophet, ensemble
    include_confidence_intervals: bool = True
    confidence_level: float = Field(default=0.95, ge=0.5, le=0.99)


class ForecastResponse(BaseModel):
    forecast_id: str
    status: str
    predictions: List[Dict[str, Any]]
    model_used: str
    metrics: Optional[Dict[str, float]] = None
    generated_at: str


class TrainingRequest(BaseModel):
    store_ids: Optional[List[str]] = None
    product_ids: Optional[List[str]] = None
    category_ids: Optional[List[str]] = None
    model: str = "ensemble"
    lookback_days: int = Field(default=365, ge=30, le=1095)
    validation_split: float = Field(default=0.2, ge=0.1, le=0.5)
    hyperparameter_tuning: bool = False


class TrainingResponse(BaseModel):
    training_id: str
    status: str
    model: str
    metrics: Dict[str, float]
    feature_importance: Optional[Dict[str, float]] = None
    completed_at: Optional[str] = None


class ModelInfo(BaseModel):
    model_id: str
    name: str
    type: str
    tenant_id: str
    status: str
    metrics: Dict[str, float]
    created_at: str
    last_trained_at: Optional[str] = None


@router.post("/forecast", response_model=ForecastResponse)
async def generate_forecast(
    request: ForecastRequest,
    tenant_id: str = Depends(get_current_tenant),
    forecasting_service: ForecastingService = Depends(),
):
    """
    Generate demand forecast
    Tenant is extracted from validated JWT token
    """
    try:
        # Add tenant_id to request
        request_dict = request.model_dump()
        request_dict["tenant_id"] = tenant_id
        from types import SimpleNamespace
        forecast_request = SimpleNamespace(**request_dict)

        result = await forecasting_service.forecast(forecast_request)
        return result
    except Exception as e:
        logger.error("forecast_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Forecast generation failed")


@router.post("/train", response_model=TrainingResponse)
async def train_model(
    request: TrainingRequest,
    tenant_id: str = Depends(get_current_tenant),
    forecasting_service: ForecastingService = Depends(),
):
    """
    Train a forecasting model
    Tenant is extracted from validated JWT token
    """
    try:
        request_dict = request.model_dump()
        request_dict["tenant_id"] = tenant_id
        from types import SimpleNamespace
        training_request = SimpleNamespace(**request_dict)

        result = await forecasting_service.train(training_request)
        return result
    except Exception as e:
        logger.error("training_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Model training failed")


@router.get("/models", response_model=List[ModelInfo])
async def list_models(
    tenant_id: str = Depends(get_current_tenant),
    forecasting_service: ForecastingService = Depends(),
):
    """List available forecasting models for the authenticated tenant"""
    try:
        return await forecasting_service.list_models(tenant_id)
    except Exception as e:
        logger.error("list_models_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to list models")


@router.get("/models/{model_id}")
async def get_model(
    model_id: str,
    tenant_id: str = Depends(get_current_tenant),
    forecasting_service: ForecastingService = Depends(),
):
    """Get model details"""
    try:
        model = await forecasting_service.get_model(model_id)
        if not model:
            raise HTTPException(status_code=404, detail="Model not found")
        # Verify tenant access
        if model.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")
        return model
    except HTTPException:
        raise
    except Exception as e:
        logger.error("get_model_failed", error=str(e), model_id=model_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to get model")


@router.delete("/models/{model_id}")
async def delete_model(
    model_id: str,
    tenant_id: str = Depends(get_current_tenant),
    forecasting_service: ForecastingService = Depends(),
):
    """Delete a model"""
    try:
        # First check model exists and belongs to tenant
        model = await forecasting_service.get_model(model_id)
        if not model:
            raise HTTPException(status_code=404, detail="Model not found")
        if model.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        success = await forecasting_service.delete_model(model_id)
        if not success:
            raise HTTPException(status_code=404, detail="Model not found")
        return {"message": "Model deleted successfully"}
    except HTTPException:
        raise
    except Exception as e:
        logger.error("delete_model_failed", error=str(e), model_id=model_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to delete model")


@router.post("/evaluate")
async def evaluate_model(
    model_id: str,
    test_start_date: date,
    test_end_date: date,
    tenant_id: str = Depends(get_current_tenant),
    forecasting_service: ForecastingService = Depends(),
):
    """Evaluate model on test data"""
    try:
        # Verify model belongs to tenant
        model = await forecasting_service.get_model(model_id)
        if not model:
            raise HTTPException(status_code=404, detail="Model not found")
        if model.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        result = await forecasting_service.evaluate(model_id, test_start_date, test_end_date)
        return result
    except HTTPException:
        raise
    except Exception as e:
        logger.error("evaluate_failed", error=str(e), model_id=model_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Model evaluation failed")


@router.get("/feature-importance/{model_id}")
async def get_feature_importance(
    model_id: str,
    top_n: int = 20,
    tenant_id: str = Depends(get_current_tenant),
    forecasting_service: ForecastingService = Depends(),
):
    """Get feature importance for a model"""
    try:
        model = await forecasting_service.get_model(model_id)
        if not model:
            raise HTTPException(status_code=404, detail="Model not found")
        if model.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        return await forecasting_service.get_feature_importance(model_id, top_n)
    except HTTPException:
        raise
    except Exception as e:
        logger.error("feature_importance_failed", error=str(e), model_id=model_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to get feature importance")
