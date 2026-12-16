"""
Conversations endpoints with JWT authentication
"""
from typing import Any, Dict, List, Optional

import structlog
from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, Field

from app.core.auth import get_current_tenant
from app.services.conversations import ConversationService

router = APIRouter()
logger = structlog.get_logger()


class MessageCreate(BaseModel):
    role: str = Field(..., pattern="^(user|assistant|system|tool)$")
    content: str = Field(..., min_length=1, max_length=50000)
    tool_calls: Optional[List[Dict[str, Any]]] = None
    tool_call_id: Optional[str] = None
    metadata: Optional[Dict[str, Any]] = None


class MessageResponse(BaseModel):
    message_id: str
    conversation_id: str
    role: str
    content: str
    tool_calls: Optional[List[Dict[str, Any]]] = None
    tool_call_id: Optional[str] = None
    metadata: Optional[Dict[str, Any]] = None
    token_usage: Optional[Dict[str, int]] = None
    created_at: str


class ConversationCreate(BaseModel):
    user_id: str
    agent_id: Optional[str] = None
    title: Optional[str] = None
    system_prompt: Optional[str] = None
    metadata: Optional[Dict[str, Any]] = None


class ConversationResponse(BaseModel):
    conversation_id: str
    tenant_id: str
    user_id: str
    agent_id: Optional[str] = None
    title: Optional[str] = None
    status: str
    message_count: int
    total_tokens: int
    created_at: str
    updated_at: str
    metadata: Optional[Dict[str, Any]] = None


class ConversationUpdate(BaseModel):
    title: Optional[str] = None
    status: Optional[str] = Field(default=None, pattern="^(active|archived|deleted)$")
    metadata: Optional[Dict[str, Any]] = None


@router.post("/", response_model=ConversationResponse)
async def create_conversation(
    request: ConversationCreate,
    tenant_id: str = Depends(get_current_tenant),
    conversation_service: ConversationService = Depends(),
):
    """Create a new conversation for the authenticated tenant"""
    try:
        request_dict = request.model_dump()
        request_dict["tenant_id"] = tenant_id
        from types import SimpleNamespace
        conv_request = SimpleNamespace(**request_dict)

        conversation = await conversation_service.create(conv_request)
        return conversation
    except Exception as e:
        logger.error("create_conversation_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to create conversation")


@router.get("/", response_model=List[ConversationResponse])
async def list_conversations(
    tenant_id: str = Depends(get_current_tenant),
    user_id: Optional[str] = None,
    agent_id: Optional[str] = None,
    status: Optional[str] = None,
    limit: int = Query(default=50, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    conversation_service: ConversationService = Depends(),
):
    """List conversations for the authenticated tenant"""
    try:
        return await conversation_service.list_conversations(
            tenant_id=tenant_id,
            user_id=user_id,
            agent_id=agent_id,
            status=status,
            limit=limit,
            offset=offset,
        )
    except Exception as e:
        logger.error("list_conversations_failed", error=str(e), tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to list conversations")


@router.get("/{conversation_id}", response_model=ConversationResponse)
async def get_conversation(
    conversation_id: str,
    tenant_id: str = Depends(get_current_tenant),
    conversation_service: ConversationService = Depends(),
):
    """Get conversation details"""
    try:
        conversation = await conversation_service.get(conversation_id)
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        # Verify tenant access
        if conversation.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")
        return conversation
    except HTTPException:
        raise
    except Exception as e:
        logger.error("get_conversation_failed", error=str(e), conversation_id=conversation_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to get conversation")


@router.put("/{conversation_id}", response_model=ConversationResponse)
async def update_conversation(
    conversation_id: str,
    request: ConversationUpdate,
    tenant_id: str = Depends(get_current_tenant),
    conversation_service: ConversationService = Depends(),
):
    """Update conversation"""
    try:
        # Verify conversation belongs to tenant
        conversation = await conversation_service.get(conversation_id)
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        if conversation.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        conversation = await conversation_service.update(conversation_id, request)
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        return conversation
    except HTTPException:
        raise
    except Exception as e:
        logger.error("update_conversation_failed", error=str(e), conversation_id=conversation_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to update conversation")


@router.delete("/{conversation_id}")
async def delete_conversation(
    conversation_id: str,
    tenant_id: str = Depends(get_current_tenant),
    conversation_service: ConversationService = Depends(),
):
    """Delete a conversation"""
    try:
        # Verify conversation belongs to tenant
        conversation = await conversation_service.get(conversation_id)
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        if conversation.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        success = await conversation_service.delete(conversation_id)
        if not success:
            raise HTTPException(status_code=404, detail="Conversation not found")
        return {"message": "Conversation deleted successfully"}
    except HTTPException:
        raise
    except Exception as e:
        logger.error("delete_conversation_failed", error=str(e), conversation_id=conversation_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to delete conversation")


@router.post("/{conversation_id}/messages", response_model=MessageResponse)
async def add_message(
    conversation_id: str,
    message: MessageCreate,
    tenant_id: str = Depends(get_current_tenant),
    conversation_service: ConversationService = Depends(),
):
    """Add a message to a conversation"""
    try:
        # Verify conversation belongs to tenant
        conversation = await conversation_service.get(conversation_id)
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        if conversation.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        result = await conversation_service.add_message(conversation_id, message)
        return result
    except HTTPException:
        raise
    except Exception as e:
        logger.error("add_message_failed", error=str(e), conversation_id=conversation_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to add message")


@router.get("/{conversation_id}/messages", response_model=List[MessageResponse])
async def get_messages(
    conversation_id: str,
    limit: int = Query(default=100, ge=1, le=500),
    offset: int = Query(default=0, ge=0),
    tenant_id: str = Depends(get_current_tenant),
    conversation_service: ConversationService = Depends(),
):
    """Get messages for a conversation"""
    try:
        # Verify conversation belongs to tenant
        conversation = await conversation_service.get(conversation_id)
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        if conversation.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        return await conversation_service.get_messages(conversation_id, limit, offset)
    except HTTPException:
        raise
    except Exception as e:
        logger.error("get_messages_failed", error=str(e), conversation_id=conversation_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to get messages")


@router.post("/{conversation_id}/complete")
async def complete_conversation(
    conversation_id: str,
    tenant_id: str = Depends(get_current_tenant),
    conversation_service: ConversationService = Depends(),
):
    """Mark conversation as complete"""
    try:
        # Verify conversation belongs to tenant
        conversation = await conversation_service.get(conversation_id)
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        if conversation.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        result = await conversation_service.complete(conversation_id)
        return result
    except HTTPException:
        raise
    except Exception as e:
        logger.error("complete_conversation_failed", error=str(e), conversation_id=conversation_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to complete conversation")


@router.get("/{conversation_id}/export")
async def export_conversation(
    conversation_id: str,
    format: str = Query(default="json", pattern="^(json|txt|markdown)$"),
    tenant_id: str = Depends(get_current_tenant),
    conversation_service: ConversationService = Depends(),
):
    """Export conversation in various formats"""
    try:
        # Verify conversation belongs to tenant
        conversation = await conversation_service.get(conversation_id)
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        if conversation.get("tenant_id") != tenant_id:
            raise HTTPException(status_code=403, detail="Access denied")

        return await conversation_service.export(conversation_id, format)
    except HTTPException:
        raise
    except Exception as e:
        logger.error("export_conversation_failed", error=str(e), conversation_id=conversation_id, tenant_id=tenant_id)
        raise HTTPException(status_code=500, detail="Failed to export conversation")
