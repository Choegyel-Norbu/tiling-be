package com.tilingroofing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tilingroofing.api.dto.response.UploadThingDeleteResponse;
import com.tilingroofing.api.dto.response.UploadThingUploadResponse;
import com.tilingroofing.common.exception.FileStorageException;
import com.tilingroofing.config.UploadThingCredentials;
import com.tilingroofing.domain.repository.BookingFileRepository;
import com.tilingroofing.util.UploadThingKeyGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Implementation of UploadThingScriptService.
 * Calls the UploadThing REST API directly, without the Node.js SDK.
 */
@Service
public class UploadThingScriptServiceImpl implements UploadThingScriptService {

    private static final Logger log = LoggerFactory.getLogger(UploadThingScriptServiceImpl.class);

    private static final String DELETE_ENDPOINT = "https://api.uploadthing.com/v6/deleteFiles";
    private static final Duration UPLOAD_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration DELETE_TIMEOUT = Duration.ofSeconds(30);
    private static final long SIGNED_URL_TTL_MS = 60 * 60 * 1000L;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final UploadThingCredentials credentials;
    private final BookingFileRepository bookingFileRepository;

    public UploadThingScriptServiceImpl(
            HttpClient uploadThingHttpClient,
            ObjectMapper objectMapper,
            UploadThingCredentials uploadThingCredentials,
            BookingFileRepository bookingFileRepository
    ) {
        this.httpClient = uploadThingHttpClient;
        this.objectMapper = objectMapper;
        this.credentials = uploadThingCredentials;
        this.bookingFileRepository = bookingFileRepository;
    }

    @Override
    public UploadThingUploadResponse uploadFile(MultipartFile file, String field, String fileType) {
        if (file == null || file.isEmpty()) {
            throw new FileStorageException("File is required and cannot be empty");
        }

        if (fileType == null || fileType.isBlank()) {
            String contentType = file.getContentType();
            if (contentType != null && contentType.startsWith("image/")) {
                fileType = "image";
            } else if (contentType != null && contentType.equals("application/pdf")) {
                fileType = "pdf";
            } else {
                throw new FileStorageException("Unsupported file type. Only images and PDFs are supported");
            }
        }

        String fileName = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()
                ? "upload." + (fileType.equals("pdf") ? "pdf" : "jpg")
                : file.getOriginalFilename();
        String contentType = resolveContentType(file.getContentType(), fileName, fileType);

        try {
            byte[] bytes = file.getBytes();
            String fileKey = UploadThingKeyGenerator.generateKey(
                    credentials.appId(), UUID.randomUUID().toString().replace("-", ""));
            String boundary = "----tilingUtBoundary" + System.nanoTime();

            HttpRequest request = HttpRequest.newBuilder(buildSignedIngestUrl(fileKey, fileName, bytes.length, contentType))
                    .timeout(UPLOAD_TIMEOUT)
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(
                            buildMultipartBody(boundary, fileName, contentType, bytes)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                log.error("UploadThing ingest returned {}: {}", response.statusCode(), response.body());
                throw new FileStorageException("Upload failed (HTTP " + response.statusCode() + "): " + response.body());
            }

            JsonNode json = objectMapper.readTree(response.body());
            String url = json.hasNonNull("ufsUrl") ? json.get("ufsUrl").asText()
                    : json.hasNonNull("url") ? json.get("url").asText() : null;
            if (url == null) {
                throw new FileStorageException("Upload completed but no URL returned: " + response.body());
            }

            log.info("Successfully uploaded file via UploadThing: {} -> {}", fileName, url);

            return UploadThingUploadResponse.builder()
                    .success(true)
                    .message("File uploaded successfully")
                    .url(url)
                    .fileKey(fileKey)
                    .field(field)
                    .fileName(fileName)
                    .fileSize((long) bytes.length)
                    .fileType(fileType)
                    .build();

        } catch (FileStorageException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FileStorageException("Upload process was interrupted", e);
        } catch (Exception e) {
            log.error("Unexpected error during file upload", e);
            throw new FileStorageException("Unexpected error during upload: " + e.getMessage(), e);
        }
    }

