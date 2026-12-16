"""
Conversation Service using PostgreSQL persistence
"""
import uuid
from datetime import datetime
from typing import Any, Dict, List, Optional

import structlog
from sqlalchemy import select

from app.core.database import async_session_maker
from app.models.conversations import Conversation, Message
from app.services.audit import AuditAction, AuditSeverity, audit_service

logger = structlog.get_logger()


class ConversationService:
    """Service for managing conversations with PostgreSQL persistence"""

    async def create(self, request: Any) -> Dict[str, Any]:
        """Create a new conversation"""
        async with async_session_maker() as db:
            conversation_id = uuid.uuid4()
            tenant_id = getattr(request, "tenant_id", "system")
            user_id = getattr(request, "user_id", "system-user")
            agent_id = getattr(request, "agent_id", None)
            if agent_id and isinstance(agent_id, str):
                agent_id = uuid.UUID(agent_id)

            conv = Conversation(
                id=conversation_id,
                tenant_id=tenant_id,
                user_id=user_id,
                agent_id=agent_id,
                title=getattr(request, "title", "New Conversation"),
                system_prompt=getattr(request, "system_prompt", None),
                status="active",
                conversation_metadata=getattr(request, "metadata", {}),
            )
            db.add(conv)
            await db.commit()
            await db.refresh(conv)

            logger.info("conversation_created", conversation_id=str(conv.id), tenant_id=tenant_id)

            # Audit log: conversation created
            await audit_service.log_event(
                tenant_id=tenant_id,
                user_id=user_id,
                action=AuditAction.CONVERSATION_CREATE,
                success=True,
                severity=AuditSeverity.INFO,
                resource_type="conversation",
                resource_id=str(conversation_id),
                metadata={
                    "title": getattr(request, "title", "New Conversation"),
                    "agent_id": str(agent_id) if agent_id else None,
                },
            )

            return self._to_dict(conv)

    async def list_conversations(
        self,
        tenant_id: str,
        user_id: Optional[str] = None,
        agent_id: Optional[str] = None,
        status: Optional[str] = None,
        limit: int = 50,
        offset: int = 0,
    ) -> List[Dict[str, Any]]:
        """List conversations with filters"""
        async with async_session_maker() as db:
            stmt = select(Conversation).where(Conversation.tenant_id == tenant_id)
            if user_id:
                stmt = stmt.where(Conversation.user_id == user_id)
            if agent_id:
                stmt = stmt.where(Conversation.agent_id == uuid.UUID(agent_id))
            if status:
                stmt = stmt.where(Conversation.status == status)

            stmt = stmt.order_by(Conversation.updated_at.desc()).limit(limit).offset(offset)
            res = await db.execute(stmt)
            conversations = res.scalars().all()

            return [self._to_dict(c) for c in conversations]

    async def get(self, conversation_id: str) -> Optional[Dict[str, Any]]:
        """Get conversation by ID"""
        async with async_session_maker() as db:
            res = await db.execute(select(Conversation).where(Conversation.id == uuid.UUID(conversation_id)))
            conv = res.scalars().first()
            if not conv:
                return None
            return self._to_dict(conv)

    async def update(self, conversation_id: str, request: Any) -> Optional[Dict[str, Any]]:
        """Update conversation"""
        async with async_session_maker() as db:
            res = await db.execute(select(Conversation).where(Conversation.id == uuid.UUID(conversation_id)))
            conv = res.scalars().first()
            if not conv:
                return None

            update_data = request.model_dump(exclude_unset=True)
            for key, value in update_data.items():
                if hasattr(conv, key):
                    setattr(conv, key, value)

            conv.updated_at = datetime.utcnow()
            await db.commit()
            await db.refresh(conv)
            return self._to_dict(conv)

    async def delete(self, conversation_id: str, tenant_id: str = "system", user_id: str = "system") -> bool:
        """Delete a conversation"""
        async with async_session_maker() as db:
            res = await db.execute(select(Conversation).where(Conversation.id == uuid.UUID(conversation_id)))
            conv = res.scalars().first()
            if not conv:
                return False

            await db.delete(conv)
            await db.commit()
            logger.info("conversation_deleted", conversation_id=conversation_id)

            # Audit log: conversation deleted
            await audit_service.log_event(
                tenant_id=tenant_id,
                user_id=user_id,
                action=AuditAction.CONVERSATION_DELETE,
                success=True,
                severity=AuditSeverity.INFO,
                resource_type="conversation",
                resource_id=conversation_id,
                metadata={
                    "title": conv.title,
                },
            )

            return True

    async def add_message(self, conversation_id: str, message: Any) -> Dict[str, Any]:
        """Add a message to a conversation"""
        async with async_session_maker() as db:
            res = await db.execute(select(Conversation).where(Conversation.id == uuid.UUID(conversation_id)))
            conv = res.scalars().first()
            if not conv:
                raise ValueError("Conversation not found")

            message_id = uuid.uuid4()
            msg = Message(
                id=message_id,
                conversation_id=uuid.UUID(conversation_id),
                tenant_id=conv.tenant_id,
                role=message.role,
                content=message.content,
                tool_calls=getattr(message, "tool_calls", None),
                tool_call_id=getattr(message, "tool_call_id", None),
                conversation_metadata=getattr(message, "metadata", {}),
            )
            db.add(msg)

            conv.message_count += 1
            conv.updated_at = datetime.utcnow()
            await db.commit()
            await db.refresh(msg)

            # Audit log: message added
            await audit_service.log_event(
                tenant_id=conv.tenant_id,
                user_id=conv.user_id,
                action=AuditAction.MESSAGE_ADD,
                success=True,
                severity=AuditSeverity.INFO,
                resource_type="message",
                resource_id=str(message_id),
                metadata={
                    "conversation_id": conversation_id,
                    "role": message.role,
                    "content_length": len(message.content),
                    "has_tool_calls": bool(getattr(message, "tool_calls", None)),
                },
            )

            return {
                "message_id": str(msg.id),
                "conversation_id": str(msg.conversation_id),
                "role": msg.role,
                "content": msg.content,
                "tool_calls": msg.tool_calls,
                "tool_call_id": msg.tool_call_id,
                "metadata": msg.conversation_metadata,
                "token_usage": msg.token_usage,
                "created_at": msg.created_at.isoformat() if msg.created_at else None,
            }

    async def get_messages(
        self,
        conversation_id: str,
        limit: int = 100,
        offset: int = 0,
    ) -> List[Dict[str, Any]]:
        """Get messages for a conversation"""
        async with async_session_maker() as db:
            stmt = select(Message).where(
                Message.conversation_id == uuid.UUID(conversation_id)
            ).order_by(Message.created_at.asc()).limit(limit).offset(offset)

            res = await db.execute(stmt)
            messages = res.scalars().all()

            return [
                {
                    "message_id": str(m.id),
                    "conversation_id": str(m.conversation_id),
                    "role": m.role,
                    "content": m.content,
                    "tool_calls": m.tool_calls,
                    "tool_call_id": m.tool_call_id,
                    "metadata": m.conversation_metadata,
                    "token_usage": m.token_usage,
                    "created_at": m.created_at.isoformat() if m.created_at else None,
                }
                for m in messages
            ]

    async def complete(self, conversation_id: str) -> Dict[str, Any]:
        """Mark conversation as complete"""
        async with async_session_maker() as db:
            res = await db.execute(select(Conversation).where(Conversation.id == uuid.UUID(conversation_id)))
            conv = res.scalars().first()
            if not conv:
                raise ValueError("Conversation not found")

            conv.status = "completed"
            conv.completed_at = datetime.utcnow()
            conv.updated_at = datetime.utcnow()
            await db.commit()
            await db.refresh(conv)
            return self._to_dict(conv)

    async def export(self, conversation_id: str, format: str, tenant_id: str = "system", user_id: str = "system") -> Dict[str, Any]:
        """Export conversation"""
        conv = await self.get(conversation_id)
        if not conv:
            raise ValueError("Conversation not found")

        messages = await self.get_messages(conversation_id, limit=1000)

        # Audit log: conversation exported
        await audit_service.log_event(
            tenant_id=tenant_id,
            user_id=user_id,
            action=AuditAction.CONVERSATION_EXPORT,
            success=True,
            severity=AuditSeverity.INFO,
            resource_type="conversation",
            resource_id=conversation_id,
            metadata={
                "format": format,
                "message_count": len(messages),
            },
        )

        if format == "json":
            return {
                "conversation": conv,
                "messages": messages,
                "exported_at": datetime.utcnow().isoformat(),
            }
        elif format == "txt":
            lines = [
                f"Conversation: {conv['title']}",
                f"ID: {conversation_id}",
                f"Created: {conv['created_at']}",
                f"Status: {conv['status']}",
                "",
            ]
            for msg in messages:
                lines.append(f"[{msg['role'].upper()}] {msg['content']}")
                lines.append("")
            return {"content": "\n".join(lines), "format": "txt"}
        elif format == "markdown":
            lines = [
                f"# {conv['title']}",
                f"**ID:** {conversation_id}",
                f"**Created:** {conv['created_at']}",
                f"**Status:** {conv['status']}",
                "",
            ]
            for msg in messages:
                role = msg["role"].capitalize()
                lines.append(f"## {role}")
                lines.append(msg["content"])
                lines.append("")
            return {"content": "\n".join(lines), "format": "markdown"}

        raise ValueError(f"Unsupported format: {format}")

    def _to_dict(self, conv: Conversation) -> Dict[str, Any]:
        """Convert Conversation model to dictionary"""
        return {
            "conversation_id": str(conv.id),
            "tenant_id": conv.tenant_id,
            "user_id": conv.user_id,
            "agent_id": str(conv.agent_id) if conv.agent_id else None,
            "title": conv.title,
            "status": conv.status,
            "message_count": conv.message_count,
            "total_tokens": conv.total_tokens,
            "created_at": conv.created_at.isoformat() if conv.created_at else None,
            "updated_at": conv.updated_at.isoformat() if conv.updated_at else None,
            "metadata": conv.conversation_metadata,
            "system_prompt": conv.system_prompt,
        }
