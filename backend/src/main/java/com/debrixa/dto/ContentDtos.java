package com.debrixa.dto;

import java.util.List;

/**
 * Public content DTOs. Strictly omit solutionSql, customHiddenSql, and dataset hiddenSql.
 */
public final class ContentDtos {
    private ContentDtos() {}

    public record TopicDto(
            Long id,
            String name,
            int displayOrder
    ) {}

    public record DatasetPublicDto(
            String code,
            String name,
            String description,
            String mainSql
    ) {}

    public record QuestionPublicDto(
            String id,
            String title,
            String topic,
            String difficulty,
            int points,
            String schema,
            String customSetupSql,
            String statement,
            String understand,
            boolean orderMatters,
            boolean checkColumnNames,
            double numericTolerance,
            int hintCount,
            boolean hasHiddenCase
    ) {}

    public record GuideDto(
            String id,
            String title,
            String readingTime,
            String body,
            int displayOrder
    ) {}

    public record TestPresetDto(
            String id,
            String title,
            String difficulty,
            int count,
            int minutes,
            String desc,
            List<String> questionCodes
    ) {}

    public record QueryResultDto(
            List<String> columns,
            List<List<Object>> values
    ) {}

    public record QuestionCasesPublicDto(
            String questionCode,
            String mainSetupSql,
            QueryResultDto mainExpected,
            boolean hasHiddenCase
    ) {}

    public record HintResponseDto(
            String questionCode,
            int hintNumber,
            int totalHints,
            String hint
    ) {}

    public record SolutionResponseDto(
            String questionCode,
            String solutionSql,
            String explanation
    ) {}
}
