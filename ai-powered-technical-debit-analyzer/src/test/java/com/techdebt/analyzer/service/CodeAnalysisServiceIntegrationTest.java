package com.techdebt.analyzer.service;

import com.techdebt.analyzer.model.AnalysisResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CodeAnalysisServiceIntegrationTest {

    @Autowired
    private CodeAnalysisService codeAnalysisService;

    /** A deliberately smelly class: long-ish method, too many params, empty catch, TODO comment. */
    private static final String SMELLY_JAVA_SOURCE = """
            package demo;

            public class Smelly {
                // TODO: refactor this whole class
                public void doStuff(int a, int b, int c, int d, int e, int f) {
                    if (a > 0) {
                        if (b > 0) {
                            if (c > 0) {
                                System.out.println("deep");
                            }
                        }
                    }
                    try {
                        int x = a / b;
                    } catch (ArithmeticException ex) {
                    }
                }
            }
            """;

    private byte[] buildZipWithJavaFile(String relativePath, String content) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry(relativePath));
            zos.write(content.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return baos.toByteArray();
    }

    @Test
    void scanningASmellyProjectProducesIssuesAndACompletedResult() throws Exception {
        byte[] zipBytes = buildZipWithJavaFile("demo/Smelly.java", SMELLY_JAVA_SOURCE);
        MockMultipartFile file = new MockMultipartFile("file", "smelly-project.zip", "application/zip", zipBytes);

        AnalysisResult result = codeAnalysisService.analyzeUploadedProject(file, "Smelly Test Project");

        assertEquals(AnalysisResult.AnalysisStatus.COMPLETED, result.getStatus());
        assertEquals(1, result.getTotalFilesScanned());
        assertFalse(result.getIssues().isEmpty(), "Expected at least one detected code smell");
        assertTrue(result.getIssues().stream().anyMatch(i -> i.getType().name().equals("TOO_MANY_PARAMETERS")));
        assertTrue(result.getIssues().stream().anyMatch(i -> i.getType().name().equals("EMPTY_CATCH_BLOCK")));
        assertTrue(result.getIssues().stream().anyMatch(i -> i.getType().name().equals("TODO_FIXME_COMMENT")));
    }

    @Test
    void emptyZipWithNoJavaFilesFailsGracefully() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("README.md"));
            zos.write("no java here".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        MockMultipartFile file = new MockMultipartFile("file", "no-java.zip", "application/zip", baos.toByteArray());

        AnalysisResult result = codeAnalysisService.analyzeUploadedProject(file, "No Java Project");

        assertEquals(AnalysisResult.AnalysisStatus.FAILED, result.getStatus());
        assertNotNull(result.getErrorMessage());
    }
}
