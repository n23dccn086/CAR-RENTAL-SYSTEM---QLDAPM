package com.carrental.common.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerMapping;

import jakarta.servlet.http.HttpServletRequest;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.net.URLConnection;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

@RestController
@RequestMapping("/files")
@Slf4j
public class FileController {

    private static final Set<String> PREVIEWABLE_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif"
    );

    private final Path uploadDir;

    public FileController(@org.springframework.beans.factory.annotation.Value("${app.upload-dir:uploads}") String uploadDirConfig) {
        this.uploadDir = Paths.get(uploadDirConfig).toAbsolutePath().normalize();
        try {
            java.nio.file.Files.createDirectories(uploadDir);
        } catch (Exception ignored) {}
    }

    @GetMapping("/**")
    public ResponseEntity<Resource> serveFile(HttpServletRequest request) {
        try {
            String fullPath = (String) request.getAttribute(
                    HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
            String filePath = fullPath.replaceFirst("^/(api/v1/)?files/", "");

            log.info("Serving file: {}", filePath);

            Path targetPath = uploadDir.resolve(filePath).normalize();

            // Security: ngăn path traversal
            if (!targetPath.startsWith(uploadDir)) {
                log.warn("Path traversal attempt: {}", filePath);
                return ResponseEntity.notFound().build();
            }

            Resource resource = new UrlResource(targetPath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                log.warn("File not found: {}", targetPath);
                return ResponseEntity.notFound().build();
            }

            String contentType = determineContentType(filePath, resource);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + resource.getFilename() + "\"")
                    .body(resource);

        } catch (Exception e) {
            log.error("Error serving file", e);
            return ResponseEntity.notFound().build();
        }
    }

    private String determineContentType(String filename, Resource resource) throws IOException {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".doc")) return "application/msword";
        if (lower.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".bin")) {
            // Ảnh đã lưu có thể mang đuôi .bin nếu tên tệp gốc không có đuôi được hỗ trợ.
            try (var input = new BufferedInputStream(resource.getInputStream())) {
                String detectedType = URLConnection.guessContentTypeFromStream(input);
                if (detectedType != null && PREVIEWABLE_IMAGE_TYPES.contains(detectedType)) {
                    return detectedType;
                }
            }
        }
        return "application/octet-stream";
    }
}
