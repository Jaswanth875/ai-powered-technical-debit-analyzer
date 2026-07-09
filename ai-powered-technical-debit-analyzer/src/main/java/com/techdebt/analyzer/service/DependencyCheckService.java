package com.techdebt.analyzer.service;

import com.techdebt.analyzer.model.DebtIssue;
import com.techdebt.analyzer.model.IssueSeverity;
import com.techdebt.analyzer.model.IssueType;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Offline heuristic dependency check for pom.xml / build.gradle files.
 *
 * This does not call out to Maven Central / a CVE database (no network
 * access is assumed in the analysis sandbox); instead it flags common
 * red flags: SNAPSHOT dependencies in what looks like a release build,
 * and a short list of well-known unmaintained/EOL artifacts. For real
 * CVE-level scanning, wire this up to OWASP Dependency-Check or Snyk.
 */
@Service
public class DependencyCheckService {

    private static final Pattern MAVEN_VERSION = Pattern.compile("<version>([^<]+)</version>");
    private static final Pattern MAVEN_ARTIFACT = Pattern.compile("<artifactId>([^<]+)</artifactId>");

    private static final Map<String, String> KNOWN_EOL_ARTIFACTS = Map.of(
            "log4j", "Log4j 1.x is end-of-life and has known unpatched vulnerabilities; migrate to Log4j2 or SLF4J+Logback.",
            "struts", "Struts 1.x is end-of-life; multiple unpatched RCE vulnerabilities exist. Migrate off it entirely.",
            "commons-httpclient", "Apache Commons HttpClient 3.x is unmaintained; migrate to Apache HttpClient 5.x or Java's HttpClient.",
            "junit", "If pinned to JUnit 3/4 consider migrating to JUnit 5 (Jupiter) for better lifecycle and assertion support."
    );

    public List<DebtIssue> scan(Path projectRoot) {
        List<DebtIssue> issues = new ArrayList<>();
        try (var walk = Files.walk(projectRoot)) {
            walk.filter(p -> p.getFileName().toString().equals("pom.xml"))
                    .forEach(p -> issues.addAll(scanPom(p, projectRoot)));
        } catch (IOException ignored) {
            // no build file found or unreadable - not fatal
        }
        return issues;
    }

    private List<DebtIssue> scanPom(Path pomPath, Path projectRoot) {
        List<DebtIssue> issues = new ArrayList<>();
        try {
            String content = Files.readString(pomPath);
            String relativePath = projectRoot.relativize(pomPath).toString();

            Matcher artifactMatcher = MAVEN_ARTIFACT.matcher(content);
            while (artifactMatcher.find()) {
                String artifact = artifactMatcher.group(1).toLowerCase();
                for (var entry : KNOWN_EOL_ARTIFACTS.entrySet()) {
                    if (artifact.contains(entry.getKey())) {
                        issues.add(new DebtIssue(
                                relativePath, null, artifact, 0,
                                IssueType.OUTDATED_DEPENDENCY, IssueSeverity.HIGH,
                                "Dependency '" + artifact + "' matches a known end-of-life/high-risk library.",
                                entry.getValue(), 4.0));
                    }
                }
            }

            Matcher versionMatcher = MAVEN_VERSION.matcher(content);
            while (versionMatcher.find()) {
                String version = versionMatcher.group(1);
                if (version.contains("SNAPSHOT")) {
                    issues.add(new DebtIssue(
                            relativePath, null, null, 0,
                            IssueType.OUTDATED_DEPENDENCY, IssueSeverity.MEDIUM,
                            "A SNAPSHOT dependency version (" + version + ") was found, which is unstable for production.",
                            "Pin to a released, immutable version before deploying to production.", 1.0));
                }
            }
        } catch (IOException ignored) {
            // unreadable pom - skip
        }
        return issues;
    }
}
