"""
Audit API endpoints for audit trail management
"""
from datetime import datetime
from typing import List, Optional

from fastapi import APIRouter, Depends, HTTPException, Query, Request
from pydantic import BaseModel, Field

from app.core.auth import TokenData, get_current_tenant, get_current_token_data, get_current_user
from app.models.audit import AuditAction, AuditSeverity
from app.services.audit import audit_service

router = APIRouter()

PLATFORM_ADMIN_ROLES = {"PLATFORM_SUPER_ADMIN", "SUPER_ADMIN", "PLATFORM_ADMIN"}


def _is_platform_admin(token_data: TokenData) -> bool:
    normalized = {r.removeprefix("ROLE_").upper() for r in token_data.roles}
    return bool(normalized & PLATFORM_ADMIN_ROLES)


# Request/Response models
class AuditEventCreate(BaseModel):
    """Create audit event request"""
    action: AuditAction
    success: bool = True
    severity: AuditSeverity = AuditSeverity.INFO
    resource_type: Optional[str] = None
    resource_id: Optional[str] = None
    session_id: Optional[str] = None
    error_code: Optional[str] = None
    error_message: Optional[str] = None
    metadata: Optional[dict] = None


class AuditEventResponse(BaseModel):
    """Audit event response"""
    id: str
    tenant_id: str
    user_id: str
    action: str
    resource_type: Optional[str]
    resource_id: Optional[str]
    session_id: Optional[str]
    request_id: Optional[str]
    success: bool
    severity: str
    error_code: Optional[str]
    error_message: Optional[str]
    ip_address: Optional[str]
    user_agent: Optional[str]
    metadata: dict
    created_at: str

    class Config:
        from_attributes = True


class AuditStatsResponse(BaseModel):
    """Audit statistics response"""
    total_events: int
    by_action: dict
    by_severity: dict
    by_success: dict


class FailurePolicyCreate(BaseModel):
    """Create failure policy request"""
    tenant_id: Optional[str] = None
    policy_name: str
    on_audit_failure: str = "BLOCK"  # BLOCK, ALLOW, DEGRADE
    max_retries: int = 3
    retry_delay_seconds: int = 5
    retry_backoff_multiplier: float = 2.0
    alert_on_failure: bool = True
    alert_channels: List[str] = Field(default_factory=list)
    escalate_after_failures: int = 5
    description: Optional[str] = None


class FailurePolicyResponse(BaseModel):
    """Failure policy response"""
    id: str
    tenant_id: Optional[str]
    policy_name: str
    on_audit_failure: str
    max_retries: int
    retry_delay_seconds: int
    retry_backoff_multiplier: float
    alert_on_failure: bool
    alert_channels: List[str]
    escalate_after_failures: int
    description: Optional[str]
    is_active: bool
    created_at: str
    updated_at: str

    class Config:
        from_attributes = True


class FailurePolicyUpdate(BaseModel):
    """Update failure policy request"""
    on_audit_failure: Optional[str] = None
    max_retries: Optional[int] = None
    retry_delay_seconds: Optional[int] = None
    retry_backoff_multiplier: Optional[float] = None
    alert_on_failure: Optional[bool] = None
    alert_channels: Optional[List[str]] = None
    escalate_after_failures: Optional[int] = None
    is_active: Optional[bool] = None
    description: Optional[str] = None


class QueueStatsResponse(BaseModel):
    """Queue processing statistics"""
    processed: int
    succeeded: int
    failed: int
    dead_letter: int


@router.post("/events", response_model=AuditEventResponse, status_code=201)
async def create_audit_event(
    event: AuditEventCreate,
    request: Request,
    tenant_id: str = Depends(get_current_tenant),
    user_id: str = Depends(get_current_user),
):
    """Create an audit event"""
    # Get request context
    client_ip = request.client.host if request.client else None
    user_agent = request.headers.get("user-agent")
    request_id = request.state.request_id if hasattr(request.state, "request_id") else None

    result = await audit_service.log_event(
        tenant_id=tenant_id,
        user_id=user_id,
        action=event.action,
        success=event.success,
        severity=event.severity,
        resource_type=event.resource_type,
        resource_id=event.resource_id,
        session_id=event.session_id,
        request_id=request_id,
        error_code=event.error_code,
        error_message=event.error_message,
        ip_address=client_ip,
        user_agent=user_agent,
        metadata=event.metadata,
    )

    if result is None:
        # Event was queued for async write
        raise HTTPException(
            status_code=202,
            detail="Audit event queued for async write"
        )

    return AuditEventResponse(
        id=str(result.id),
        tenant_id=result.tenant_id,
        user_id=result.user_id,
        action=result.action.value,
        resource_type=result.resource_type,
        resource_id=result.resource_id,
        session_id=result.session_id,
        request_id=result.request_id,
        success=result.success,
        severity=result.severity.value,
        error_code=result.error_code,
        error_message=result.error_message,
        ip_address=result.ip_address,
        user_agent=result.user_agent,
        metadata=result.event_metadata,
        created_at=result.created_at.isoformat(),
    )


