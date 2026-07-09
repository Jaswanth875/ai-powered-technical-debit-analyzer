package com.techdebt.analyzer.service;

import com.techdebt.analyzer.config.AnalyzerThresholds;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DuplicationDetectorServiceTest {

    private DuplicationDetectorService serviceWithBlockSize(int blockSize) {
        AnalyzerThresholds thresholds = new AnalyzerThresholds();
        thresholds.setDuplicationBlockLines(blockSize);
        return new DuplicationDetectorService(thresholds);
    }

    @Test
    void noDuplicationWhenAllFilesAreUnique() {
        DuplicationDetectorService service = serviceWithBlockSize(3);
        Map<String, List<String>> files = new LinkedHashMap<>();
        files.put("A.java", List.of("line1", "line2", "line3", "line4"));
        files.put("B.java", List.of("other1", "other2", "other3", "other4"));

        var report = service.detect(files);
        assertTrue(report.duplicateBlocks.isEmpty());
        assertEquals(0.0, report.duplicationPercentage);
    }

    @Test
    void detectsDuplicateBlockAcrossFiles() {
        DuplicationDetectorService service = serviceWithBlockSize(3);
        List<String> sharedBlock = List.of("a", "b", "c");
        Map<String, List<String>> files = new LinkedHashMap<>();
        files.put("A.java", sharedBlock);
        files.put("B.java", sharedBlock);

        var report = service.detect(files);
        assertEquals(1, report.duplicateBlocks.size());
        assertTrue(report.duplicationPercentage > 0.0);
    }

    @Test
    void whitespaceOnlyBlocksAreIgnored() {
        DuplicationDetectorService service = serviceWithBlockSize(2);
        Map<String, List<String>> files = new LinkedHashMap<>();
        files.put("A.java", List.of("", "  ", ""));
        files.put("B.java", List.of("", "  ", ""));

        var report = service.detect(files);
        assertTrue(report.duplicateBlocks.isEmpty());
    }

    @Test
    void filesShorterThanBlockSizeAreSkipped() {
        DuplicationDetectorService service = serviceWithBlockSize(10);
        Map<String, List<String>> files = new LinkedHashMap<>();
        files.put("A.java", List.of("a", "b"));

        var report = service.detect(files);
        assertTrue(report.duplicateBlocks.isEmpty());
        assertEquals(0.0, report.duplicationPercentage);
    }
}
