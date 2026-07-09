package com.techdebt.analyzer.repository;

import com.techdebt.analyzer.model.DebtIssue;
import com.techdebt.analyzer.model.IssueSeverity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DebtIssueRepository extends JpaRepository<DebtIssue, Long> {

    Page<DebtIssue> findByAnalysisResultIdAndSeverity(Long analysisResultId, IssueSeverity severity, Pageable pageable);

    Page<DebtIssue> findByAnalysisResultId(Long analysisResultId, Pageable pageable);
}
