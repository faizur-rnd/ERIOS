"""HTTP-level authentication tests for production AI service routers."""
import base64
import time
from types import SimpleNamespace
from unittest.mock import AsyncMock

import pytest
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import rsa
from fastapi import FastAPI
from fastapi.testclient import TestClient
from jose import jwt

from app.api.v1.endpoints.audit import router as audit_router
from app.api.v1.endpoints.conversations import router as conversations_router
from app.core.auth import get_jwks_client, settings
from app.services.conversations import ConversationService

KID = "api-test-key"
ISSUER = "https://identity.example.test/realms/retail"


def _b64url_int(value: int) -> str:
    raw = value.to_bytes((value.bit_length() + 7) // 8, "big")
    return base64.urlsafe_b64encode(raw).decode("ascii").rstrip("=")


@pytest.fixture

def api_auth():
    private_key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    public_numbers = private_key.public_key().public_numbers()
    private_pem = private_key.private_bytes(
        encoding=serialization.Encoding.PEM,
        format=serialization.PrivateFormat.PKCS8,
        encryption_algorithm=serialization.NoEncryption(),
    )
    jwk = {
        "kty": "RSA",
        "kid": KID,
        "use": "sig",
        "alg": "RS256",
        "n": _b64url_int(public_numbers.n),
        "e": _b64url_int(public_numbers.e),
    }

    class LocalJWKS:
        jwk_set_uri = f"{ISSUER}/protocol/openid-connect/certs"

        async def get_or_fetch_key(self, kid):
            return jwk if kid == KID else None

    app = FastAPI()
    app.include_router(audit_router, prefix="/api/v1/audit")
    app.include_router(conversations_router, prefix="/api/v1/conversations")
    app.dependency_overrides[get_jwks_client] = lambda: LocalJWKS()
    client = TestClient(app)
    old_issuer = settings.SPRING_SECURITY_OAUTH2_ISSUER_URI
    settings.SPRING_SECURITY_OAUTH2_ISSUER_URI = ISSUER

    def token(**overrides):
        now = int(time.time())
        claims = {
            "sub": "user-a",
            "tenant_id": "tenant-a",
            "realm_access": {"roles": ["RETAIL_USER"]},
            "scope": "openid retail.read",
            "iss": ISSUER,
            "aud": "retail-platform",
            "iat": now,
            "exp": now + 300,
        }
        claims.update(overrides)
        return jwt.encode(claims, private_pem, algorithm="RS256", headers={"kid": KID})

    yield SimpleNamespace(app=app, client=client, token=token)
    settings.SPRING_SECURITY_OAUTH2_ISSUER_URI = old_issuer
    app.dependency_overrides.clear()


def test_protected_endpoint_denies_missing_bearer(api_auth):
    response = api_auth.client.get("/api/v1/audit/policies")
    assert response.status_code == 401


def test_protected_endpoint_accepts_valid_jwt(api_auth):
    response = api_auth.client.get(
        "/api/v1/audit/policies",
        headers={"Authorization": f"Bearer {api_auth.token()}"},
    )
    assert response.status_code == 200
    assert response.json() == []


@pytest.mark.parametrize(
    "claims",
    [
        {"exp": int(time.time()) - 60, "iat": int(time.time()) - 3600},
        {"iss": "https://wrong.example.test/realms/retail"},
        {"aud": "some-other-api"},
        {"tenant_id": ""},
    ],
    ids=["expired", "invalid-issuer", "invalid-audience", "missing-tenant"],
)
def test_protected_endpoint_rejects_invalid_claims(api_auth, claims):
    response = api_auth.client.get(
        "/api/v1/audit/policies",
        headers={"Authorization": f"Bearer {api_auth.token(**claims)}"},
    )
    assert response.status_code == 401


def test_protected_endpoint_rejects_malformed_jwt(api_auth):
    response = api_auth.client.get(
        "/api/v1/audit/policies",
        headers={"Authorization": "Bearer not-a-jwt"},
    )
    assert response.status_code == 401


def test_conversation_endpoint_denies_cross_tenant_record(api_auth):
    service = AsyncMock(spec=ConversationService)
    service.get.return_value = {"tenant_id": "tenant-b"}
    api_auth.app.dependency_overrides[ConversationService] = lambda: service

    response = api_auth.client.get(
        "/api/v1/conversations/conversation-id",
        headers={"Authorization": f"Bearer {api_auth.token()}"},
    )
    assert response.status_code == 403
