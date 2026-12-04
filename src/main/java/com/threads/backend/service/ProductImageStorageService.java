
package com.threads.backend.service;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.threads.backend.exception.BadRequestException;

// Uploads product images to Cloudinary and returns secure public URLs.
@Service
public class ProductImageStorageService {

    private static final Logger logger =
            LoggerFactory.getLogger(ProductImageStorageService.class);

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private static final String STORAGE_FOLDER = "threads/products";

    private final Cloudinary cloudinary;
    private final String cloudName;

    public ProductImageStorageService(
            @Value("${cloudinary.cloud-name:}") String cloudName,
            @Value("${cloudinary.api-key:}") String apiKey,
            @Value("${cloudinary.api-secret:}") String apiSecret) {

        if (cloudName == null || cloudName.isBlank()
                || apiKey == null || apiKey.isBlank()
                || apiSecret == null || apiSecret.isBlank()) {

            throw new IllegalStateException(
                    "Cloudinary configuration is incomplete. "
                    + "Check CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY "
                    + "and CLOUDINARY_API_SECRET.");
        }

        this.cloudName = cloudName.trim();

        this.cloudinary = new Cloudinary(
                ObjectUtils.asMap(
                        "cloud_name", this.cloudName,
                        "api_key", apiKey.trim(),
                        "api_secret", apiSecret.trim(),
                        "secure", true
                )
        );
    }

    // Validates and uploads an image, then returns its HTTPS URL.
    public String store(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Product image is required");
        }

        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BadRequestException("Image must be 5 MB or smaller");
        }

        byte[] content;

        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not read uploaded image", e);
        }

        // Validate the actual image bytes.
        String extension = detectExtension(content);

        if (extension == null) {
            throw new BadRequestException(
                    "Only JPEG, PNG or WebP images are allowed");
        }

        // Generate a unique Cloudinary public ID.
        String publicId = STORAGE_FOLDER + "/" + UUID.randomUUID();

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    content,
                    ObjectUtils.asMap(
                            "public_id", publicId,
                            "resource_type", "image",
                            "overwrite", false,
                            "unique_filename", false
                    )
            );

            Object secureUrl = result.get("secure_url");

            if (!(secureUrl instanceof String imageUrl)
                    || imageUrl.isBlank()) {

                throw new IllegalStateException(
                        "Cloudinary did not return a secure image URL");
            }

            return imageUrl;

        } catch (IOException | RuntimeException e) {

            logger.error("Cloudinary image upload failed", e);

            throw new IllegalStateException(
                    "Could not upload product image to Cloudinary", e);
        }
    }

    // True only for images stored in this application's Cloudinary folder.
    public boolean isManagedUrl(String imageUrl) {

        if (imageUrl == null || imageUrl.isBlank()) {
            return false;
        }

        try {
            URI uri = URI.create(imageUrl);

            String expectedPathPrefix =
                    "/" + cloudName + "/image/upload/";

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || !"res.cloudinary.com".equalsIgnoreCase(uri.getHost())
                    || uri.getPath() == null
                    || !uri.getPath().startsWith(expectedPathPrefix)) {

                return false;
            }

            String publicId = extractPublicId(uri.getPath());

            return publicId != null
                    && publicId.startsWith(STORAGE_FOLDER + "/");

        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    // Deletes a managed Cloudinary image without affecting external URLs.
    public void deleteQuietly(String imageUrl) {

        if (!isManagedUrl(imageUrl)) {
            return;
        }

        try {
            URI uri = URI.create(imageUrl);

            String publicId = extractPublicId(uri.getPath());

            if (publicId == null) {
                return;
            }

            Map<?, ?> result = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap(
                            "resource_type", "image",
                            "invalidate", true
                    )
            );

            Object status = result.get("result");

            if (!"ok".equals(status) && !"not found".equals(status)) {

                logger.warn(
                        "Cloudinary did not confirm image deletion. "
                        + "Public ID: {}, result: {}",
                        publicId, status);
            }

        } catch (IOException | RuntimeException e) {

            // Cleanup must never interrupt the main product operation.
            logger.warn(
                    "Could not delete Cloudinary image: {}", imageUrl, e);
        }
    }

    // Extracts the Cloudinary public ID from its secure delivery URL.
    private String extractPublicId(String path) {

        if (path == null) {
            return null;
        }

        String marker = "/" + cloudName + "/image/upload/";

        int markerIndex = path.indexOf(marker);

        if (markerIndex < 0) {
            return null;
        }

        String assetPath =
                path.substring(markerIndex + marker.length());

        // Remove the optional Cloudinary version segment (for example v123456).
        if (assetPath.matches("^v\\d+/.*")) {
            assetPath = assetPath.substring(assetPath.indexOf('/') + 1);
        }

        // Remove the file extension.
        int extensionIndex = assetPath.lastIndexOf('.');

        if (extensionIndex > 0) {
            assetPath = assetPath.substring(0, extensionIndex);
        }

        return assetPath.isBlank() ? null : assetPath;
    }

    // Recognises JPEG, PNG and WebP using their actual file signatures.
    private String detectExtension(byte[] bytes) {

        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {

            return "jpg";
        }

        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 'P'
                && bytes[2] == 'N'
                && bytes[3] == 'G'
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {

            return "png";
        }

        if (bytes.length >= 12
                && bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == 'F'
                && bytes[8] == 'W'
                && bytes[9] == 'E'
                && bytes[10] == 'B'
                && bytes[11] == 'P') {

            return "webp";
        }

        return null;
    }
}
