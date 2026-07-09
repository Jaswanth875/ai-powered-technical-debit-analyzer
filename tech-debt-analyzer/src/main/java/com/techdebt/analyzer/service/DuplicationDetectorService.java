package com.techdebt.analyzer.service;

import com.techdebt.analyzer.config.AnalyzerThresholds;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Lightweight duplicate-code detector.
 *
 * Approach: normalize each line (strip whitespace/comments), then slide a
 * fixed-size window (default 6 lines) over each file, hashing the
 * concatenated, normalized block. Any hash that appears in more than one
 * location (whether in the same file or across files) is reported as a
 * duplicate block. This is a pragmatic approximation of tools like PMD's
 * CPD - it won't catch renamed-variable duplicates, but it's fast and
 * dependency-free.
 */
@Service
public class DuplicationDetectorService {

    private final AnalyzerThresholds thresholds;

    public DuplicationDetectorService(AnalyzerThresholds thresholds) {
        this.thresholds = thresholds;
    }

    public DuplicationReport detect(Map<String, List<String>> normalizedLinesByFile) {
        int blockSize = thresholds.getDuplicationBlockLines();
        Map<String, List<Occurrence>> hashToOccurrences = new HashMap<>();
        int totalLines = 0;

        for (Map.Entry<String, List<String>> entry : normalizedLinesByFile.entrySet()) {
            String file = entry.getKey();
            List<String> lines = entry.getValue();
            totalLines += lines.size();

            if (lines.size() < blockSize) {
                continue;
            }
            for (int i = 0; i <= lines.size() - blockSize; i++) {
                StringBuilder block = new StringBuilder();
                boolean allBlank = true;
                for (int j = 0; j < blockSize; j++) {
                    String line = lines.get(i + j);
                    if (!line.isBlank()) {
                        allBlank = false;
                    }
                    block.append(line).append('\n');
                }
                if (allBlank) {
                    continue; // skip whitespace-only blocks
                }
                String hash = Integer.toHexString(block.toString().hashCode());
                hashToOccurrences
                        .computeIfAbsent(hash, k -> new ArrayList<>())
                        .add(new Occurrence(file, i + 1));
            }
        }

        List<DuplicateBlock> duplicates = new ArrayList<>();
        Set<String> duplicatedLineKeys = new HashSet<>();

        for (Map.Entry<String, List<Occurrence>> entry : hashToOccurrences.entrySet()) {
            List<Occurrence> occurrences = entry.getValue();
            // De-dup occurrences that are just the same file/line repeated by overlapping windows collapsing to 1 spot
            boolean crossLocation = occurrences.stream().map(o -> o.file + ":" + o.startLine).distinct().count() > 1;
            if (crossLocation) {
                duplicates.add(new DuplicateBlock(occurrences, blockSize));
                for (Occurrence o : occurrences) {
                    for (int j = 0; j < blockSize; j++) {
                        duplicatedLineKeys.add(o.file + "#" + (o.startLine + j));
                    }
                }
            }
        }

        double percentage = totalLines == 0 ? 0.0 : (100.0 * duplicatedLineKeys.size() / totalLines);
        return new DuplicationReport(duplicates, Math.min(100.0, percentage));
    }

    public static class Occurrence {
        public final String file;
        public final int startLine;

        public Occurrence(String file, int startLine) {
            this.file = file;
            this.startLine = startLine;
        }
    }

    public static class DuplicateBlock {
        public final List<Occurrence> occurrences;
        public final int blockSize;

        public DuplicateBlock(List<Occurrence> occurrences, int blockSize) {
            this.occurrences = occurrences;
            this.blockSize = blockSize;
        }
    }

    public static class DuplicationReport {
        public final List<DuplicateBlock> duplicateBlocks;
        public final double duplicationPercentage;

        public DuplicationReport(List<DuplicateBlock> duplicateBlocks, double duplicationPercentage) {
            this.duplicateBlocks = duplicateBlocks;
            this.duplicationPercentage = duplicationPercentage;
        }
    }
}
