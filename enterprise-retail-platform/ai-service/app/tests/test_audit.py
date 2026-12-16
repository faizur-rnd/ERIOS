"""
Tests for AI Service Audit Functionality
"""
import uuid
from datetime import datetime
from unittest.mock import AsyncMock, MagicMock, patch

import pytest

from app.models.audit import AuditAction, AuditEvent, AuditSeverity
from app.services.audit import AuditService


class TestAuditService:
    """Tests for AuditService"""

    @pytest.fixture
    def audit_service(self):
        """Create AuditService instance"""
        return AuditService()

    @pytest.fixture
    def mock_db_session(self):
        """Create mock database session"""
        session = AsyncMock()
        session.add = MagicMock()
        session.commit = AsyncMock()
        session.refresh = AsyncMock()
        session.execute = AsyncMock()
        session.rollback = AsyncMock()
        return session

    @pytest.mark.asyncio
    async def test_log_event_success(self, audit_service, mock_db_session):
        """Test successful audit event logging"""
        with patch("app.services.audit.async_session_maker") as mock_session_maker:
            mock_session_maker.return_value.__aenter__.return_value = mock_db_session

            await audit_service.log_event(
                tenant_id="tenant-123",
                user_id="user-456",
                action=AuditAction.DOCUMENT_INGEST,
                success=True,
                severity=AuditSeverity.INFO,
                resource_type="document",
                resource_id="doc-789",
                metadata={"file_size": 1024}
            )

            # Verify session was used
            mock_session_maker.assert_called_once()
            mock_db_session.add.assert_called_once()
            mock_db_session.commit.assert_called_once()
            assert mock_db_session.add.call_args.args[0].event_metadata == {"file_size": 1024}

    @pytest.mark.asyncio
    async def test_log_event_with_failure_policy_block(self, audit_service, mock_db_session):
        """Test audit event with BLOCK failure policy"""
        import sqlalchemy.exc as sa_exc

        # Set up a BLOCK policy via get_failure_policy
        block_policy = MagicMock()
        block_policy.on_audit_failure = "BLOCK"
        block_policy.max_retries = 3
        block_policy.retry_delay_seconds = 5
        block_policy.retry_backoff_multiplier = 2.0
        block_policy.alert_on_failure = True
        block_policy.alert_channels = []
        block_policy.escalate_after_failures = 5
        block_policy.is_active = True

        # Make execute return the BLOCK policy when get_failure_policy queries
        mock_execute_result = MagicMock()
        mock_execute_result.scalar_one_or_none.return_value = block_policy

        # Create mock session that will be returned by async_session_maker context manager
        mock_session = MagicMock()
        mock_session.execute.return_value = mock_execute_result
        mock_session.add = MagicMock()
        mock_session.commit = AsyncMock(side_effect=sa_exc.SQLAlchemyError("DB write failed"))
        mock_session.refresh = AsyncMock()
        mock_session.rollback = AsyncMock()

        # Mock async_session_maker to return mock_session when used as async context manager
        mock_session_maker = MagicMock()
        mock_session_maker.__aenter__.return_value = mock_session
        mock_session_maker.__aexit__.return_value = None

        # Also mock get_failure_policy to return our BLOCK policy
        with patch("app.services.audit.AuditService.get_failure_policy", return_value=block_policy):
            with patch("app.services.audit.async_session_maker", return_value=mock_session_maker):
                # Should raise exception when BLOCK policy is active
                with pytest.raises(Exception) as exc_info:
                    await audit_service.log_event(
                        tenant_id="tenant-123",
                        user_id="user-456",
                        action=AuditAction.DOCUMENT_INGEST,
                        success=False,
                        severity=AuditSeverity.ERROR,
                        resource_type="document",
                        resource_id="doc-789"
                    )

                assert "Audit logging failed" in str(exc_info.value)

    @pytest.mark.asyncio
    async def test_log_event_with_failure_policy_allow(self, audit_service, mock_db_session):
        """Test audit event with ALLOW failure policy"""
        allow_policy = MagicMock()
        allow_policy.on_audit_failure = "ALLOW"

        mock_result = MagicMock()
        mock_result.scalar_one_or_none.return_value = allow_policy
        mock_db_session.execute.return_value = mock_result

        with patch("app.services.audit.async_session_maker") as mock_session_maker:
            mock_session_maker.return_value.__aenter__.return_value = mock_db_session

            # Should not raise exception with ALLOW policy
            await audit_service.log_event(
                tenant_id="tenant-123",
                user_id="user-456",
                action=AuditAction.DOCUMENT_INGEST,
                success=False,
                severity=AuditSeverity.ERROR,
                resource_type="document",
                resource_id="doc-789"
            )

            mock_db_session.add.assert_called_once()
            mock_db_session.commit.assert_called_once()

    @pytest.mark.asyncio
    async def test_queue_event_for_retry(self, audit_service, mock_db_session):
        """Test queuing failed audit event for retry"""
        # Setup: no tenant-specific policy, no global policy, so default BLOCK policy is used
        # But we want ALLOW policy for this test, so set up a mock global policy
        allow_policy = MagicMock()
        allow_policy.on_audit_failure = "ALLOW"
        allow_policy.max_retries = 3
        allow_policy.retry_delay_seconds = 5
        allow_policy.retry_backoff_multiplier = 2.0
        allow_policy.alert_on_failure = True
        allow_policy.alert_channels = []
        allow_policy.escalate_after_failures = 5
        allow_policy.is_active = True

        # Create a mock AuditEvent to pass to _queue_for_retry
        mock_event = MagicMock(spec=AuditEvent)
        mock_event.tenant_id = "tenant-123"
        mock_event.user_id = "user-456"
        mock_event.action = AuditAction.DOCUMENT_INGEST
        mock_event.resource_type = "document"
        mock_event.resource_id = "doc-789"
        mock_event.success = False
        mock_event.severity = AuditSeverity.ERROR
        mock_event.session_id = None
        mock_event.request_id = None

        # Mock async_session_maker to return mock_db_session as async context manager
        mock_session_maker = MagicMock()
        mock_session_maker.__aenter__.return_value = mock_db_session
        mock_session_maker.__aexit__.return_value = None

        with patch("app.services.audit.async_session_maker", return_value=mock_session_maker):
            # Mock get_failure_policy to return our ALLOW policy
            with patch("app.services.audit.AuditService.get_failure_policy", return_value=allow_policy):
                await audit_service._queue_for_retry(
                    mock_event,
                    error="Connection failed",
                    policy=allow_policy
                )

                # Verify the write queue was used
                # The session should have add called for the queue item
                assert mock_db_session.add.call_count >= 1

    @pytest.mark.asyncio
    async def test_get_audit_trail_with_filters(self, audit_service, mock_db_session):
        """Test retrieving audit trail with filters"""
        mock_events = [
            MagicMock(
                id=uuid.uuid4(),
                tenant_id="tenant-123",
                user_id="user-456",
                action=AuditAction.DOCUMENT_INGEST,
                success=True,
                severity=AuditSeverity.INFO,
                resource_type="document",
                resource_id="doc-789",
                error_code=None,
                error_message=None,
                event_metadata={"file_size": 1024},
                created_at=datetime.utcnow()
            )
        ]

        mock_result = MagicMock()
        mock_result.scalars.return_value.all.return_value = mock_events
        mock_db_session.execute.return_value = mock_result

        with patch("app.services.audit.async_session_maker") as mock_session_maker:
            mock_session_maker.return_value.__aenter__.return_value = mock_db_session

            events = await audit_service.get_audit_trail(
                tenant_id="tenant-123",
                limit=10,
                offset=0
            )

            assert len(events) == 1
            # events[0] is a MagicMock, check its action attribute value
            assert events[0].action == AuditAction.DOCUMENT_INGEST
            assert events[0].success is True


class TestAuditAction:
    """Tests for AuditAction enum"""

    def test_document_ingest_action_value(self):
        assert AuditAction.DOCUMENT_INGEST.value == "document_ingest"

    def test_conversation_create_action_value(self):
        assert AuditAction.CONVERSATION_CREATE.value == "conversation_create"

    def test_agent_execute_action_value(self):
        assert AuditAction.AGENT_EXECUTE.value == "agent_execute"

    def test_forecast_create_action_value(self):
        assert AuditAction.FORECAST_CREATE.value == "forecast_create"

    def test_login_action_value(self):
        assert AuditAction.LOGIN.value == "login"


class TestAuditSeverity:
    """Tests for AuditSeverity enum"""

    def test_info_severity_value(self):
        assert AuditSeverity.INFO.value == "info"

    def test_error_severity_value(self):
        assert AuditSeverity.ERROR.value == "error"

    def test_critical_severity_value(self):
        assert AuditSeverity.CRITICAL.value == "critical"


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
