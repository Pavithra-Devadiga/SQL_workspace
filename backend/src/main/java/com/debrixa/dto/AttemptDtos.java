package com.debrixa.dto;

import java.util.List;
import java.util.Map;

public final class AttemptDtos {
    private AttemptDtos() {}

    public record AttemptDetailDto(
            String id,
            String title,
            String topic,
            String difficulty,
            int points,
            int earned,
            String userSql,
            String solutionSql,
            boolean ok,
            String code,
            String reason,
            String explanation
    ) {}

    public record AttemptResponse(
            String id,
            String title,
            String date,
            int score,
            int total,
            int pointsEarned,
            int totalPoints,
            int pct,
            int timeSec,
            boolean autoSubmitted,
            List<String> qIds,
            int durationMin,
            Map<String, Map<String, Integer>> topicStats,
            List<AttemptDetailDto> details
    ) {}

    public record AttemptSummaryResponse(
            String id,
            String title,
            String date,
            int score,
            int total,
            int pointsEarned,
            int totalPoints,
            int pct,
            int timeSec,
            boolean autoSubmitted,
            int durationMin
    ) {}

    public record AttemptMigrationDto(
            String id,
            String title,
            String date,
            int score,
            int total,
            Integer pointsEarned,
            Integer totalPoints,
            int pct,
            int timeSec,
            boolean autoSubmitted,
            List<String> qIds,
            int durationMin,
            Map<String, Map<String, Integer>> topicStats,
            List<AttemptDetailDto> details
    ) {}
}
