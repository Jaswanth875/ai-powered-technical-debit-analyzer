package com.techdebt.analyzer.service;

import com.techdebt.analyzer.exception.AnalysisException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Extracts an uploaded .zip archive of a codebase into a temporary
 * directory, guarding against zip-slip path traversal.
 */
@Service
public class ProjectExtractionService {

    public Path extract(MultipartFile zipFile) {
        try {
            Path tempDir = Files.createTempDirectory("techdebt-scan-");
            try (ZipInputStream zis = new ZipInputStream(zipFile.getInputStream())) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    Path target = resolveSafely(tempDir, entry.getName());
                    if (entry.isDirectory()) {
                        Files.createDirectories(target);
                    } else {
                        Files.createDirectories(target.getParent());
                        Files.copy(zis, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }
                    zis.closeEntry();
                }
            }
            return tempDir;
        } catch (IOException e) {
            throw new AnalysisException("Failed to extract uploaded archive: " + e.getMessage(), e);
        }
    }

    /** Prevents zip-slip: resolved path must remain within the target directory. */
    private Path resolveSafely(Path baseDir, String entryName) {
        Path resolved = baseDir.resolve(entryName).normalize();
        if (!resolved.startsWith(baseDir)) {
            throw new AnalysisException("Zip entry escapes target directory: " + entryName);
        }
        return resolved;
    }

    public void cleanup(Path dir) {
        if (dir == null) return;
        try (var walk = Files.walk(dir)) {
            walk.sorted((a, b) -> b.compareTo(a)) // delete children before parents
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                            // best-effort cleanup
                        }
                    });
        } catch (IOException ignored) {
            // best-effort cleanup
        }
    }
}
