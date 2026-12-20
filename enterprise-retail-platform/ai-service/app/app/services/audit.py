"""
Audit Service for durable audit trail with configurable failure policies
"""
import asyncio
import uuid
from datetime import datetime, timedelta
from typing import Any, Dict, List, Optional

import structlog
from sqlalchemy import and_, func, select
from sqlalchemy.exc import SQLAlchemyError

from app.core.database import async_session_maker
from app.models.audit import (
    AuditAction,
    AuditEvent,
    AuditFailurePolicy,
    AuditSeverity,
    AuditWriteQueue,
)

logger = structlog.get_logger()


class AuditService:
    """
    Service for managing audit logging with configurable failure handling.

    Supports three failure policies:
    - BLOCK: Operation fails if audit cannot be written (strict compliance)
    - ALLOW: Operation succeeds, audit queued for async retry (high availability)
    - DEGRADE: Operation succeeds with degraded functionality, alert on-call
    """

    def __init__(self):
        self._worker_task: Optional[asyncio.Task] = None
        self._running = False
        self._worker_interval = 30  # seconds

    async def start_worker(self):
        """Start the background worker for processing audit write queue"""
        if self._running:
            return
        self._running = True
        self._worker_task = asyncio.create_task(self._process_queue_worker())
        logger.info("audit_queue_worker_started")

    async def stop_worker(self):
        """Stop the background worker"""
        self._running = False
        if self._worker_task:
            self._worker_task.cancel()
            try:
                await self._worker_task
            except asyncio.CancelledError:
                pass
        logger.info("audit_queue_worker_stopped")

    async def _process_queue_worker(self):
        """Background worker to process failed audit writes"""
        while self._running:
            try:
                await self.process_write_queue()
            except Exception as e:
                logger.error("audit_queue_worker_error", error=str(e))
            await asyncio.sleep(self._worker_interval)

    async def get_failure_policy(self, tenant_id: str) -> AuditFailurePolicy:
        """
        Get the audit failure policy for a tenant.
        Falls back to global policy (tenant_id=None) if no tenant-specific policy exists.
        """
        async with async_session_maker() as db:
            # Try tenant-specific policy first
            stmt = select(AuditFailurePolicy).where(
                and_(
                    AuditFailurePolicy.tenant_id == tenant_id,
                    AuditFailurePolicy.is_active.is_(True)
                )
            ).order_by(AuditFailurePolicy.created_at.desc())

            result = await db.execute(stmt)
            policy = result.scalars().first()

            if policy:
                return policy

            # Fall back to global policy
            stmt = select(AuditFailurePolicy).where(
                and_(
                    AuditFailurePolicy.tenant_id.is_(None),
                    AuditFailurePolicy.is_active.is_(True)
                )
            ).order_by(AuditFailurePolicy.created_at.desc())

            result = await db.execute(stmt)
            policy = result.scalars().first()

            if not policy:
                # Return default policy if none configured
                return AuditFailurePolicy(
                    id=uuid.uuid4(),
                    tenant_id=None,
                    policy_name="default",
                    description="Default audit failure policy",
                    on_audit_failure="BLOCK",
                    max_retries=3,
                    retry_delay_seconds=5,
                    retry_backoff_multiplier=2.0,
                    alert_on_failure=True,
                    alert_channels=[],
                    escalate_after_failures=5,
                    is_active=True,
                )

            return policy

    async def log_event(
        self,
        tenant_id: str,
        user_id: str,
        action: AuditAction,
        success: bool = True,
        severity: AuditSeverity = AuditSeverity.INFO,
        resource_type: Optional[str] = None,
        resource_id: Optional[str] = None,
        session_id: Optional[str] = None,
        request_id: Optional[str] = None,
        error_code: Optional[str] = None,
        error_message: Optional[str] = None,
        ip_address: Optional[str] = None,
        user_agent: Optional[str] = None,
        metadata: Optional[Dict[str, Any]] = None,
    ) -> Optional[AuditEvent]:
        """
        Log an audit event with configurable failure handling.

        Returns the created AuditEvent or None if queued for async write.
        Raises exception if policy is BLOCK and write fails.
        """
        event = AuditEvent(
            tenant_id=tenant_id,
            user_id=user_id,
            action=action,
            resource_type=resource_type,
            resource_id=resource_id,
            session_id=session_id,
            request_id=request_id,
            success=success,
            severity=severity,
            error_code=error_code,
            error_message=error_message,
            ip_address=ip_address,
            user_agent=user_agent,
            event_metadata=metadata or {},
        )

        # Try to write directly first
        try:
            return await self._write_event(event)
        except SQLAlchemyError as e:
            logger.warning("audit_write_failed", error=str(e), tenant_id=tenant_id)
            return await self._handle_write_failure(event, e)

    async def _write_event(self, event: AuditEvent) -> AuditEvent:
        """Write audit event to database"""
        async with async_session_maker() as db:
            db.add(event)
            await db.commit()
            await db.refresh(event)
            return event

    async def _handle_write_failure(
        self,
        event: AuditEvent,
        error: Exception,
    ) -> Optional[AuditEvent]:
        """
        Handle audit write failure based on configured policy.

        Returns the event if written successfully, None if queued.
        Raises if policy is BLOCK.
        """
        policy = await self.get_failure_policy(event.tenant_id)

        if policy.on_audit_failure == "BLOCK":
            # Strict compliance: block the operation
            logger.error("audit_block_operation",
                        tenant_id=event.tenant_id,
                        action=event.action.value,
                        error=str(error))
            raise Exception(f"Audit logging failed and policy is BLOCK: {error}")

        # ALLOW or DEGRADE: queue for async retry
        await self._queue_for_retry(event, str(error), policy)

        if policy.on_audit_failure == "DEGRADE" and policy.alert_on_failure:
            await self._send_alert(event, error, policy)

        # Return None to indicate event was queued, not written
        return None

    async def _queue_for_retry(
        self,
        event: AuditEvent,
        error: str,
        policy: AuditFailurePolicy,
    ):
        """Queue failed audit write for retry"""
        async with async_session_maker() as db:
            queue_item = AuditWriteQueue(
                tenant_id=event.tenant_id,
                event_data={
                    "tenant_id": event.tenant_id,
                    "user_id": event.user_id,
                    "action": event.action.value,
                    "resource_type": event.resource_type,
                    "resource_id": event.resource_id,
                    "session_id": event.session_id,
                    "request_id": event.request_id,
                    "success": event.success,
                    "severity": event.severity.value,
                    "error_code": event.error_code,
                    "error_message": event.error_message,
                    "ip_address": event.ip_address,
                    "user_agent": event.user_agent,
                    "metadata": event.event_metadata,
                    "created_at": event.created_at.isoformat() if event.created_at else datetime.utcnow().isoformat(),
                },
                retry_count=0,
                last_error=error,
                status="pending",
                next_retry_at=datetime.utcnow() + timedelta(seconds=policy.retry_delay_seconds),
            )
            db.add(queue_item)
            await db.commit()

    async def _send_alert(
        self,
        event: AuditEvent,
        error: Exception,
        policy: AuditFailurePolicy,
    ):
        """Send alert for audit failure (placeholder for integration)"""
        logger.warning("audit_failure_alert",
            tenant_id=event.tenant_id,
            action=event.action.value,
            error=str(error),
            channels=policy.alert_channels,
            escalation_policy=policy.escalation_policy_id
        )
        # TODO: Integrate with actual alerting systems (PagerDuty, Slack, email, etc.)

    async def process_write_queue(self) -> Dict[str, int]:
        """
        Process the audit write queue with retry logic.
        Returns statistics about processed items.
        """
        policy = await self.get_failure_policy("system")  # Use system policy for queue processing

        stats = {
            "processed": 0,
            "succeeded": 0,
            "failed": 0,
            "dead_letter": 0,
        }

        async with async_session_maker() as db:
            # Get pending items ready for retry
            stmt = select(AuditWriteQueue).where(
                and_(
                    AuditWriteQueue.status == "pending",
                    AuditWriteQueue.next_retry_at <= datetime.utcnow()
                )
            ).limit(100)  # Batch size

            result = await db.execute(stmt)
            items = result.scalars().all()

            for item in items:
                stats["processed"] += 1
                item.status = "processing"
                await db.commit()

                try:
                    # Reconstruct event from stored data
                    event_data = item.event_data
                    event = AuditEvent(
                        tenant_id=event_data["tenant_id"],
                        user_id=event_data["user_id"],
                        action=AuditAction(event_data["action"]),
                        resource_type=event_data.get("resource_type"),
                        resource_id=event_data.get("resource_id"),
                        session_id=event_data.get("session_id"),
                        request_id=event_data.get("request_id"),
                        success=event_data.get("success", True),
                        severity=AuditSeverity(event_data.get("severity", "info")),
                        error_code=event_data.get("error_code"),
                        error_message=event_data.get("error_message"),
                        ip_address=event_data.get("ip_address"),
                        user_agent=event_data.get("user_agent"),
                        event_metadata=event_data.get("metadata", {}),
                    )

                    # Try to write
                    await self._write_event(event)
                    item.status = "completed"
                    item.processed_at = datetime.utcnow()
                    stats["succeeded"] += 1

                except SQLAlchemyError as e:
                    item.retry_count += 1
                    item.last_error = str(e)

                    if item.retry_count >= policy.max_retries:
                        # Max retries exceeded - move to dead letter
                        item.status = "dead_letter"
                        stats["dead_letter"] += 1
                        logger.error("audit_queue_dead_letter",
                            queue_id=str(item.id),
                            tenant_id=item.tenant_id,
                            retries=item.retry_count,
                            error=str(e)
                        )
                    else:
                        # Schedule next retry with exponential backoff
                        delay = policy.retry_delay_seconds * (policy.retry_backoff_multiplier ** item.retry_count)
                        item.next_retry_at = datetime.utcnow() + timedelta(seconds=delay)
                        item.status = "pending"
                        stats["failed"] += 1

                    await db.commit()

        return stats

    async def get_audit_trail(
        self,
        tenant_id: str,
        user_id: Optional[str] = None,
        action: Optional[AuditAction] = None,
        resource_type: Optional[str] = None,
        resource_id: Optional[str] = None,
        start_date: Optional[datetime] = None,
        end_date: Optional[datetime] = None,
        success: Optional[bool] = None,
        severity: Optional[AuditSeverity] = None,
        limit: int = 100,
        offset: int = 0,
    ) -> List[AuditEvent]:
        """Query audit trail with filters"""
        async with async_session_maker() as db:
            stmt = select(AuditEvent).where(AuditEvent.tenant_id == tenant_id)

            if user_id:
                stmt = stmt.where(AuditEvent.user_id == user_id)
            if action:
                stmt = stmt.where(AuditEvent.action == action)
            if resource_type:
                stmt = stmt.where(AuditEvent.resource_type == resource_type)
            if resource_id:
                stmt = stmt.where(AuditEvent.resource_id == resource_id)
            if start_date:
                stmt = stmt.where(AuditEvent.created_at >= start_date)
            if end_date:
                stmt = stmt.where(AuditEvent.created_at <= end_date)
            if success is not None:
                stmt = stmt.where(AuditEvent.success == success)
            if severity:
                stmt = stmt.where(AuditEvent.severity == severity)

            stmt = stmt.order_by(AuditEvent.created_at.desc()).limit(limit).offset(offset)
            result = await db.execute(stmt)
            return result.scalars().all()

    async def get_audit_stats(
        self,
        tenant_id: str,
        start_date: Optional[datetime] = None,
        end_date: Optional[datetime] = None,
    ) -> Dict[str, Any]:
        """Get audit statistics for a tenant"""
        async with async_session_maker() as db:
            stmt = select(AuditEvent).where(AuditEvent.tenant_id == tenant_id)

            if start_date:
                stmt = stmt.where(AuditEvent.created_at >= start_date)
            if end_date:
                stmt = stmt.where(AuditEvent.created_at <= end_date)

            # Total events
            total_stmt = select(func.count()).select_from(stmt.subquery())
            total_result = await db.execute(total_stmt)
            total = total_result.scalar()

            # Events by action
            action_stmt = select(
                AuditEvent.action,
                func.count()
            ).where(AuditEvent.tenant_id == tenant_id).group_by(AuditEvent.action)
            if start_date:
                action_stmt = action_stmt.where(AuditEvent.created_at >= start_date)
            if end_date:
                action_stmt = action_stmt.where(AuditEvent.created_at <= end_date)
            action_result = await db.execute(action_stmt)
            by_action = {row[0].value: row[1] for row in action_result.all()}

            # Events by severity
            severity_stmt = select(
                AuditEvent.severity,
                func.count()
            ).where(AuditEvent.tenant_id == tenant_id).group_by(AuditEvent.severity)
            if start_date:
                severity_stmt = severity_stmt.where(AuditEvent.created_at >= start_date)
            if end_date:
                severity_stmt = severity_stmt.where(AuditEvent.created_at <= end_date)
            severity_result = await db.execute(severity_stmt)
            by_severity = {row[0].value: row[1] for row in severity_result.all()}

            # Success/failure counts
            success_stmt = select(
                AuditEvent.success,
                func.count()
            ).where(AuditEvent.tenant_id == tenant_id).group_by(AuditEvent.success)
            if start_date:
                success_stmt = success_stmt.where(AuditEvent.created_at >= start_date)
            if end_date:
                success_stmt = success_stmt.where(AuditEvent.created_at <= end_date)
            success_result = await db.execute(success_stmt)
            by_success = {str(row[0]): row[1] for row in success_result.all()}

            return {
                "total_events": total,
                "by_action": by_action,
                "by_severity": by_severity,
                "by_success": by_success,
            }

    async def create_failure_policy(
        self,
        tenant_id: Optional[str],
        policy_name: str,
        on_audit_failure: str = "BLOCK",
        max_retries: int = 3,
        retry_delay_seconds: int = 5,
        retry_backoff_multiplier: float = 2.0,
        alert_on_failure: bool = True,
        alert_channels: Optional[List[str]] = None,
        escalate_after_failures: int = 5,
        description: Optional[str] = None,
    ) -> AuditFailurePolicy:
        """Create a new audit failure policy"""
        async with async_session_maker() as db:
            policy = AuditFailurePolicy(
                tenant_id=tenant_id,
                policy_name=policy_name,
                description=description,
                on_audit_failure=on_audit_failure,
                max_retries=max_retries,
                retry_delay_seconds=retry_delay_seconds,
                retry_backoff_multiplier=retry_backoff_multiplier,
                alert_on_failure=alert_on_failure,
                alert_channels=alert_channels or [],
                escalate_after_failures=escalate_after_failures,
            )
            db.add(policy)
            await db.commit()
            await db.refresh(policy)
            return policy

    async def list_failure_policies(
        self,
        tenant_id: Optional[str],
        include_global: bool = True,
    ) -> List[AuditFailurePolicy]:
        """List audit failure policies visible to the caller's tenant."""
        async with async_session_maker() as db:
            if tenant_id is None:
                stmt = select(AuditFailurePolicy).order_by(AuditFailurePolicy.created_at.desc())
            elif include_global:
                stmt = select(AuditFailurePolicy).where(
                    (AuditFailurePolicy.tenant_id == tenant_id)
                    | (AuditFailurePolicy.tenant_id.is_(None))
                ).order_by(AuditFailurePolicy.created_at.desc())
            else:
                stmt = select(AuditFailurePolicy).where(
                    AuditFailurePolicy.tenant_id == tenant_id
                ).order_by(AuditFailurePolicy.created_at.desc())
            result = await db.execute(stmt)
            return list(result.scalars().all())

    async def get_queue_stats(self, tenant_id: Optional[str]) -> Dict[str, int]:
        """Return durable queue counts grouped by processing status."""
        async with async_session_maker() as db:
            stmt = select(AuditWriteQueue.status, func.count())
            if tenant_id is not None:
                stmt = stmt.where(AuditWriteQueue.tenant_id == tenant_id)
            stmt = stmt.group_by(AuditWriteQueue.status)
            result = await db.execute(stmt)
            counts = {row[0]: int(row[1]) for row in result.all()}
            return {
                "processed": counts.get("completed", 0) + counts.get("dead_letter", 0),
                "succeeded": counts.get("completed", 0),
                "failed": counts.get("pending", 0) + counts.get("processing", 0),
                "dead_letter": counts.get("dead_letter", 0),
            }

    async def update_failure_policy(
        self,
        policy_id: str,
        tenant_id: Optional[str] = None,
        is_platform_admin: bool = False,
        **updates: Any,
    ) -> Optional[AuditFailurePolicy]:
        """Update an audit failure policy with tenant ownership verification."""
        allowed_fields = {
            "on_audit_failure",
            "max_retries",
            "retry_delay_seconds",
            "retry_backoff_multiplier",
            "alert_on_failure",
            "alert_channels",
            "escalate_after_failures",
            "is_active",
            "description",
        }
        async with async_session_maker() as db:
            result = await db.execute(
                select(AuditFailurePolicy).where(AuditFailurePolicy.id == uuid.UUID(policy_id))
            )
            policy = result.scalars().first()
            if not policy:
                return None

            if not is_platform_admin and policy.tenant_id != tenant_id:
                raise PermissionError("Not authorized to modify this audit failure policy")

            for key, value in updates.items():
                if key in allowed_fields and hasattr(policy, key):
                    setattr(policy, key, value)

            policy.updated_at = datetime.utcnow()
            await db.commit()
            await db.refresh(policy)
            return policy


# Global instance
audit_service = AuditService()
