package com.techdebt.analyzer.repository;

import com.techdebt.analyzer.model.AnalysisResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnalysisResultRepository extends JpaRepository<AnalysisResult, Long> {

    List<AnalysisResult> findAllByOrderByStartedAtDesc();
}
