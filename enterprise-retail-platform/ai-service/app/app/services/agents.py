"""
Agent Service using PostgreSQL persistence
"""
import json
import time
import uuid
from datetime import datetime
from typing import Any, Dict, List, Optional

import structlog
from fastapi.responses import StreamingResponse
from openai import AsyncOpenAI
from sqlalchemy import select

from app.core.config import settings
from app.core.database import async_session_maker
from app.models.agents import Agent as AgentModel
from app.models.agents import AgentExecution as AgentExecutionModel
from app.services.audit import AuditAction, AuditSeverity, audit_service

logger = structlog.get_logger()


class AgentService:
    """Service for managing AI agents with PostgreSQL persistence"""

    def __init__(self):
        self.client = AsyncOpenAI(api_key=settings.OPENAI_API_KEY) if settings.OPENAI_API_KEY else None

    async def create_agent(self, config: Any) -> Dict[str, Any]:
        """Create a new agent"""
        async with async_session_maker() as db:
            config_dict = vars(config) if not isinstance(config, dict) else config

            tenant_id = config_dict.get("tenant_id", "system")
            user_id = config_dict.get("user_id", "system")

            agent = AgentModel(
                tenant_id=tenant_id,
                name=config_dict.get("name"),
                description=config_dict.get("description"),
                type=config_dict.get("type"),
                model=config_dict.get("model", "gpt-4o"),
                temperature=config_dict.get("temperature", 0.1),
                max_tokens=config_dict.get("max_tokens", 4096),
                system_prompt=config_dict.get("system_prompt"),
                tools=config_dict.get("tools", []),
                knowledge_base_ids=config_dict.get("knowledge_base_ids", []),
                config=config_dict,
            )
            db.add(agent)
            await db.commit()
            await db.refresh(agent)

            logger.info("agent_created", agent_id=str(agent.id), name=agent.name, type=agent.type)

            await audit_service.log_event(
                tenant_id=tenant_id,
                user_id=user_id,
                action=AuditAction.AGENT_CREATE,
                success=True,
                severity=AuditSeverity.INFO,
                resource_type="agent",
                resource_id=str(agent.id),
                metadata={
                    "name": agent.name,
                    "type": agent.type,
                    "model": agent.model,
                },
            )

            return self._to_dict(agent)

    async def list_agents(self, tenant_id: str, agent_type: Optional[str] = None) -> List[Dict[str, Any]]:
        """List agents for a tenant"""
        async with async_session_maker() as db:
            stmt = select(AgentModel).where(AgentModel.tenant_id == tenant_id)
            if agent_type:
                stmt = stmt.where(AgentModel.type == agent_type)

            res = await db.execute(stmt)
            agents = res.scalars().all()
            return [self._to_dict(a) for a in agents]

    async def get_agent(self, agent_id: str) -> Optional[Dict[str, Any]]:
        """Get agent by ID"""
        async with async_session_maker() as db:
            res = await db.execute(select(AgentModel).where(AgentModel.id == uuid.UUID(agent_id)))
            agent = res.scalars().first()
            if not agent:
                return None
            return self._to_dict(agent)

    async def update_agent(self, agent_id: str, config: Any) -> Optional[Dict[str, Any]]:
        """Update agent configuration"""
        async with async_session_maker() as db:
            res = await db.execute(select(AgentModel).where(AgentModel.id == uuid.UUID(agent_id)))
            agent = res.scalars().first()
            if not agent:
                return None

            config_dict = vars(config) if not isinstance(config, dict) else config
            for key, value in config_dict.items():
                if hasattr(agent, key) and key not in ("id", "tenant_id"):
                    setattr(agent, key, value)

            agent.config = config_dict
            agent.updated_at = datetime.utcnow()

            await db.commit()
            await db.refresh(agent)

            await audit_service.log_event(
                tenant_id=agent.tenant_id,
                user_id=config_dict.get("user_id", "system"),
                action=AuditAction.AGENT_UPDATE,
                success=True,
                severity=AuditSeverity.INFO,
                resource_type="agent",
                resource_id=agent_id,
                metadata={
                    "name": agent.name,
                    "type": agent.type,
                },
            )

            return self._to_dict(agent)

    async def delete_agent(self, agent_id: str, tenant_id: str = "system", user_id: str = "system") -> bool:
        """Delete an agent"""
        async with async_session_maker() as db:
            res = await db.execute(
                select(AgentModel).where(
                    AgentModel.id == uuid.UUID(agent_id),
                    AgentModel.tenant_id == tenant_id,
                )
            )
            agent = res.scalars().first()
            if not agent:
                return False

            agent_name = agent.name
            agent_type = agent.type

            await db.delete(agent)
            await db.commit()

            await audit_service.log_event(
                tenant_id=tenant_id,
                user_id=user_id,
                action=AuditAction.AGENT_DELETE,
                success=True,
                severity=AuditSeverity.INFO,
                resource_type="agent",
                resource_id=agent_id,
                metadata={
                    "name": agent_name,
                    "type": agent_type,
                },
            )

            return True

    async def execute(self, request: Any) -> Dict[str, Any]:
        """Execute an agent"""
        started = time.time()
        async with async_session_maker() as db:
            res = await db.execute(select(AgentModel).where(AgentModel.id == uuid.UUID(request.agent_id)))
            agent = res.scalars().first()
            if not agent:
                raise ValueError("Agent not found")

            execution = AgentExecutionModel(
                agent_id=agent.id,
                tenant_id=agent.tenant_id,
                conversation_id=uuid.UUID(request.conversation_id) if request.conversation_id else None,
                input=request.input,
                status="running",
            )
            db.add(execution)
            await db.commit()
            await db.refresh(execution)

            user_id = getattr(request, "user_id", "system")
            token_usage: Dict[str, int] = {"prompt_tokens": 0, "completion_tokens": 0, "total_tokens": 0}

            try:
                system_prompt = agent.system_prompt or (
                    f"You are {agent.name} ({agent.type}), an ERIOS retail enterprise advisor. "
                    "Provide structured analysis and recommendations; require human approval before state-changing actions."
                )
                if self.client:
                    completion = await self.client.chat.completions.create(
                        model=agent.model or settings.OPENAI_MODEL,
                        messages=[
                            {"role": "system", "content": system_prompt},
                            {"role": "user", "content": request.input},
                        ],
                        temperature=agent.temperature if agent.temperature is not None else settings.OPENAI_TEMPERATURE,
                        max_tokens=agent.max_tokens or settings.OPENAI_MAX_TOKENS,
                    )
                    execution.output = completion.choices[0].message.content or ""
                    if completion.usage:
                        token_usage = {
                            "prompt_tokens": completion.usage.prompt_tokens,
                            "completion_tokens": completion.usage.completion_tokens,
                            "total_tokens": completion.usage.total_tokens,
                        }
                else:
                    execution.output = (
                        f"[{agent.type.upper()} RECOMMENDATION - ADVISOR MODE] "
                        f"Analyzed request for agent '{agent.name}': {request.input[:200]}"
                    )
                    token_usage = {"prompt_tokens": len(request.input.split()), "completion_tokens": 24, "total_tokens": len(request.input.split()) + 24}

                execution.token_usage = token_usage
                execution.status = "completed"
                execution.completed_at = datetime.utcnow()
                await db.commit()
                await db.refresh(execution)
            except Exception as exc:
                execution.status = "failed"
                execution.error = str(exc)
                execution.completed_at = datetime.utcnow()
                await db.commit()
                await db.refresh(execution)

            elapsed_ms = round((time.time() - started) * 1000, 2)

            await audit_service.log_event(
                tenant_id=agent.tenant_id,
                user_id=user_id,
                action=AuditAction.AGENT_EXECUTE,
                success=execution.status == "completed",
                severity=AuditSeverity.INFO if execution.status == "completed" else AuditSeverity.WARNING,
                resource_type="agent_execution",
                resource_id=str(execution.id),
                metadata={
                    "agent_id": str(agent.id),
                    "agent_name": agent.name,
                    "conversation_id": request.conversation_id,
                },
            )

            return {
                "execution_id": str(execution.id),
                "agent_id": str(execution.agent_id),
                "status": execution.status,
                "output": execution.output,
                "tool_calls": execution.tool_calls or [],
                "token_usage": execution.token_usage or token_usage,
                "processing_time_ms": elapsed_ms,
                "error": execution.error,
            }

    async def execute_stream(self, request: Any) -> StreamingResponse:
        """Stream agent execution output as Server-Sent Events"""
        result = await self.execute(request)

        async def event_generator():
            output = result.get("output") or ""
            chunk_size = 64
            for i in range(0, max(1, len(output)), chunk_size):
                payload = {"execution_id": result["execution_id"], "delta": output[i : i + chunk_size]}
                yield f"data: {json.dumps(payload)}\n\n"
            yield f"data: {json.dumps({'done': True, 'status': result['status'], 'execution_id': result['execution_id']})}\n\n"

        return StreamingResponse(event_generator(), media_type="text/event-stream")

    async def get_executions(self, agent_id: str, limit: int = 50, offset: int = 0) -> List[Dict[str, Any]]:
        """List recent executions for an agent"""
        async with async_session_maker() as db:
            stmt = (
                select(AgentExecutionModel)
                .where(AgentExecutionModel.agent_id == uuid.UUID(agent_id))
                .order_by(AgentExecutionModel.started_at.desc())
                .offset(max(0, offset))
                .limit(min(200, max(1, limit)))
            )
            res = await db.execute(stmt)
            rows = res.scalars().all()
            return [
                {
                    "execution_id": str(e.id),
                    "agent_id": str(e.agent_id),
                    "tenant_id": e.tenant_id,
                    "status": e.status,
                    "output": e.output,
                    "tool_calls": e.tool_calls or [],
                    "token_usage": e.token_usage or {},
                    "error": e.error,
                    "started_at": e.started_at.isoformat() if e.started_at else None,
                    "completed_at": e.completed_at.isoformat() if e.completed_at else None,
                }
                for e in rows
            ]

    def _to_dict(self, agent: AgentModel) -> Dict[str, Any]:
        """Convert Agent model to dictionary"""
        return {
            "agent_id": str(agent.id),
            "tenant_id": str(agent.tenant_id),
            "name": agent.name,
            "description": agent.description,
            "type": agent.type,
            "status": agent.status,
            "config": agent.config or {},
            "created_at": agent.created_at.isoformat() if agent.created_at else "",
        }
