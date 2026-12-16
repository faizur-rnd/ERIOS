"""
AI Workflow & Tenant Model Configuration Endpoints
"""
from typing import Any, Dict, Optional

from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.auth import TokenData, get_current_tenant, get_current_token_data, require_role
from app.core.database import get_db
from app.services.workflows import WorkflowService

router = APIRouter()


class AiTenantSettingsUpdateRequest(BaseModel):
    chat_model: Optional[str] = Field(default=None, max_length=100)
    embedding_model: Optional[str] = Field(default=None, max_length=100)
    temperature: Optional[float] = Field(default=None, ge=0.0, le=2.0)
    max_tokens: Optional[int] = Field(default=None, ge=128, le=32768)
    hybrid_search_enabled: Optional[bool] = None
    hnsw_ef_search: Optional[int] = Field(default=None, ge=10, le=400)
    require_human_approval: Optional[bool] = None
    monthly_token_budget: Optional[int] = Field(default=None, ge=1000)
    system_prompt: Optional[str] = Field(default=None, max_length=4000)


class ExecuteWorkflowRequest(BaseModel):
    workflow_type: str = Field(..., min_length=3, max_length=100)
    input_payload: Dict[str, Any] = Field(default_factory=dict)


class WorkflowDecisionRequest(BaseModel):
    approve: bool
    comment: Optional[str] = Field(default=None, max_length=1000)


def get_workflow_service(db: AsyncSession = Depends(get_db)) -> WorkflowService:
    return WorkflowService(db)


@router.get("/settings")
async def get_ai_settings(
    tenant_id: str = Depends(get_current_tenant),
    service: WorkflowService = Depends(get_workflow_service),
):
    return await service.get_or_default_settings(tenant_id)


@router.put("/settings")
async def update_ai_settings(
    request: AiTenantSettingsUpdateRequest,
    token_data: TokenData = Depends(require_role("TENANT_ADMIN")),
    service: WorkflowService = Depends(get_workflow_service),
):
    return await service.upsert_settings(
        tenant_id=token_data.tenant_id,
        user_id=token_data.sub,
        data=request.model_dump(exclude_none=True),
    )


@router.post("/execute", status_code=status.HTTP_201_CREATED)
async def execute_workflow(
    request: ExecuteWorkflowRequest,
    token_data: TokenData = Depends(get_current_token_data),
    service: WorkflowService = Depends(get_workflow_service),
):
    return await service.start_workflow(
        tenant_id=token_data.tenant_id,
        user_id=token_data.sub,
        workflow_type=request.workflow_type,
        input_payload=request.input_payload,
    )


@router.get("/{workflow_id}")
async def get_workflow(
    workflow_id: str,
    tenant_id: str = Depends(get_current_tenant),
    service: WorkflowService = Depends(get_workflow_service),
):
    wf = await service.get_workflow(workflow_id=workflow_id, tenant_id=tenant_id)
    if wf is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Workflow not found")
    return wf


@router.post("/{workflow_id}/decision")
async def decide_workflow(
    workflow_id: str,
    request: WorkflowDecisionRequest,
    token_data: TokenData = Depends(require_role("TENANT_ADMIN")),
    service: WorkflowService = Depends(get_workflow_service),
):
    try:
        wf = await service.decide_workflow(
            workflow_id=workflow_id,
            tenant_id=token_data.tenant_id,
            reviewer_id=token_data.sub,
            approve=request.approve,
            comment=request.comment,
        )
    except ValueError as exc:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail=str(exc)) from exc
    if wf is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Workflow not found")
    return wf
