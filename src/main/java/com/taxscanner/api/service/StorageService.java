package com.taxscanner.api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Resolves paths the SAME way the PHP app does: every path stored on an
 * entity (image_path, pdf_path, etc.) is relative to FCPATH and INCLUDES
 * the "uploads/" prefix — e.g. "uploads/receipts/254712.../receipt_1.jpg",
 * exactly what Taxscanner::download_media_locally() stores. Point
 * `app.storage.base-path` at the PHP app's webroot (the directory that
 * CONTAINS "uploads/", i.e. FCPATH) so both apps agree on what these
 * columns mean without either one needing to change its stored format.
 *
 * Deliberately does NOT expose a public static-file route for these —
 * every download in this API goes through an authenticated, access-
 * checked controller endpoint (see ReceiptController) instead, so a
 * receipt image can never be fetched by guessing a URL.
 */
@Service
public class StorageService {

    private final Path basePath;

    public StorageService(@Value("${app.storage.base-path}") String basePath) {
        this.basePath = Paths.get(basePath).toAbsolutePath().normalize();
    }

    /** relativePath is exactly what's stored on the entity, e.g. "uploads/receipts_pdf/receipt_412.pdf" — same convention the PHP app uses. */
    public Path resolve(String relativePath) {
        return basePath.resolve(relativePath).normalize();
    }

    public Path receiptImageDir(String phoneDigits) {
        return ensureDir(basePath.resolve("uploads/receipts").resolve(phoneDigits));
    }

    public Path receiptPdfDir() {
        return ensureDir(basePath.resolve("uploads/receipts_pdf"));
    }

    public Path exportsDir() {
        return ensureDir(basePath.resolve("uploads/exports"));
    }

    /** Converts an absolute path this service created back into the "uploads/..." relative form to store on an entity. */
    public String toRelative(Path absolute) {
        return basePath.relativize(absolute).toString().replace("\\", "/");
    }

    private Path ensureDir(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new RuntimeException("Could not create storage directory: " + dir, e);
        }
        return dir;
    }
}
