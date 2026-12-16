# SQLAlchemy and PostgreSQL Compatibility Report ? 2026-12-08

## Results

- All eleven AI-service model tables imported and mapper configuration passed with `configure_mappers()`.
- PostgreSQL dialect compilation for `document_chunks` emits `embedding VECTOR(1536)` and the document foreign key with `ON DELETE CASCADE`.
- A real isolated PostgreSQL 15.20 + pgvector run executed DDL generated from the `Document` and `DocumentChunk` SQLAlchemy tables, inserted JSON metadata and a 1536-value vector, then retrieved it with pgvector cosine ordering. `vector_dims` returned 1536 and cosine distance was 0.000000.
- The initial database attempt identified an invalid composite HNSW index (`tenant_id, embedding`). It was corrected to an HNSW cosine index on `embedding` only. The separate tenant B-tree index remains mapped.
- SQLAlchemy mapped-attribute consumers were corrected for `doc_metadata`, `chunk_metadata`, `conversation_metadata`, and `event_metadata` in ingestion, retrieval, conversation, and audit code.

## Limits and dependency support

The current interpreter lacks `greenlet`, so the async SQLAlchemy session path could not be exercised. A synchronous SQLAlchemy attempt was also blocked because the installed psycopg package has no usable libpq wrapper. Raw asyncpg executed the successful PostgreSQL persistence check. `pyproject.toml` now requests `sqlalchemy[asyncio]>=2.0.30`, which installs the required asyncio extra on a fresh dependency install; that environment was not reinstalled during this run.

The project declares `requires-python = ">=3.11"`. Python 3.10 is outside the declared support range. Only Python 3.14.3 was executed here; Python 3.11, 3.12 and 3.13 remain unverified. Execution on 3.14.3 is not a claim of a fully supported compatibility matrix.

## Still required

Run the async ORM integration after installing declared dependencies, verify every model?s defaults/nullability/indexes/relationships against the application schema, and compare model-generated DDL with the deployed schema. No existing application database was accessed.
