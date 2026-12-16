package com.retail.platform.cms;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "media_assets")
@Getter
@Setter
public class MediaAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @Column(name = "file_name", nullable = false)
    private String fileName;

    @NotBlank
    @Column(name = "original_name", nullable = false)
    private String originalName;

    @NotBlank
    @Column(name = "mime_type", nullable = false, length = 120)
    private String mimeType;

    @Column(name = "file_size", nullable = false)
    private Long fileSize = 0L;

    @Column(nullable = false, length = 120)
    private String bucket = "retail-platform-docs";

    @NotBlank
    @Column(name = "object_key", nullable = false, length = 500)
    private String objectKey;

    @NotBlank
    @Column(name = "public_url", nullable = false, length = 500)
    private String publicUrl;

    @Column(nullable = false, length = 60)
    private String category = "GENERAL";

    @Column(name = "alt_text_en", length = 300)
    private String altTextEn;

    @Column(name = "alt_text_ar", length = 300)
    private String altTextAr;

    @Column(name = "caption_en", length = 500)
    private String captionEn;

    @Column(name = "caption_ar", length = 500)
    private String captionAr;

    @Column(name = "uploaded_by")
    private UUID uploadedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
