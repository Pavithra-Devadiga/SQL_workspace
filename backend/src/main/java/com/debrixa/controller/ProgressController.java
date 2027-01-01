package com.debrixa.controller;

import com.debrixa.dto.AuthDtos;
import com.debrixa.dto.ProgressDtos;
import com.debrixa.security.UserPrincipal;
import com.debrixa.service.AuthService;
import com.debrixa.service.ProgressService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ProgressController {

    private final ProgressService progressService;
    private final AuthService authService;

    public ProgressController(ProgressService progressService, AuthService authService) {
        this.progressService = progressService;
        this.authService = authService;
    }

    @GetMapping("/progress")
    public ProgressDtos.UserProgressResponse getProgress(@AuthenticationPrincipal UserPrincipal principal) {
        return progressService.getProgress(principal.getId());
    }

    @PutMapping("/progress/{code}/bookmark")
    public Map<String, Boolean> setBookmark(
            @PathVariable String code,
            @RequestBody ProgressDtos.ToggleRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        progressService.setBookmark(principal.getId(), code, req.value());
        return Map.of("ok", true, "value", req.value());
    }

    @PutMapping("/progress/{code}/revision")
    public Map<String, Boolean> setRevision(
            @PathVariable String code,
            @RequestBody ProgressDtos.ToggleRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        progressService.setRevision(principal.getId(), code, req.value());
        return Map.of("ok", true, "value", req.value());
    }

    @PutMapping("/progress/{code}/draft")
    public Map<String, Boolean> saveDraft(
            @PathVariable String code,
            @Valid @RequestBody ProgressDtos.TextRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        progressService.saveDraft(principal.getId(), code, req.text());
        return Map.of("ok", true);
    }

    @PutMapping("/progress/{code}/note")
    public Map<String, Boolean> saveNote(
            @PathVariable String code,
            @Valid @RequestBody ProgressDtos.TextRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        progressService.saveNote(principal.getId(), code, req.text());
        return Map.of("ok", true);
    }

    @PostMapping("/progress/migrate")
    public ProgressDtos.GuestMigrationResponse migrateGuestData(
            @RequestBody ProgressDtos.GuestMigrationRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return progressService.migrateGuestData(principal.getId(), req);
    }

    @PutMapping("/preferences/theme")
    public Map<String, Object> updateTheme(
            @Valid @RequestBody AuthDtos.ThemePreferenceRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        authService.updateTheme(principal.getId(), req.theme());
        return Map.of("ok", true, "theme", req.theme());
    }
}
