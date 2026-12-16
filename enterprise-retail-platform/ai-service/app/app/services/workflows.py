"""
Stateful AI Workflow Service (LangGraph + Human-in-the-Loop Approval Gate)
"""
from datetime import datetime, timezone
from typing import Any, Dict, List, Optional, TypedDict
import uuid

import structlog
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.models.workflows import AiTenantSettings, AiWorkflowExecution
from app.services.audit import AuditAction, AuditSeverity, audit_service

logger = structlog.get_logger()


class WorkflowState(TypedDict, total=False):
    workflow_type: str
    tenant_id: str
    user_id: str
    input_payload: Dict[str, Any]
    requires_approval: bool
    analysis_summary: str
    proposed_actions: List[Dict[str, Any]]
    status: str


def _analyze_node(state: WorkflowState) -> WorkflowState:
    wf_type = state.get("workflow_type", "KNOWLEDGE_SYNTHESIS")
    payload = state.get("input_payload", {})

    if wf_type == "INVENTORY_REORDER_ADVISOR":
        sku = payload.get("sku", "UNKNOWN-SKU")
        store_id = payload.get("store_id", "ALL_STORES")
        qty = int(payload.get("recommended_qty", 50))
        summary = f"AI analysis recommends replenishing {qty} units of {sku} for scope {store_id}."
        actions = [
            {
                "classification": "AI_RECOMMENDATION",
                "action_type": "CREATE_REORDER_TRANSFER",
                "target_sku": sku,
                "store_id": store_id,
                "quantity": qty,
                "executed": False,
            }
        ]
    elif wf_type == "SUPPLIER_PO_PROPOSAL":
        supplier = payload.get("supplier_id", "UNSPECIFIED")
        amount = payload.get("estimated_total", 0)
        summary = f"AI analysis drafted a purchase order proposal for supplier {supplier} (est. {amount})."
        actions = [
            {
                "classification": "AI_RECOMMENDATION",
                "action_type": "ISSUE_PURCHASE_ORDER",
                "supplier_id": supplier,
                "estimated_total": amount,
                "executed": False,
            }
        ]
    else:
        topic = payload.get("topic", "Operational Insights")
        summary = f"AI knowledge synthesis prepared for '{topic}'."
        actions = [
            {
                "classification": "AI_GENERATED_INFORMATION",
                "action_type": "PUBLISH_BRIEFING",
                "topic": topic,
                "executed": False,
            }
        ]

    return {
        **state,
        "analysis_summary": summary,
        "proposed_actions": actions,
    }


def _gate_node(state: WorkflowState) -> WorkflowState:
    requires_approval = bool(state.get("requires_approval", True))
    return {
        **state,
        "status": "PENDING_APPROVAL" if requires_approval else "COMPLETED",
    }


def run_workflow_graph(initial_state: WorkflowState) -> WorkflowState:
    """Execute workflow using LangGraph StateGraph when available, with deterministic fallback."""
    try:
        from langgraph.graph import END, StateGraph

        builder = StateGraph(WorkflowState)
        builder.add_node("analyze", _analyze_node)
        builder.add_node("approval_gate", _gate_node)
        builder.set_entry_point("analyze")
        builder.add_edge("analyze", "approval_gate")
        builder.add_edge("approval_gate", END)
        graph = builder.compile()
        return graph.invoke(initial_state)
    except Exception:
        analyzed = _analyze_node(initial_state)
        return _gate_node(analyzed)


