"""
JWT Authentication module for AI Service
Validates JWT tokens using Keycloak JWK Set URI and extracts tenant context
"""
from typing import Any, Dict, Optional

import httpx
import structlog
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from jose import JWTError, jwt
from jose import jwk as jose_jwk
from pydantic import BaseModel

from app.core.config import settings

logger = structlog.get_logger(__name__)

# Security scheme for Bearer token
security = HTTPBearer(auto_error=False)


class TokenData(BaseModel):
    """Decoded JWT token data"""
    sub: str
    tenant_id: str
    roles: list[str] = []
    scopes: list[str] = []
    exp: int
    iat: int
    iss: str
    aud: str | list[str]


class JWKSClient:
    """Client for fetching and caching JWKS from Keycloak"""

    def __init__(self, jwk_set_uri: str):
        self.jwk_set_uri = jwk_set_uri
        self._keys: Dict[str, Any] = {}
        self._fetched = False

    async def fetch_keys(self) -> Dict[str, Any]:
        """Fetch JWKS from Keycloak"""
        async with httpx.AsyncClient(timeout=10.0) as client:
            response = await client.get(self.jwk_set_uri)
            response.raise_for_status()
            self._keys = response.json()
            self._fetched = True
            logger.info("jwks_fetched", uri=self.jwk_set_uri, key_count=len(self._keys.get("keys", [])))
            return self._keys

    def get_key(self, kid: str) -> Optional[Dict[str, Any]]:
        """Get a specific key by key ID"""
        if not self._fetched:
            return None
        for key in self._keys.get("keys", []):
            if key.get("kid") == kid:
                return key
        return None

    async def get_or_fetch_key(self, kid: str) -> Optional[Dict[str, Any]]:
        """Get key, fetching JWKS if not cached"""
        key = self.get_key(kid)
        if key is None and not self._fetched:
            await self.fetch_keys()
            key = self.get_key(kid)
        return key


# Global JWKS client instance
_jwks_client: Optional[JWKSClient] = None


def get_jwks_client() -> JWKSClient:
    """Get or create JWKS client"""
    global _jwks_client
    if _jwks_client is None:
        jwk_set_uri = getattr(settings, "SPRING_SECURITY_OAUTH2_JWK_SET_URI", None)
        if not jwk_set_uri:
            # Fallback to Keycloak default
            jwk_set_uri = "http://localhost:8081/realms/retail-platform/protocol/openid-connect/certs"
        _jwks_client = JWKSClient(jwk_set_uri)
    return _jwks_client


def _derive_hs256_key(secret: str) -> bytes:
    """Match Java's 32-byte zero-padded HMAC-SHA256 key derivation."""
    raw = secret.encode("utf-8")
    if len(raw) < 32:
        raw = raw + b"\x00" * (32 - len(raw))
    return raw


