"""
Document ingestion endpoints with JWT authentication
"""
import uuid
from typing import List, Optional

import structlog
from fastapi import APIRouter, BackgroundTasks, Depends, File, Form, HTTPException, UploadFile
from pydantic import BaseModel, Field

from app.core.auth import get_current_tenant
from app.core.config import settings
from app.services.ingestion import IngestionService
from app.services.ingestion.processors import get_processor

router = APIRouter()
logger = structlog.get_logger()


class IngestionResponse(BaseModel):
    document_id: str
    status: str
    message: str
    chunks_created: int = 0


class DocumentMetadata(BaseModel):
    title: Optional[str] = None
    source: Optional[str] = None
    category: Optional[str] = None
    tags: List[str] = Field(default_factory=list)
    store_ids: List[str] = Field(default_factory=list)
    department_ids: List[str] = Field(default_factory=list)
    legal_entity_id: Optional[str] = None
    confidentiality: str = "INTERNAL"  # PUBLIC, INTERNAL, CONFIDENTIAL, RESTRICTED


@router.post("/documents", response_model=IngestionResponse)
async def ingest_document(
    background_tasks: BackgroundTasks,
    file: UploadFile = File(...),
    metadata: str = Form(...),
    tenant_id: str = Depends(get_current_tenant),
):
    """
    Ingest a document for RAG processing
    Tenant is extracted from validated JWT token
    """
    # Validate file type
    if file.content_type not in settings.ALLOWED_FILE_TYPES:
        raise HTTPException(
            status_code=400,
            detail=f"File type {file.content_type} not allowed. Allowed types: {settings.ALLOWED_FILE_TYPES}",
        )

    # Validate file size
    content = await file.read()
    if len(content) > settings.MAX_FILE_SIZE:
        raise HTTPException(
            status_code=400,
            detail=f"File size exceeds maximum allowed size of {settings.MAX_FILE_SIZE} bytes",
        )

    # Parse metadata
    try:
        meta = DocumentMetadata.model_validate_json(metadata)
    except Exception as e:
        raise HTTPException(status_code=400, detail=f"Invalid metadata: {e!s}")

    # Generate document ID
    document_id = str(uuid.uuid4())

    # Get processor for file type
    processor = get_processor(file.content_type)
    if not processor:
        raise HTTPException(
            status_code=400,
            detail=f"No processor available for file type: {file.content_type}",
        )

    # Add tenant_id to metadata
    meta_dict = meta.model_dump()
    meta_dict["tenant_id"] = tenant_id

    # Process document in background
    ingestion_service = IngestionService()

    background_tasks.add_task(
        ingestion_service.process_document,
        document_id=document_id,
        file_content=content,
        file_name=file.filename,
        content_type=file.content_type,
        metadata=meta_dict,
    )

    logger.info(
        "document_ingestion_started",
        document_id=document_id,
        file_name=file.filename,
        content_type=file.content_type,
        tenant_id=tenant_id,
    )

    return IngestionResponse(
        document_id=document_id,
        status="processing",
        message="Document ingestion started",
    )


@router.get("/documents/{document_id}/status")
async def get_ingestion_status(
    document_id: str,
    tenant_id: str = Depends(get_current_tenant),
):
    """Get document ingestion status"""
    ingestion_service = IngestionService()
    status = await ingestion_service.get_status(document_id)

    if not status:
        raise HTTPException(status_code=404, detail="Document not found")

    # Verify tenant access (service should filter by tenant)
    return status


@router.delete("/documents/{document_id}")
async def delete_document(
    document_id: str,
    tenant_id: str = Depends(get_current_tenant),
):
    """Delete a document and its embeddings"""
    ingestion_service = IngestionService()
    success = await ingestion_service.delete_document(document_id)

    if not success:
        raise HTTPException(status_code=404, detail="Document not found")

    return {"message": "Document deleted successfully"}


@router.post("/documents/batch")
async def ingest_batch(
    background_tasks: BackgroundTasks,
    files: List[UploadFile] = File(...),
    metadata: str = Form(...),
    tenant_id: str = Depends(get_current_tenant),
):
    """Ingest multiple documents at once"""
    try:
        meta = DocumentMetadata.model_validate_json(metadata)
    except Exception as e:
        raise HTTPException(status_code=400, detail=f"Invalid metadata: {e!s}")

    document_ids = []
    ingestion_service = IngestionService()

    for file in files:
        if file.content_type not in settings.ALLOWED_FILE_TYPES:
            continue

        content = await file.read()
        if len(content) > settings.MAX_FILE_SIZE:
            continue

        document_id = str(uuid.uuid4())
        document_ids.append(document_id)

        processor = get_processor(file.content_type)
        if not processor:
            continue

        meta_dict = meta.model_dump()
        meta_dict["tenant_id"] = tenant_id

        background_tasks.add_task(
            ingestion_service.process_document,
            document_id=document_id,
            file_content=content,
            file_name=file.filename,
            content_type=file.content_type,
            metadata=meta_dict,
        )

    return {
        "document_ids": document_ids,
        "count": len(document_ids),
        "status": "processing",
    }
