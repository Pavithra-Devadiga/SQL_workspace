package com.debrixa.service;

import com.debrixa.dto.ContentDtos;
import com.debrixa.dto.GradingDtos;

/**
 * Pluggable SQL grading contract.
 * Keeps grading isolated behind an interface so an external sandboxed runner can be swapped in later.
 */
public interface SqlGradingService {

    ContentDtos.QueryResultDto executeReferenceQuery(String setupSql, String solutionSql);

    GradingDtos.EvaluateResponse evaluate(
            String mainSetupSql,
            String hiddenSetupSql,
            String solutionSql,
            String userSql,
            boolean orderMatters,
            boolean checkColumnNames,
            double numericTolerance
    );

    GradingDtos.EvaluateResponse compareResults(
            ContentDtos.QueryResultDto actual,
            ContentDtos.QueryResultDto expected,
            boolean orderMatters,
            boolean checkColumnNames,
            double numericTolerance
    );
}