@router.get("/events", response_model=List[AuditEventResponse])
async def list_audit_events(
    user_id: Optional[str] = Query(None),
    action: Optional[AuditAction] = Query(None),
    resource_type: Optional[str] = Query(None),
    resource_id: Optional[str] = Query(None),
    start_date: Optional[datetime] = Query(None),
    end_date: Optional[datetime] = Query(None),
    success: Optional[bool] = Query(None),
    severity: Optional[AuditSeverity] = Query(None),
    limit: int = Query(100, le=1000),
    offset: int = Query(0, ge=0),
    tenant_id: str = Depends(get_current_tenant),
):
    """List audit events with filters"""
    events = await audit_service.get_audit_trail(
        tenant_id=tenant_id,
        user_id=user_id,
        action=action,
        resource_type=resource_type,
        resource_id=resource_id,
        start_date=start_date,
        end_date=end_date,
        success=success,
        severity=severity,
        limit=limit,
        offset=offset,
    )

    return [
        AuditEventResponse(
            id=str(e.id),
            tenant_id=e.tenant_id,
            user_id=e.user_id,
            action=e.action.value,
            resource_type=e.resource_type,
            resource_id=e.resource_id,
            session_id=e.session_id,
            request_id=e.request_id,
            success=e.success,
            severity=e.severity.value,
            error_code=e.error_code,
            error_message=e.error_message,
            ip_address=e.ip_address,
            user_agent=e.user_agent,
            metadata=e.event_metadata,
            created_at=e.created_at.isoformat(),
        )
        for e in events
    ]


@router.get("/events/stats", response_model=AuditStatsResponse)
async def get_audit_stats(
    start_date: Optional[datetime] = Query(None),
    end_date: Optional[datetime] = Query(None),
    tenant_id: str = Depends(get_current_tenant),
):
    """Get audit statistics for a tenant"""
    stats = await audit_service.get_audit_stats(
        tenant_id=tenant_id,
        start_date=start_date,
        end_date=end_date,
    )
    return AuditStatsResponse(**stats)


# Failure Policy endpoints
@router.post("/policies", response_model=FailurePolicyResponse, status_code=201)
async def create_failure_policy(
    policy: FailurePolicyCreate,
    token_data: TokenData = Depends(get_current_token_data),
):
    """Create a new audit failure policy (platform admin only for global or cross-tenant policies)"""
    is_admin = _is_platform_admin(token_data)
    target_tenant_id = policy.tenant_id

    if target_tenant_id is None and not is_admin:
        raise HTTPException(
            status_code=403,
            detail="Platform administrator role required to create global audit policies",
        )
    if target_tenant_id is not None and target_tenant_id != token_data.tenant_id and not is_admin:
        raise HTTPException(
            status_code=403,
            detail="Not authorized to create audit policies for another tenant",
        )
    if policy.on_audit_failure not in {"BLOCK", "ALLOW", "DEGRADE"}:
        raise HTTPException(
            status_code=400,
            detail="on_audit_failure must be one of BLOCK, ALLOW, or DEGRADE",
        )

    created = await audit_service.create_failure_policy(
        tenant_id=target_tenant_id,
        policy_name=policy.policy_name,
        on_audit_failure=policy.on_audit_failure,
        max_retries=policy.max_retries,
        retry_delay_seconds=policy.retry_delay_seconds,
        retry_backoff_multiplier=policy.retry_backoff_multiplier,
        alert_on_failure=policy.alert_on_failure,
        alert_channels=policy.alert_channels,
        escalate_after_failures=policy.escalate_after_failures,
        description=policy.description,
    )
    return FailurePolicyResponse(
        id=str(created.id),
        tenant_id=created.tenant_id,
        policy_name=created.policy_name,
        on_audit_failure=created.on_audit_failure,
        max_retries=created.max_retries,
        retry_delay_seconds=created.retry_delay_seconds,
        retry_backoff_multiplier=created.retry_backoff_multiplier,
        alert_on_failure=created.alert_on_failure,
        alert_channels=created.alert_channels,
        escalate_after_failures=created.escalate_after_failures,
        description=created.description,
        is_active=created.is_active,
        created_at=created.created_at.isoformat(),
        updated_at=created.updated_at.isoformat(),
    )


