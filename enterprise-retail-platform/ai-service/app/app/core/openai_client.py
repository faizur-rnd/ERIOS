"""
Shared AsyncOpenAI client singleton for connection pool reuse.
"""
from functools import lru_cache
from typing import Optional

from openai import AsyncOpenAI

from app.core.config import settings


@lru_cache(maxsize=1)
def get_openai_client() -> Optional[AsyncOpenAI]:
    """Return a shared AsyncOpenAI client instance when configured."""
    if not settings.OPENAI_API_KEY:
        return None
    return AsyncOpenAI(
        api_key=settings.OPENAI_API_KEY,
        timeout=30.0,
        max_retries=2,
    )
