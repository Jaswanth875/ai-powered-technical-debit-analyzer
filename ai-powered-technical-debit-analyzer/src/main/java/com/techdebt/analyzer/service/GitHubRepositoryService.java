package com.techdebt.analyzer.service;

import com.techdebt.analyzer.config.GitHubProperties;
import com.techdebt.analyzer.exception.AnalysisException;

import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Clones a GitHub (or any git-compatible) repository into a temporary
 * workspace so it can be scanned the same way as an uploaded zip.
 *
 * Clones are shallow (depth 1) and read-only, and the workspace is always
 * cleaned up by the caller after analysis.
 */
@Service
public class GitHubRepositoryService {

    private static final Logger log = LoggerFactory.getLogger(GitHubRepositoryService.class);

    // Accepts https://github.com/{owner}/{repo}(.git) and bare git URLs; blocks obviously local/unsafe schemes.
    private static final Pattern ALLOWED_URL = Pattern.compile(
            "^https://[\\w.-]+/[\\w.-]+/[\\w.-]+(?:\\.git)?/?$");

    private final GitHubProperties properties;

    public GitHubRepositoryService(GitHubProperties properties) {
        this.properties = properties;
    }

    /**
     * Shallow-clones {@code repoUrl} (optionally a specific branch) into a
     * fresh temp directory and returns its path. Caller is responsible for
     * cleanup (e.g. via {@link ProjectExtractionService#cleanup(Path)}).
     */
    public Path clone(String repoUrl, String branch, String token) {
        if (repoUrl == null || !ALLOWED_URL.matcher(repoUrl.trim()).matches()) {
            throw new AnalysisException("Invalid or unsupported repository URL. Expected an https:// GitHub-style URL, e.g. https://github.com/owner/repo");
        }
        String effectiveToken = (token != null && !token.isBlank()) ? token : properties.getDefaultToken();

        Path tempDir;
        try {
            tempDir = Files.createTempDirectory("techdebt-github-");
        } catch (Exception e) {
            throw new AnalysisException("Failed to create temp workspace for git clone: " + e.getMessage(), e);
        }

        CloneCommand cloneCommand = Git.cloneRepository()
                .setURI(repoUrl.trim())
                .setDirectory(tempDir.toFile())
                .setDepth(1)
                .setCloneAllBranches(false)
                .setTimeout(properties.getCloneTimeoutSeconds());

        if (branch != null && !branch.isBlank()) {
            cloneCommand.setBranch(branch.trim());
        }
        if (effectiveToken != null && !effectiveToken.isBlank()) {
            // GitHub accepts any non-empty username with the token as the password for HTTPS auth.
            cloneCommand.setCredentialsProvider(new UsernamePasswordCredentialsProvider(effectiveToken, ""));
        }

        try (Git git = cloneCommand.call()) {
            log.info("Cloned {} (branch={}) into {}", repoUrl, branch == null ? "default" : branch, tempDir);
            return tempDir;
        } catch (Exception e) {
            deleteQuietly(tempDir.toFile());
            throw new AnalysisException("Failed to clone repository " + repoUrl + ": " + e.getMessage(), e);
        }
    }

    private void deleteQuietly(File dir) {
        try (var walk = Files.walk(dir.toPath())) {
            walk.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (Exception ignored) {
                    // best-effort cleanup
                }
            });
        } catch (Exception ignored) {
            // best-effort cleanup
        }
    }
}