@router.get("/policies", response_model=List[FailurePolicyResponse])
async def list_failure_policies(
    token_data: TokenData = Depends(get_current_token_data),
):
    """List audit failure policies visible to the caller's tenant (or all for platform admins)"""
    is_admin = _is_platform_admin(token_data)
    policies = await audit_service.list_failure_policies(
        tenant_id=None if is_admin else token_data.tenant_id,
        include_global=True,
    )
    return [
        FailurePolicyResponse(
            id=str(p.id),
            tenant_id=p.tenant_id,
            policy_name=p.policy_name,
            on_audit_failure=p.on_audit_failure,
            max_retries=p.max_retries,
            retry_delay_seconds=p.retry_delay_seconds,
            retry_backoff_multiplier=p.retry_backoff_multiplier,
            alert_on_failure=p.alert_on_failure,
            alert_channels=p.alert_channels,
            escalate_after_failures=p.escalate_after_failures,
            description=p.description,
            is_active=p.is_active,
            created_at=p.created_at.isoformat(),
            updated_at=p.updated_at.isoformat(),
        )
        for p in policies
    ]


@router.patch("/policies/{policy_id}", response_model=FailurePolicyResponse)
async def update_failure_policy(
    policy_id: str,
    policy: FailurePolicyUpdate,
    token_data: TokenData = Depends(get_current_token_data),
):
    """Update an audit failure policy with tenant ownership verification"""
    updates = policy.model_dump(exclude_unset=True)
    if "on_audit_failure" in updates and updates["on_audit_failure"] not in {"BLOCK", "ALLOW", "DEGRADE"}:
        raise HTTPException(
            status_code=400,
            detail="on_audit_failure must be one of BLOCK, ALLOW, or DEGRADE",
        )
    try:
        updated = await audit_service.update_failure_policy(
            policy_id,
            tenant_id=token_data.tenant_id,
            is_platform_admin=_is_platform_admin(token_data),
            **updates,
        )
    except PermissionError as exc:
        raise HTTPException(status_code=403, detail=str(exc))
    except ValueError:
        raise HTTPException(status_code=400, detail="Invalid policy ID format")

    if not updated:
        raise HTTPException(status_code=404, detail="Policy not found")
    return FailurePolicyResponse(
        id=str(updated.id),
        tenant_id=updated.tenant_id,
        policy_name=updated.policy_name,
        on_audit_failure=updated.on_audit_failure,
        max_retries=updated.max_retries,
        retry_delay_seconds=updated.retry_delay_seconds,
        retry_backoff_multiplier=updated.retry_backoff_multiplier,
        alert_on_failure=updated.alert_on_failure,
        alert_channels=updated.alert_channels,
        escalate_after_failures=updated.escalate_after_failures,
        description=updated.description,
        is_active=updated.is_active,
        created_at=updated.created_at.isoformat(),
        updated_at=updated.updated_at.isoformat(),
    )


# Queue management endpoints
@router.post("/queue/process", response_model=QueueStatsResponse)
async def process_audit_queue(
    token_data: TokenData = Depends(get_current_token_data),
):
    """Manually trigger audit queue processing (platform admin only)"""
    if not _is_platform_admin(token_data):
        raise HTTPException(
            status_code=403,
            detail="Platform administrator role required to trigger audit queue processing",
        )
    stats = await audit_service.process_write_queue()
    return QueueStatsResponse(**stats)


@router.get("/queue/stats", response_model=QueueStatsResponse)
async def get_queue_stats(
    token_data: TokenData = Depends(get_current_token_data),
):
    """Get audit write queue statistics scoped by tenant (or global for platform admins)"""
    is_admin = _is_platform_admin(token_data)
    stats = await audit_service.get_queue_stats(
        tenant_id=None if is_admin else token_data.tenant_id
    )
    return QueueStatsResponse(**stats)
