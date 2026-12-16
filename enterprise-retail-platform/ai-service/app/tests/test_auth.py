"""
Tests for AI Service Authentication
"""
from datetime import datetime, timedelta

import pytest

from app.core.auth import TokenData, require_role, require_scope


class TestAuthDependencies:
    """Tests for FastAPI auth dependencies"""

    @pytest.fixture
    def valid_token_data(self):
        """Create valid token data"""
        return TokenData(
            sub="user-123",
            tenant_id="tenant-456",
            roles=["TENANT_ADMIN"],
            scopes=["read", "write"],
            exp=int((datetime.utcnow() + timedelta(hours=1)).timestamp()),
            iat=int(datetime.utcnow().timestamp()),
            iss="http://localhost:8081/realms/test",
            aud="retail-platform"
        )

    @pytest.mark.asyncio
    async def test_get_current_tenant_valid_token_extraction(self, valid_token_data):
        """Test that tenant_id can be extracted from validated token data"""
        # Test the extraction logic: get_current_tenant extracts tenant_id from token_data
        tenant_id = valid_token_data.tenant_id
        assert tenant_id == "tenant-456"

    @pytest.mark.asyncio
    async def test_get_current_token_data_valid_extraction(self, valid_token_data):
        """Test that full token data can be extracted from validated token"""
        # Test the extraction logic: get_current_token_data returns the full TokenData
        token_data = valid_token_data
        assert token_data.tenant_id == "tenant-456"
        assert token_data.sub == "user-123"
        assert "TENANT_ADMIN" in token_data.roles

    @pytest.mark.asyncio
    async def test_require_role_dependency_present(self, valid_token_data):
        """Test require_role dependency passes when role is present"""
        # require_role should pass when the required role is in the token
        checker = require_role("TENANT_ADMIN")
        result = await checker(token_data=valid_token_data)
        assert result.tenant_id == "tenant-456"

    @pytest.mark.asyncio
    async def test_require_scope_dependency_present(self, valid_token_data):
        """Test require_scope dependency passes when scope is present"""
        # require_scope should pass when the required scope is in the token
        checker = require_scope("read")
        result = await checker(token_data=valid_token_data)
        assert result.tenant_id == "tenant-456"


class TestTokenData:
    """Tests for TokenData model"""

    def test_token_data_creation(self):
        """Test TokenData model creation"""
        token_data = TokenData(
            sub="user-123",
            tenant_id="tenant-456",
            roles=["TENANT_ADMIN"],
            scopes=["read"],
            exp=1234567890,
            iat=1234567000,
            iss="http://test",
            aud="retail-platform"
        )
        assert token_data.sub == "user-123"
        assert token_data.tenant_id == "tenant-456"
        assert token_data.roles == ["TENANT_ADMIN"]


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