class WorkflowService:
    """Tenant-isolated AI workflow orchestration with mandatory human approval for mutations."""

    def __init__(self, db: AsyncSession):
        self.db = db

    async def get_or_default_settings(self, tenant_id: str) -> Dict[str, Any]:
        res = await self.db.execute(
            select(AiTenantSettings).where(AiTenantSettings.tenant_id == tenant_id)
        )
        cfg = res.scalar_one_or_none()
        if cfg is None:
            return {
                "tenant_id": tenant_id,
                "chat_model": "gpt-4o-mini",
                "embedding_model": "text-embedding-3-small",
                "temperature": 0.2,
                "max_tokens": 2048,
                "hybrid_search_enabled": True,
                "hnsw_ef_search": 100,
                "require_human_approval": True,
                "monthly_token_budget": 2000000,
                "system_prompt": None,
            }
        return self._settings_to_dict(cfg)

    async def upsert_settings(
        self, tenant_id: str, user_id: str, data: Dict[str, Any]
    ) -> Dict[str, Any]:
        res = await self.db.execute(
            select(AiTenantSettings).where(AiTenantSettings.tenant_id == tenant_id)
        )
        cfg = res.scalar_one_or_none()
        if cfg is None:
            cfg = AiTenantSettings(tenant_id=tenant_id)
            self.db.add(cfg)

        for field in (
            "chat_model",
            "embedding_model",
            "temperature",
            "max_tokens",
            "hybrid_search_enabled",
            "hnsw_ef_search",
            "require_human_approval",
            "monthly_token_budget",
            "system_prompt",
        ):
            if field in data and data[field] is not None:
                setattr(cfg, field, data[field])
        cfg.updated_by = user_id

        await self.db.flush()
        await self.db.refresh(cfg)

        await audit_service.log_event(
            tenant_id=tenant_id,
            user_id=user_id,
            action=AuditAction.CONFIG_UPDATED,
            success=True,
            severity=AuditSeverity.INFO,
            resource_type="ai_tenant_settings",
            resource_id=tenant_id,
            metadata={"chat_model": cfg.chat_model, "hnsw_ef_search": cfg.hnsw_ef_search},
        )
        return self._settings_to_dict(cfg)

    async def start_workflow(
        self, tenant_id: str, user_id: str, workflow_type: str, input_payload: Dict[str, Any]
    ) -> Dict[str, Any]:
        settings_dict = await self.get_or_default_settings(tenant_id)
        requires_approval = bool(settings_dict.get("require_human_approval", True))
        if workflow_type in {"INVENTORY_REORDER_ADVISOR", "SUPPLIER_PO_PROPOSAL"}:
            requires_approval = True

        result_state = run_workflow_graph(
            {
                "workflow_type": workflow_type,
                "tenant_id": tenant_id,
                "user_id": user_id,
                "input_payload": input_payload,
                "requires_approval": requires_approval,
            }
        )

        record = AiWorkflowExecution(
            tenant_id=tenant_id,
            user_id=user_id,
            workflow_type=workflow_type,
            status=result_state["status"],
            requires_approval=requires_approval,
            input_payload=input_payload,
            analysis_summary=result_state["analysis_summary"],
            proposed_actions=result_state["proposed_actions"],
            execution_result={
                "classification": "AI_RECOMMENDATION" if requires_approval else "AI_GENERATED_INFORMATION",
                "awaiting_human_approval": requires_approval,
            },
        )
        self.db.add(record)
        await self.db.flush()
        await self.db.refresh(record)

        await audit_service.log_event(
            tenant_id=tenant_id,
            user_id=user_id,
            action=AuditAction.AGENT_EXECUTED,
            success=True,
            severity=AuditSeverity.INFO,
            resource_type="ai_workflow",
            resource_id=str(record.id),
            metadata={"workflow_type": workflow_type, "status": record.status},
        )
        return self._workflow_to_dict(record)

    async def get_workflow(self, workflow_id: str, tenant_id: str) -> Optional[Dict[str, Any]]:
        wf_uuid = uuid.UUID(workflow_id)
        res = await self.db.execute(
            select(AiWorkflowExecution).where(
                AiWorkflowExecution.id == wf_uuid,
                AiWorkflowExecution.tenant_id == tenant_id,
            )
        )
        record = res.scalar_one_or_none()
        return self._workflow_to_dict(record) if record else None

    async def decide_workflow(
        self,
        workflow_id: str,
        tenant_id: str,
        reviewer_id: str,
        approve: bool,
        comment: Optional[str] = None,
    ) -> Optional[Dict[str, Any]]:
        wf_uuid = uuid.UUID(workflow_id)
        res = await self.db.execute(
            select(AiWorkflowExecution).where(
                AiWorkflowExecution.id == wf_uuid,
                AiWorkflowExecution.tenant_id == tenant_id,
            )
        )
        record = res.scalar_one_or_none()
        if record is None:
            return None
        if record.status != "PENDING_APPROVAL":
            raise ValueError(f"Workflow {workflow_id} is not pending approval (status={record.status})")

        record.approved_by = reviewer_id
        record.decision_comment = comment
        record.decided_at = datetime.now(timezone.utc)
        if approve:
            record.status = "APPROVED"
            record.execution_result = {
                "classification": "HUMAN_APPROVED_ACTION",
                "approved_by": reviewer_id,
                "ready_for_downstream_dispatch": True,
            }
        else:
            record.status = "REJECTED"
            record.execution_result = {
                "classification": "REJECTED_RECOMMENDATION",
                "rejected_by": reviewer_id,
            }

        await self.db.flush()
        await self.db.refresh(record)

        await audit_service.log_event(
            tenant_id=tenant_id,
            user_id=reviewer_id,
            action=AuditAction.AGENT_EXECUTED,
            success=True,
            severity=AuditSeverity.INFO,
            resource_type="ai_workflow_decision",
            resource_id=str(record.id),
            metadata={"decision": record.status, "comment": comment or ""},
        )
        return self._workflow_to_dict(record)

    @staticmethod
    def _settings_to_dict(cfg: AiTenantSettings) -> Dict[str, Any]:
        return {
            "tenant_id": cfg.tenant_id,
            "chat_model": cfg.chat_model,
            "embedding_model": cfg.embedding_model,
            "temperature": cfg.temperature,
            "max_tokens": cfg.max_tokens,
            "hybrid_search_enabled": cfg.hybrid_search_enabled,
            "hnsw_ef_search": cfg.hnsw_ef_search,
            "require_human_approval": cfg.require_human_approval,
            "monthly_token_budget": cfg.monthly_token_budget,
            "system_prompt": cfg.system_prompt,
        }

    @staticmethod
    def _workflow_to_dict(record: AiWorkflowExecution) -> Dict[str, Any]:
        return {
            "id": str(record.id),
            "tenant_id": record.tenant_id,
            "user_id": record.user_id,
            "workflow_type": record.workflow_type,
            "status": record.status,
            "requires_approval": record.requires_approval,
            "analysis_summary": record.analysis_summary,
            "proposed_actions": record.proposed_actions,
            "execution_result": record.execution_result,
            "approved_by": record.approved_by,
            "decision_comment": record.decision_comment,
            "decided_at": record.decided_at.isoformat() if record.decided_at else None,
            "created_at": record.created_at.isoformat() if record.created_at else None,
        }
