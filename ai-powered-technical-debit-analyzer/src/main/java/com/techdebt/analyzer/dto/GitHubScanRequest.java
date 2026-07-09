package com.techdebt.analyzer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Request body for POST /api/analysis/github. */
public class GitHubScanRequest {

    @NotBlank(message = "repoUrl is required")
    @Pattern(regexp = "^https://[\\w.-]+/[\\w.-]+/[\\w.-]+(?:\\.git)?/?$",
            message = "repoUrl must be an https:// GitHub-style URL, e.g. https://github.com/owner/repo")
    private String repoUrl;

    /** Optional branch to scan; defaults to the repository's default branch. */
    private String branch;

    /** Optional personal access token for private repositories. Falls back to github.default-token if omitted. */
    private String token;

    /** Optional friendly name; defaults to the repository URL. */
    private String projectName;

    public String getRepoUrl() {
        return repoUrl;
    }

    public void setRepoUrl(String repoUrl) {
        this.repoUrl = repoUrl;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }
}
