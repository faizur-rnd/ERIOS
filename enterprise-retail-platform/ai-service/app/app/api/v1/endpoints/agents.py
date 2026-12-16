"""
AI Agents endpoints with JWT authentication
"""
from typing import Any, Dict, List, Optional

import structlog
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.auth import get_current_tenant
from app.services.agents import AgentService

router = APIRouter()
logger = structlog.get_logger()


class AgentConfig(BaseModel):
    name: str = Field(..., min_length=1, max_length=100)
    description: Optional[str] = None
    type: str = Field(..., pattern="^(assistant|analyst|forecaster|planner|optimizer)$")
    model: str = "gpt-4o"
    temperature: float = Field(default=0.1, ge=0.0, le=2.0)
    max_tokens: int = Field(default=4096, ge=100, le=8192)
    system_prompt: Optional[str] = None
    tools: List[str] = Field(default_factory=list)
    knowledge_base_ids: List[str] = Field(default_factory=list)


class AgentResponse(BaseModel):
    agent_id: str
    tenant_id: Optional[str] = None
    name: str
    description: Optional[str] = None
    type: str
    status: str
    config: Dict[str, Any]
    created_at: str


class AgentExecutionRequest(BaseModel):
    agent_id: str
    input: str = Field(..., min_length=1, max_length=10000)
    context: Optional[Dict[str, Any]] = None
    conversation_id: Optional[str] = None
    stream: bool = False


class AgentExecutionResponse(BaseModel):
    execution_id: str
    agent_id: str
    status: str
    output: Optional[str] = None
    tool_calls: List[Dict[str, Any]] = Field(default_factory=list)
    token_usage: Dict[str, int]
    processing_time_ms: float
    error: Optional[str] = None


class ConversationMessage(BaseModel):
    role: str = Field(..., pattern="^(user|assistant|system|tool)$")
    content: str
    tool_calls: Optional[List[Dict[str, Any]]] = None
    tool_call_id: Optional[str] = None


@router.post("/", response_model=AgentResponse)
async def create_agent(
    config: AgentConfig,
    tenant_id: str = Depends(get_current_tenant),
    agent_service: AgentService = Depends(),
):
    """Create a new AI agent for the authenticated tenant"""
    try:
        config_dict = config.model_dump()
        config_dict["tenant_id"] = tenant_id
        from types import SimpleNamespace
        agent_config = SimpleNamespace(**config_dict)

        agent = await agent_service.create_agent(agent_config)
        return agent
    except Exception as e:
        logger.error("create_agent_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to create agent")


@router.get("/", response_model=List[AgentResponse])
async def list_agents(
    tenant_id: str = Depends(get_current_tenant),
    agent_type: Optional[str] = None,
    agent_service: AgentService = Depends(),
):
    """List agents for the authenticated tenant"""
    try:
        return await agent_service.list_agents(tenant_id, agent_type)
    except Exception as e:
        logger.error("list_agents_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to list agents")


@router.get("/types")
async def list_agent_types():
    """List available agent types"""
    return {
        "types": [
            {
                "type": "assistant",
                "name": "General Assistant",
                "description": "General purpose conversational AI",
                "default_tools": ["search", "calculator", "calendar"],
            },
            {
                "type": "analyst",
                "name": "Business Analyst",
                "description": "Data analysis and reporting",
                "default_tools": ["sql", "visualization", "statistical_analysis"],
            },
            {
                "type": "forecaster",
                "name": "Demand Forecaster",
                "description": "Sales and demand forecasting",
                "default_tools": ["forecasting", "trend_analysis", "scenario_planning"],
            },
            {
                "type": "planner",
                "name": "Operations Planner",
                "description": "Inventory and procurement planning",
                "default_tools": ["inventory_optimization", "procurement_planning", "reorder_calculation"],
            },
            {
                "type": "optimizer",
                "name": "Pricing Optimizer",
                "description": "Price optimization and promotion planning",
                "default_tools": ["price_elasticity", "promotion_analysis", "competitor_analysis"],
            },
        ]
    }


