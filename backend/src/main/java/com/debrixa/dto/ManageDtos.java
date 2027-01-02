package com.debrixa.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public final class ManageDtos {
    private ManageDtos() {}

    // --- Topics ---
    public record TopicRequest(
            @NotBlank @Size(max = 80) String name,
            @Min(0) int displayOrder
    ) {}

    // --- Datasets ---
    public record DatasetAdminDto(
            Long id,
            String code,
            String name,
            String description,
            String mainSql,
            String hiddenSql,
            long questionCount
    ) {}

    public record DatasetRequest(
            @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_-]+$") @Size(max = 60) String code,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 1000) String description,
            @NotBlank String mainSql,
            String hiddenSql
    ) {}

    // --- Questions ---
    public record QuestionAdminDto(
            Long id,
            String code,
            String title,
            String topic,
            String difficulty,
            String datasetCode,
            String customSetupSql,
            String customHiddenSql,
            String statement,
            String understand,
            String solutionSql,
            List<String> hints,
            String explanation,
            boolean orderMatters,
            boolean checkColumnNames,
            double numericTolerance,
            boolean published
    ) {}

    public record QuestionRequest(
            @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_-]+$") @Size(max = 40) String code,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 80) String topic,
            @NotBlank @Pattern(regexp = "^(Easy|Medium|Hard)$") String difficulty,
            @Size(max = 60) String datasetCode,
            String customSetupSql,
            String customHiddenSql,
            @NotBlank String statement,
            String understand,
            @NotBlank String solutionSql,
            List<String> hints,
            String explanation,
            boolean orderMatters,
            boolean checkColumnNames,
            @DecimalMin("0.0") double numericTolerance,
            Boolean published
    ) {}

    // --- Guides ---
    public record GuideAdminDto(
            Long id,
            String slug,
            String title,
            String readingTime,
            String bodyHtml,
            int displayOrder,
            boolean published
    ) {}

    public record GuideRequest(
            @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_-]+$") @Size(max = 80) String slug,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 40) String readingTime,
            @NotBlank String bodyHtml,
            @Min(0) int displayOrder,
            Boolean published
    ) {}

    // --- Test Presets / Teacher Assessments ---
    public record TestPresetAdminDto(
            Long id,
            String code,
            String title,
            String difficulty,
            int questionCount,
            int durationMinutes,
            String description,
            int displayOrder,
            boolean active,
            List<String> questionCodes
    ) {}

    public record TestPresetRequest(
            @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_-]+$") @Size(max = 40) String code,
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Pattern(regexp = "^(Easy|Medium|Hard|Mixed)$") String difficulty,
            @Min(1) @Max(100) int questionCount,
            @Min(1) @Max(300) int durationMinutes,
            @NotBlank @Size(max = 1000) String description,
            @Min(0) int displayOrder,
            Boolean active,
            List<String> questionCodes
    ) {}
}