    @Override
    public UploadThingDeleteResponse deleteFiles(List<String> fileKeys) {
        if (fileKeys == null || fileKeys.isEmpty()) {
            throw new FileStorageException("File keys list cannot be null or empty");
        }

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(DELETE_ENDPOINT))
                    .timeout(DELETE_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .header("x-uploadthing-api-key", credentials.apiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(Map.of("fileKeys", fileKeys))))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            boolean success = response.statusCode() / 100 == 2
                    && objectMapper.readTree(response.body()).path("success").asBoolean(false);
            if (!success) {
                log.error("UploadThing delete failed (HTTP {}): {}", response.statusCode(), response.body());
                throw new FileStorageException(
                        "Failed to delete files (HTTP " + response.statusCode() + "): " + response.body());
            }

            deleteDatabaseRecords(fileKeys);
            log.info("Successfully deleted {} file(s) via UploadThing and removed database records", fileKeys.size());

            return UploadThingDeleteResponse.builder()
                    .success(true)
                    .message("Successfully deleted " + fileKeys.size() + " file(s)")
                    .deletedFiles(fileKeys)
                    .build();

        } catch (FileStorageException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FileStorageException("Delete process was interrupted", e);
        } catch (Exception e) {
            log.error("Unexpected error during file deletion", e);
            throw new FileStorageException("Unexpected error during deletion: " + e.getMessage(), e);
        }
    }

    private URI buildSignedIngestUrl(String fileKey, String fileName, int fileSize, String contentType) {
        String query = "expires=" + encode(String.valueOf(System.currentTimeMillis() + SIGNED_URL_TTL_MS))
                + "&x-ut-identifier=" + encode(credentials.appId())
                + "&x-ut-file-name=" + encode(fileName)
                + "&x-ut-file-size=" + encode(String.valueOf(fileSize))
                + "&x-ut-file-type=" + encode(contentType);
        String unsignedUrl = "https://" + credentials.region() + ".ingest.uploadthing.com/" + fileKey + "?" + query;
        String signature = "hmac-sha256=" + hmacSha256Hex(unsignedUrl, credentials.apiKey());
        return URI.create(unsignedUrl + "&signature=" + encode(signature));
    }

    private static byte[] buildMultipartBody(String boundary, String fileName, String contentType, byte[] content)
            throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n"
                + "Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(content);
        out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return out.toByteArray();
    }

    private static String resolveContentType(String provided, String fileName, String fileType) {
        if (provided != null && !provided.isBlank() && !provided.equals("application/octet-stream")) {
            return provided;
        }
        if (fileType.equals("pdf")) {
            return "application/pdf";
        }
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String hmacSha256Hex(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new FileStorageException("Failed to sign UploadThing request: " + e.getMessage());
        }
    }

    /**
     * Deletes database records for files that were successfully deleted from UploadThing.
     * Files are identified by their filename (which stores the UploadThing file key).
     * 
     * @param fileKeys List of file keys that were deleted from UploadThing
     */
    @org.springframework.transaction.annotation.Transactional
    private void deleteDatabaseRecords(List<String> fileKeys) {
        if (fileKeys == null || fileKeys.isEmpty()) {
            return;
        }

        int deletedCount = 0;
        for (String fileKey : fileKeys) {
            try {
                // Find files by filename (which stores the file key)
                List<com.tilingroofing.domain.entity.BookingFile> files = 
                        bookingFileRepository.findByFilename(fileKey);
                
                if (!files.isEmpty()) {
                    // Delete all matching files (should typically be just one)
                    bookingFileRepository.deleteAll(files);
                    deletedCount += files.size();
                    log.debug("Deleted {} database record(s) for file key: {}", files.size(), fileKey);
                } else {
                    log.debug("No database record found for file key: {}", fileKey);
                }
            } catch (Exception e) {
                // Log but don't fail the entire operation if one file record deletion fails
                log.warn("Failed to delete database record for file key: {}", fileKey, e);
            }
        }

        if (deletedCount > 0) {
            log.info("Deleted {} database record(s) for {} file key(s)", deletedCount, fileKeys.size());
        }
    }
}

