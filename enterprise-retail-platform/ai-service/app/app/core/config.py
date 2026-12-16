"""
Configuration settings for AI Service
All secrets MUST be provided via environment variables - no defaults for security-sensitive values
"""
from functools import lru_cache
from typing import List

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Application settings - all secrets required via environment variables"""

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore",
    )

    # Application
    APP_NAME: str = "retail-ai-service"
    VERSION: str = "1.0.0"
    ENVIRONMENT: str = "development"
    DEBUG: bool = False  # Default to False for security

    # Server
    HOST: str = "0.0.0.0"
    PORT: int = 8001

    # Database - REQUIRED: no default, must be set via env
    DATABASE_URL: str = Field(..., description="PostgreSQL connection URL with asyncpg driver")
    DATABASE_POOL_SIZE: int = 20
    DATABASE_MAX_OVERFLOW: int = 10

    # Redis - REQUIRED: no default, must be set via env
    REDIS_URL: str = Field(..., description="Redis connection URL")
    REDIS_MAX_CONNECTIONS: int = 20

    # Security - REQUIRED: no default, must be set via env (min 32 chars)
    SECRET_KEY: str = Field(..., description="JWT signing secret, minimum 32 characters")
    APP_AUTH_NATIVE_JWT_SECRET: str = Field(default="", description="Shared HS256 secret for Native IAM tokens")
    ALGORITHM: str = "HS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 60
    REFRESH_TOKEN_EXPIRE_DAYS: int = 7

    # CORS - can have sensible defaults for development
    CORS_ORIGINS: List[str] = ["http://localhost:3000", "http://localhost:3001"]

    # OpenAI - REQUIRED in production
    OPENAI_API_KEY: str = Field(default="", description="OpenAI API key (required for production)")
    OPENAI_MODEL: str = "gpt-4o"
    OPENAI_EMBEDDING_MODEL: str = "text-embedding-3-small"
    OPENAI_MAX_TOKENS: int = 4096
    OPENAI_TEMPERATURE: float = 0.1

    # Vector Store
    VECTOR_STORE_TYPE: str = "pgvector"  # pgvector, chroma
    VECTOR_DIMENSIONS: int = 1536
    VECTOR_INDEX_TYPE: str = "hnsw"
    VECTOR_LISTS: int = 100

    # Document Processing
    MAX_FILE_SIZE: int = 52428800  # 50MB
    ALLOWED_FILE_TYPES: List[str] = [
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "text/plain",
        "text/csv",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    ]

    # Chunking
    CHUNK_SIZE: int = 1000
    CHUNK_OVERLAP: int = 200

    # Retrieval
    TOP_K: int = 10
    SIMILARITY_THRESHOLD: float = 0.7

    # Forecasting
    FORECAST_HORIZON_DAYS: int = 30
    FORECAST_FREQUENCY: str = "D"  # D, W, M
    MIN_TRAINING_SAMPLES: int = 30

    # Celery
    CELERY_BROKER_URL: str = Field(..., description="Celery broker URL (Redis)")
    CELERY_RESULT_BACKEND: str = Field(..., description="Celery result backend URL (Redis)")

    # Langfuse (AI Observability) - optional
    LANGFUSE_PUBLIC_KEY: str = ""
    LANGFUSE_SECRET_KEY: str = ""
    LANGFUSE_HOST: str = "http://localhost:3000"

    # Monitoring
    PROMETHEUS_PORT: int = 9091

    # External Services - REQUIRED in production
    RETAIL_PLATFORM_API_URL: str = "http://localhost:8080/api"
    RETAIL_PLATFORM_API_KEY: str = Field(default="", description="API key for retail platform communication")

    # Keycloak / OAuth2 - REQUIRED in production
    SPRING_SECURITY_OAUTH2_JWK_SET_URI: str = Field(default="", description="Keycloak JWK Set URI for JWT validation")
    SPRING_SECURITY_OAUTH2_ISSUER_URI: str = Field(default="", description="Keycloak issuer URI for JWT validation")


@lru_cache
def get_settings() -> Settings:
    """Get cached settings instance"""
    return Settings()


settings = get_settings()
