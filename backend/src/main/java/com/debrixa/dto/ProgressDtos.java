package com.debrixa.dto;

import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class ProgressDtos {
    private ProgressDtos() {}

    public record UserProgressResponse(
            Map<String, Boolean> solved,
            List<String> bookmarks,
            List<String> revisions,
            Map<String, String> drafts,
            Map<String, String> notes,
            Map<String, Integer> attemptsByQ
    ) {}

    public record ToggleRequest(boolean value) {}

    public record TextRequest(@Size(max = 50000) String text) {}

    public record ActiveTestDto(
            String id,
            String title,
            List<String> qIds,
            int durationSec,
            long startedAt,
            long endAt,
            int index,
            Map<String, String> answers,
            List<String> flags
    ) {}

    public record GuestMigrationRequest(
            String theme,
            Map<String, Boolean> solved,
            List<String> bookmarks,
            List<String> revisions,
            Map<String, String> drafts,
            Map<String, String> notes,
            Map<String, Integer> attemptsByQ,
            List<AttemptDtos.AttemptMigrationDto> attempts,
            ActiveTestDto activeTest
    ) {}

    public record GuestMigrationResponse(
            int solvedMerged,
            int bookmarksMerged,
            int revisionsMerged,
            int draftsMerged,
            int notesMerged,
            int attemptsImported,
            boolean activeTestImported,
            boolean themeUpdated,
            Instant migratedAt
    ) {}
}