@router.get("/{agent_id}", response_model=AgentResponse)
async def get_agent(
    agent_id: str,
    tenant_id: str = Depends(get_current_tenant),
    agent_service: AgentService = Depends(),
):
    """Get agent details"""
    try:
        agent = await agent_service.get_agent(agent_id)
        if not agent:
            raise HTTPException(status_code=404, detail="Agent not found")
        # Verify tenant access
        if agent.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")
        return agent
    except HTTPException:
        raise
    except Exception as e:
        logger.error("get_agent_failed", error=str(e), agent_id=agent_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to get agent")


@router.put("/{agent_id}", response_model=AgentResponse)
async def update_agent(
    agent_id: str,
    config: AgentConfig,
    tenant_id: str = Depends(get_current_tenant),
    agent_service: AgentService = Depends(),
):
    """Update agent configuration"""
    try:
        # Verify agent belongs to tenant
        agent = await agent_service.get_agent(agent_id)
        if not agent:
            raise HTTPException(status_code=404, detail="Agent not found")
        if agent.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        config_dict = config.model_dump()
        config_dict["tenant_id"] = tenant_id
        from types import SimpleNamespace
        agent_config = SimpleNamespace(**config_dict)

        agent = await agent_service.update_agent(agent_id, agent_config)
        if not agent:
            raise HTTPException(status_code=404, detail="Agent not found")
        return agent
    except HTTPException:
        raise
    except Exception as e:
        logger.error("update_agent_failed", error=str(e), agent_id=agent_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to update agent")


@router.delete("/{agent_id}")
async def delete_agent(
    agent_id: str,
    tenant_id: str = Depends(get_current_tenant),
    agent_service: AgentService = Depends(),
):
    """Delete an agent"""
    try:
        # Verify agent belongs to tenant
        agent = await agent_service.get_agent(agent_id)
        if not agent:
            raise HTTPException(status_code=404, detail="Agent not found")
        if agent.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        success = await agent_service.delete_agent(agent_id, tenant_id=tenant_id)
        if not success:
            raise HTTPException(status_code=404, detail="Agent not found")
        return {"message": "Agent deleted successfully"}
    except HTTPException:
        raise
    except Exception as e:
        logger.error("delete_agent_failed", error=str(e), agent_id=agent_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to delete agent")


@router.post("/execute", response_model=AgentExecutionResponse)
async def execute_agent(
    request: AgentExecutionRequest,
    tenant_id: str = Depends(get_current_tenant),
    agent_service: AgentService = Depends(),
):
    """Execute an agent with input"""
    try:
        # Verify agent belongs to tenant
        agent = await agent_service.get_agent(request.agent_id)
        if not agent:
            raise HTTPException(status_code=404, detail="Agent not found")
        if agent.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        result = await agent_service.execute(request)
        return result
    except HTTPException:
        raise
    except Exception as e:
        logger.error("execute_agent_failed", error=str(e), agent_id=request.agent_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Agent execution failed")


@router.post("/execute/stream")
async def execute_agent_stream(
    request: AgentExecutionRequest,
    tenant_id: str = Depends(get_current_tenant),
    agent_service: AgentService = Depends(),
):
    """Execute an agent with streaming output"""
    if not request.stream:
        request.stream = True
    try:
        # Verify agent belongs to tenant
        agent = await agent_service.get_agent(request.agent_id)
        if not agent:
            raise HTTPException(status_code=404, detail="Agent not found")
        if agent.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        return await agent_service.execute_stream(request)
    except HTTPException:
        raise
    except Exception as e:
        logger.error("execute_agent_stream_failed", error=str(e), agent_id=request.agent_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Agent streaming execution failed")


@router.get("/{agent_id}/executions")
async def get_agent_executions(
    agent_id: str,
    limit: int = 50,
    offset: int = 0,
    tenant_id: str = Depends(get_current_tenant),
    agent_service: AgentService = Depends(),
):
    """Get execution history for an agent"""
    try:
        # Verify agent belongs to tenant
        agent = await agent_service.get_agent(agent_id)
        if not agent:
            raise HTTPException(status_code=404, detail="Agent not found")
        if agent.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        return await agent_service.get_executions(agent_id, limit, offset)
    except HTTPException:
        raise
    except Exception as e:
        logger.error("get_executions_failed", error=str(e), agent_id=agent_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to get executions")
