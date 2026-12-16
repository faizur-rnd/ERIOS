"""
Document Processors for different file types
"""
from abc import ABC, abstractmethod
from dataclasses import dataclass
from typing import Any, Dict, Optional

import structlog

logger = structlog.get_logger()


@dataclass
class ExtractedContent:
    """Extracted content from a document"""
    text: str
    metadata: Dict[str, Any]
    page_count: int = 0


class BaseProcessor(ABC):
    """Base class for document processors"""

    @property
    @abstractmethod
    def supported_types(self) -> list[str]:
        """List of supported MIME types"""

    @abstractmethod
    async def extract(self, content: bytes, filename: str) -> ExtractedContent:
        """Extract text and metadata from document"""


class TextProcessor(BaseProcessor):
    """Processor for plain text files"""

    @property
    def supported_types(self) -> list[str]:
        return ["text/plain", "text/csv", "text/markdown"]

    async def extract(self, content: bytes, filename: str) -> ExtractedContent:
        text = content.decode("utf-8", errors="replace")
        return ExtractedContent(
            text=text,
            metadata={"filename": filename, "encoding": "utf-8"},
        )


class PDFProcessor(BaseProcessor):
    """Processor for PDF files using PyMuPDF"""

    @property
    def supported_types(self) -> list[str]:
        return ["application/pdf"]

    async def extract(self, content: bytes, filename: str) -> ExtractedContent:
        import fitz  # PyMuPDF

        doc = fitz.open(stream=content, filetype="pdf")
        text_parts = []
        metadata = {
            "filename": filename,
            "page_count": doc.page_count,
            "author": doc.metadata.get("author", ""),
            "title": doc.metadata.get("title", ""),
            "subject": doc.metadata.get("subject", ""),
            "creator": doc.metadata.get("creator", ""),
            "producer": doc.metadata.get("producer", ""),
            "creation_date": doc.metadata.get("creationDate", ""),
            "modification_date": doc.metadata.get("modDate", ""),
        }

        for page_num in range(doc.page_count):
            page = doc[page_num]
            text = page.get_text()
            if text.strip():
                text_parts.append(f"[Page {page_num + 1}]\n{text}")

        doc.close()

        return ExtractedContent(
            text="\n\n".join(text_parts),
            metadata=metadata,
            page_count=doc.page_count,
        )


class DocxProcessor(BaseProcessor):
    """Processor for DOCX files"""

    @property
    def supported_types(self) -> list[str]:
        return [
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        ]

    async def extract(self, content: bytes, filename: str) -> ExtractedContent:
        import io

        from docx import Document

        doc = Document(io.BytesIO(content))
        text_parts = []
        metadata = {
            "filename": filename,
            "paragraph_count": len(doc.paragraphs),
            "table_count": len(doc.tables),
        }

        # Extract core properties
        core_props = doc.core_properties
        if core_props:
            metadata.update({
                "author": core_props.author or "",
                "title": core_props.title or "",
                "subject": core_props.subject or "",
                "created": core_props.created.isoformat() if core_props.created else "",
                "modified": core_props.modified.isoformat() if core_props.modified else "",
            })

        for para in doc.paragraphs:
            if para.text.strip():
                text_parts.append(para.text)

        # Extract tables
        for table in doc.tables:
            for row in table.rows:
                row_text = " | ".join(cell.text for cell in row.cells)
                if row_text.strip():
                    text_parts.append(row_text)

        return ExtractedContent(
            text="\n\n".join(text_parts),
            metadata=metadata,
        )


class ExcelProcessor(BaseProcessor):
    """Processor for Excel files"""

    @property
    def supported_types(self) -> list[str]:
        return [
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        ]

    async def extract(self, content: bytes, filename: str) -> ExtractedContent:
        import io

        import openpyxl

        wb = openpyxl.load_workbook(io.BytesIO(content), read_only=True, data_only=True)
        text_parts = []
        metadata = {
            "filename": filename,
            "sheet_names": wb.sheetnames,
            "sheet_count": len(wb.sheetnames),
        }

        for sheet_name in wb.sheetnames:
            ws = wb[sheet_name]
            text_parts.append(f"[Sheet: {sheet_name}]")

            for row in ws.iter_rows(values_only=True):
                row_values = [str(cell) if cell is not None else "" for cell in row]
                if any(v.strip() for v in row_values):
                    text_parts.append(" | ".join(row_values))

        wb.close()

        return ExtractedContent(
            text="\n".join(text_parts),
            metadata=metadata,
        )


class ImageProcessor(BaseProcessor):
    """Processor for image files using OCR"""

    @property
    def supported_types(self) -> list[str]:
        return ["image/jpeg", "image/png", "image/tiff", "image/bmp"]

    async def extract(self, content: bytes, filename: str) -> ExtractedContent:
        import io

        import pytesseract
        from PIL import Image

        image = Image.open(io.BytesIO(content))
        text = pytesseract.image_to_string(image)

        metadata = {
            "filename": filename,
            "width": image.width,
            "height": image.height,
            "mode": image.mode,
            "format": image.format,
        }

        return ExtractedContent(
            text=text,
            metadata=metadata,
        )


# Processor registry
_PROCESSORS: dict[str, BaseProcessor] = {}

def register_processor(processor: BaseProcessor) -> None:
    """Register a processor for its supported types"""
    for mime_type in processor.supported_types:
        _PROCESSORS[mime_type] = processor


def get_processor(mime_type: str) -> Optional[BaseProcessor]:
    """Get processor for a MIME type"""
    return _PROCESSORS.get(mime_type)


# Register default processors
register_processor(TextProcessor())
register_processor(PDFProcessor())
register_processor(DocxProcessor())
register_processor(ExcelProcessor())
register_processor(ImageProcessor())
