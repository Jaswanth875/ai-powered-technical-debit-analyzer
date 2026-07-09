package com.techdebt.analyzer.service;

import com.techdebt.analyzer.model.DebtIssue;
import com.techdebt.analyzer.model.IssueSeverity;
import com.techdebt.analyzer.model.IssueType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScoringServiceTest {

    private final ScoringService service = new ScoringService();

    private DebtIssue issue(IssueSeverity severity, double hours) {
        return new DebtIssue("File.java", "File", "m", 1, IssueType.LONG_METHOD, severity, "desc", "fix", hours);
    }

    @Test
    void zeroLocReturnsZeroScore() {
        assertEquals(0.0, service.computeDebtScore(List.of(issue(IssueSeverity.CRITICAL, 5.0)), 0, 0.0));
    }

    @Test
    void noIssuesReturnsZeroScore() {
        assertEquals(0.0, service.computeDebtScore(List.of(), 1000, 0.0));
    }

    @Test
    void moreIssuesPerKlocIncreasesScore() {
        List<DebtIssue> few = List.of(issue(IssueSeverity.LOW, 0.5));
        List<DebtIssue> many = List.of(
                issue(IssueSeverity.CRITICAL, 6.0), issue(IssueSeverity.CRITICAL, 6.0),
                issue(IssueSeverity.HIGH, 3.0), issue(IssueSeverity.HIGH, 3.0));

        double lowScore = service.computeDebtScore(few, 1000, 0.0);
        double highScore = service.computeDebtScore(many, 1000, 0.0);

        assertTrue(highScore > lowScore, "Denser, more severe issues should yield a higher score");
    }

    @Test
    void scoreIsCappedAtOneHundred() {
        List<DebtIssue> manyCritical = List.of(
                issue(IssueSeverity.CRITICAL, 6.0), issue(IssueSeverity.CRITICAL, 6.0),
                issue(IssueSeverity.CRITICAL, 6.0), issue(IssueSeverity.CRITICAL, 6.0),
                issue(IssueSeverity.CRITICAL, 6.0), issue(IssueSeverity.CRITICAL, 6.0));

        double score = service.computeDebtScore(manyCritical, 10, 100.0); // tiny codebase, huge duplication
        assertTrue(score <= 100.0);
    }

    @Test
    void remediationHoursSumsAllIssueEstimates() {
        List<DebtIssue> issues = List.of(issue(IssueSeverity.LOW, 0.5), issue(IssueSeverity.HIGH, 3.0));
        assertEquals(3.5, service.computeRemediationHours(issues));
    }
}
