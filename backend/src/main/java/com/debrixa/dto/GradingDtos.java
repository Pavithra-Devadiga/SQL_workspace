package com.debrixa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public final class GradingDtos {
    private GradingDtos() {}

    public record EvaluateRequest(
            @NotBlank @Size(max = 40) String questionCode,
            @Size(max = 20000) String userSql,
            boolean recordAttempt
    ) {}

    public record DiagnosticsDto(
            Boolean columnsMatched,
            Boolean columnNamesMatched,
            Boolean rowCountMatched,
            Boolean valuesMatched,
            Boolean orderMatched
    ) {}

    public record EvaluateResponse(
            boolean ok,
            String code,
            String reason,
            String caseFailed,
            DiagnosticsDto diagnostics,
            ContentDtos.QueryResultDto actual,
            ContentDtos.QueryResultDto expected,
            Integer attemptCount,
            Boolean solved
    ) {}

    public record EvaluateTestRequest(
            @NotBlank @Size(max = 150) String title,
            @NotEmpty List<String> questionCodes,
            Map<String, String> answers,
            int durationSec,
            int timeSec,
            boolean autoSubmitted,
            String attemptRef
    ) {}
}
