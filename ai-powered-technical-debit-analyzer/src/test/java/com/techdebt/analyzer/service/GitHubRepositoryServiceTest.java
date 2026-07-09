package com.techdebt.analyzer.service;

import com.techdebt.analyzer.config.GitHubProperties;
import com.techdebt.analyzer.exception.AnalysisException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class GitHubRepositoryServiceTest {

    private final GitHubRepositoryService service = new GitHubRepositoryService(new GitHubProperties());

    @Test
    void rejectsNullUrl() {
        assertThrows(AnalysisException.class, () -> service.clone(null, null, null));
    }

    @Test
    void rejectsNonHttpsUrl() {
        assertThrows(AnalysisException.class, () -> service.clone("git@github.com:owner/repo.git", null, null));
    }

    @Test
    void rejectsLocalFileUrl() {
        assertThrows(AnalysisException.class, () -> service.clone("file:///etc/passwd", null, null));
    }

    @Test
    void rejectsMalformedGithubUrl() {
        assertThrows(AnalysisException.class, () -> service.clone("https://github.com/onlyowner", null, null));
    }
}