async def decode_and_validate_token(
    credentials: Optional[HTTPAuthorizationCredentials] = Depends(security),
    jwks_client: JWKSClient = Depends(get_jwks_client),
) -> TokenData:
    """
    Decode and validate JWT token.
    Supports Native IAM HS256 tokens, Dev fallback HS256 tokens, and Keycloak RS256 JWKS tokens.
    """
    if credentials is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Authentication required",
            headers={"WWW-Authenticate": "Bearer"},
        )
    token = credentials.credentials

    try:
        unverified_header = jwt.get_unverified_header(token)
        unverified_claims = jwt.get_unverified_claims(token)
        alg = unverified_header.get("alg", "")
        unverified_iss = unverified_claims.get("iss", "")

        # 1. Native IAM / Dev HS256 token path
        is_production = str(getattr(settings, "ENVIRONMENT", "development")).lower() == "production"
        allowed_hs_issuers = {"retail-platform-native"} if is_production else {"retail-platform-native", "retail-platform-dev"}
        if alg.startswith("HS") or unverified_iss in ("retail-platform-native", "retail-platform-dev"):
            if unverified_iss not in allowed_hs_issuers:
                raise HTTPException(
                    status_code=status.HTTP_401_UNAUTHORIZED,
                    detail="Invalid token issuer",
                )
            hs_secret = settings.APP_AUTH_NATIVE_JWT_SECRET or settings.SECRET_KEY
            if not hs_secret or len(hs_secret) < 32:
                raise HTTPException(
                    status_code=status.HTTP_401_UNAUTHORIZED,
                    detail="Token verification secret is not properly configured",
                )
            payload = jwt.decode(
                token,
                _derive_hs256_key(hs_secret),
                algorithms=["HS256"],
                options={
                    "verify_signature": True,
                    "verify_exp": True,
                    "verify_iat": True,
                    "verify_aud": False,
                    "verify_iss": False,
                },
            )
            if payload.get("iss") not in allowed_hs_issuers:
                raise HTTPException(
                    status_code=status.HTTP_401_UNAUTHORIZED,
                    detail="Invalid token issuer",
                )
        else:
            # 2. Keycloak RS256 JWKS path
            kid = unverified_header.get("kid")
            if not kid:
                logger.warning("token_missing_kid")
                raise HTTPException(
                    status_code=status.HTTP_401_UNAUTHORIZED,
                    detail="Invalid token: missing key ID",
                )

            jwk = await jwks_client.get_or_fetch_key(kid)
            if not jwk:
                logger.warning("jwk_not_found", kid=kid)
                raise HTTPException(
                    status_code=status.HTTP_401_UNAUTHORIZED,
                    detail="Invalid token: signing key not found",
                )

            public_key = jose_jwk.construct(jwk, algorithm="RS256").to_pem()
            issuer = getattr(settings, "SPRING_SECURITY_OAUTH2_ISSUER_URI", None)
            if not issuer:
                issuer = jwks_client.jwk_set_uri.replace("/protocol/openid-connect/certs", "")

            payload = jwt.decode(
                token,
                public_key,
                algorithms=["RS256"],
                audience="retail-platform",
                issuer=issuer,
                options={
                    "verify_signature": True,
                    "verify_exp": True,
                    "verify_iat": True,
                    "verify_aud": True,
                    "verify_iss": True,
                },
            )

        tenant_id = payload.get("tenant_id") or payload.get("org_id") or payload.get("organization_id")
        if not tenant_id:
            for claim_key in ["tenant_id", "org_id", "organization_id", "x-tenant-id"]:
                if claim_key in payload:
                    tenant_id = payload[claim_key]
                    break

        if not tenant_id:
            logger.warning("token_missing_tenant_id", payload_keys=list(payload.keys()))
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid token: tenant_id claim not found",
            )

        roles: list[str] = []
        if "realm_access" in payload and isinstance(payload["realm_access"], dict):
            roles.extend(payload["realm_access"].get("roles", []))
        if isinstance(payload.get("roles"), list):
            roles.extend(payload["roles"])
        if "resource_access" in payload and isinstance(payload["resource_access"], dict):
            for client_roles in payload["resource_access"].values():
                if isinstance(client_roles, dict) and "roles" in client_roles:
                    roles.extend(client_roles["roles"])
        roles = list(dict.fromkeys(roles))

        scopes: list[str] = []
        if "scope" in payload:
            scopes = payload["scope"].split() if isinstance(payload["scope"], str) else list(payload["scope"])
        if isinstance(payload.get("permissions"), list):
            scopes.extend(payload["permissions"])
        scopes = list(dict.fromkeys(scopes))

        token_data = TokenData(
            sub=str(payload.get("sub", "")),
            tenant_id=str(tenant_id),
            roles=roles,
            scopes=scopes,
            exp=int(payload.get("exp", 0)),
            iat=int(payload.get("iat", 0)),
            iss=str(payload.get("iss", "")),
            aud=payload.get("aud", ""),
        )

        logger.debug("token_validated", tenant_id=token_id_str(token_data.tenant_id), sub=token_data.sub, roles=roles)
        return token_data

    except HTTPException:
        raise
    except JWTError as e:
        logger.warning("token_validation_failed", error=str(e))
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired token",
        )
    except httpx.HTTPError as e:
        logger.error("jwks_fetch_failed", error=str(e))
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Authentication service unavailable",
        )
    except Exception as e:
        logger.error("token_decode_error", error=str(e), exc_info=True)
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token validation failed",
        )


def token_id_str(tenant_id: str) -> str:
    return str(tenant_id)


async def get_current_tenant(
    token_data: TokenData = Depends(decode_and_validate_token),
) -> str:
    """
    FastAPI dependency to get the validated tenant_id from the JWT token.
    This replaces the old pattern of accepting tenant_id from request body.
    """
    return token_data.tenant_id


async def get_current_token_data(
    token_data: TokenData = Depends(decode_and_validate_token),
) -> TokenData:
    """
    FastAPI dependency to get the full validated token data.
    Use when you need roles, scopes, or other claims.
    """
    return token_data


async def get_current_user(
    token_data: TokenData = Depends(get_current_token_data),
) -> str:
    """Return the authenticated subject for audit and user-scoped operations."""
    return token_data.sub


def require_role(required_role: str):
    """Dependency factory to require a specific role"""
    async def role_checker(token_data: TokenData = Depends(get_current_token_data)) -> TokenData:
        if required_role not in token_data.roles:
            logger.warning("role_required", required=required_role, actual=token_data.roles)
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail=f"Required role: {required_role}",
            )
        return token_data
    return role_checker


def require_scope(required_scope: str):
    """Dependency factory to require a specific scope"""
    async def scope_checker(token_data: TokenData = Depends(get_current_token_data)) -> TokenData:
        if required_scope not in token_data.scopes:
            logger.warning("scope_required", required=required_scope, actual=token_data.scopes)
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail=f"Required scope: {required_scope}",
            )
        return token_data
    return scope_checker


class TenantContext:
    """Context manager for tenant-scoped operations"""

    def __init__(self, tenant_id: str, token_data: TokenData):
        self.tenant_id = tenant_id
        self.token_data = token_data

    def __enter__(self):
        # Set tenant context for database operations (if using RLS)
        # This would typically set a session variable in PostgreSQL
        return self

    def __exit__(self, exc_type, exc_val, exc_tb):
        pass


async def get_tenant_context(
    token_data: TokenData = Depends(get_current_token_data),
) -> TenantContext:
    """Get tenant context for scoped operations"""
    return TenantContext(token_data.tenant_id, token_data)
