package com.retail.platform.cms.service;

import com.retail.platform.cms.MediaAsset;
import com.retail.platform.cms.MediaAssetRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MediaService {

    private static final long MAX_FILE_SIZE = 52_428_800L; // 50MB
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "image/jpeg",
        "image/png",
        "text/csv",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    private final MediaAssetRepository mediaRepository;
    private final AuditService auditService;

    @Value("${app.storage.s3.endpoint:http://localhost:9000}")
    private String s3Endpoint;

    @Value("${app.storage.s3.bucket:retail-platform-docs}")
    private String bucket;

    public List<MediaAsset> listAll() {
        return mediaRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public MediaAsset upload(
            MultipartFile file,
            String category,
            String altTextEn,
            String altTextAr,
            String captionEn,
            String captionAr,
            Authentication auth) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is required");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File exceeds maximum allowed size of 50MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Unsupported file type: " + contentType);
        }

        // Virus scan boundary hook: integrate ClamAV/ICAP scanner before storage in production
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload";
        String safeFileName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String objectKey = "cms/" + UUID.randomUUID() + "-" + safeFileName;
        String publicUrl = uploadToObjectStorageOrLocal(objectKey, file.getBytes(), contentType);

        MediaAsset asset = new MediaAsset();
        asset.setFileName(safeFileName);
        asset.setOriginalName(originalName);
        asset.setMimeType(contentType);
        asset.setFileSize(file.getSize());
        asset.setBucket(bucket);
        asset.setObjectKey(objectKey);
        asset.setPublicUrl(publicUrl);
        asset.setCategory(category != null && !category.isBlank() ? category : "GENERAL");
        asset.setAltTextEn(altTextEn);
        asset.setAltTextAr(altTextAr);
        asset.setCaptionEn(captionEn);
        asset.setCaptionAr(captionAr);

        MediaAsset saved = mediaRepository.save(asset);
        auditService.log(auth, "UPLOAD_MEDIA", "MEDIA_ASSET", saved.getId(),
            Map.of("fileName", saved.getFileName(), "mimeType", saved.getMimeType(), "size", saved.getFileSize()));
        return saved;
    }

    @Transactional
    public MediaAsset updateMetadata(UUID id, Map<String, String> body, Authentication auth) {
        MediaAsset asset = mediaRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Media asset not found: " + id));
        if (body.containsKey("category")) asset.setCategory(body.get("category"));
        if (body.containsKey("altTextEn")) asset.setAltTextEn(body.get("altTextEn"));
        if (body.containsKey("altTextAr")) asset.setAltTextAr(body.get("altTextAr"));
        if (body.containsKey("captionEn")) asset.setCaptionEn(body.get("captionEn"));
        if (body.containsKey("captionAr")) asset.setCaptionAr(body.get("captionAr"));
        MediaAsset saved = mediaRepository.save(asset);
        auditService.log(auth, "UPDATE_MEDIA", "MEDIA_ASSET", saved.getId(), Map.of("fileName", saved.getFileName()));
        return saved;
    }

    @Transactional
    public void delete(UUID id, Authentication auth) {
        MediaAsset asset = mediaRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Media asset not found: " + id));
        mediaRepository.delete(asset);
        auditService.log(auth, "DELETE_MEDIA", "MEDIA_ASSET", id, Map.of("fileName", asset.getFileName()));
    }

    private String uploadToObjectStorageOrLocal(String objectKey, byte[] bytes, String contentType) throws IOException {
        String targetUrl = s3Endpoint.replaceAll("/+$", "") + "/" + bucket + "/" + objectKey;
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(targetUrl))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", contentType)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes))
                .build();
            HttpResponse<Void> resp = client.send(request, HttpResponse.BodyHandlers.discarding());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                return targetUrl;
            }
            log.warn("MinIO PUT returned status {}, falling back to local media store", resp.statusCode());
        } catch (Exception ex) {
            log.warn("MinIO unavailable ({}), storing media locally", ex.getMessage());
        }

        Path localDir = Paths.get("uploads", "cms");
        Files.createDirectories(localDir);
        String flatName = objectKey.replace("/", "_");
        Files.write(localDir.resolve(flatName), bytes);
        return "/api/cms/public/media/files/" + flatName;
    }
}
