package com.techdebt.analyzer.service;

import com.techdebt.analyzer.model.DebtIssue;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Converts raw findings into a single, comparable "technical debt score"
 * (0 = pristine, 100 = severe debt) and a total remediation-hour estimate.
 *
 * The score is a normalized, severity-weighted issue density: it divides
 * the weighted issue total by codebase size (in KLOC) so a 200-file
 * monorepo isn't automatically penalized more than a 5-file microservice
 * with the exact same problems proportionally.
 */
@Service
public class ScoringService {

    private static final double MAX_DENSITY_FOR_SCORE_100 = 40.0; // weighted points per KLOC considered "maximal" debt

    public double computeDebtScore(List<DebtIssue> issues, int totalLinesOfCode, double duplicationPercentage) {
        if (totalLinesOfCode == 0) {
            return 0.0;
        }
        double weightedTotal = issues.stream().mapToDouble(i -> i.getSeverity().getWeight()).sum();
        double kloc = Math.max(totalLinesOfCode / 1000.0, 0.1);
        double density = weightedTotal / kloc;

        double densityScore = Math.min(100.0, (density / MAX_DENSITY_FOR_SCORE_100) * 100.0);
        // Duplication contributes directly too, capped contribution of 20 points.
        double duplicationScore = Math.min(20.0, duplicationPercentage);

        double combined = (densityScore * 0.8) + duplicationScore;
        return Math.round(Math.min(100.0, combined) * 10.0) / 10.0;
    }

    public double computeRemediationHours(List<DebtIssue> issues) {
        double total = issues.stream().mapToDouble(DebtIssue::getEstimatedFixHours).sum();
        return Math.round(total * 10.0) / 10.0;
    }
}
