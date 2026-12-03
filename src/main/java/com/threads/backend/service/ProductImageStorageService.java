package com.threads.backend.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.threads.backend.exception.BadRequestException;

// Stores uploaded product images in a folder on the server and returns their public URL.
@Service
public class ProductImageStorageService {

    private static final Logger logger =
            LoggerFactory.getLogger(ProductImageStorageService.class);

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private final Path storageDirectory;
    private final String publicUrlPrefix;

    public ProductImageStorageService(
            @Value("${threads.uploads.dir:uploads/products}") String directory,
            @Value("${threads.uploads.public-base-url:http://localhost:8086}") String publicBaseUrl) {

        this.storageDirectory = Paths.get(directory).toAbsolutePath().normalize();

        String baseUrl = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;

        this.publicUrlPrefix = baseUrl + "/uploads/products/";

        try {
            Files.createDirectories(storageDirectory);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not create image folder: " + storageDirectory, e);
        }
    }

    // Folder that is served at /uploads/products/**.
    public Path getStorageDirectory() {
        return storageDirectory;
    }

    // Validates and saves an image, then returns the URL to store in the database.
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
            throw new IllegalStateException("Could not read uploaded image", e);
        }

        // The file's real bytes decide the type, not the name or header the client sent.
        String extension = detectExtension(content);

        if (extension == null) {
            throw new BadRequestException(
                    "Only JPEG, PNG or WebP images are allowed");
        }

        String fileName = UUID.randomUUID() + "." + extension;

        try {
            Files.write(
                    storageDirectory.resolve(fileName),
                    content,
                    StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save uploaded image", e);
        }

        return publicUrlPrefix + fileName;
    }

    // True only for images saved by this service (not external URLs).
    public boolean isManagedUrl(String imageUrl) {
        return imageUrl != null && imageUrl.startsWith(publicUrlPrefix);
    }

    // Removes a stored image; never throws, because it is used for cleanup.
    public void deleteQuietly(String imageUrl) {

        if (!isManagedUrl(imageUrl)) {
            return;
        }

        String fileName = imageUrl.substring(publicUrlPrefix.length());
        Path target = storageDirectory.resolve(fileName).normalize();

        // Never delete anything outside the image folder.
        if (!target.startsWith(storageDirectory)) {
            return;
        }

        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            logger.warn("Could not delete image {}", target, e);
        }
    }

    // Recognises JPEG, PNG and WebP by their first bytes.
    private String detectExtension(byte[] bytes) {

        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }

        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
                && bytes[4] == 0x0D && bytes[5] == 0x0A
                && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return "png";
        }

        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I'
                && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E'
                && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }

        return null;
    }
}
