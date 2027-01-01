package com.debrixa.controller;

import com.debrixa.dto.AttemptDtos;
import com.debrixa.dto.ProgressDtos;
import com.debrixa.security.UserPrincipal;
import com.debrixa.service.AttemptService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AttemptController {

    private final AttemptService attemptService;

    public AttemptController(AttemptService attemptService) {
        this.attemptService = attemptService;
    }

    @GetMapping("/active-test")
    public ResponseEntity<?> getActiveTest(@AuthenticationPrincipal UserPrincipal principal) {
        ProgressDtos.ActiveTestDto active = attemptService.getActiveTest(principal.getId());
        if (active == null) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(active);
    }

    @PutMapping("/active-test")
    public ProgressDtos.ActiveTestDto saveActiveTest(
            @RequestBody ProgressDtos.ActiveTestDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return attemptService.saveActiveTest(principal.getId(), dto);
    }

    @DeleteMapping("/active-test")
    public Map<String, Boolean> deleteActiveTest(@AuthenticationPrincipal UserPrincipal principal) {
        attemptService.deleteActiveTest(principal.getId());
        return Map.of("ok", true);
    }

    @GetMapping("/attempts")
    public List<AttemptDtos.AttemptSummaryResponse> listAttempts(@AuthenticationPrincipal UserPrincipal principal) {
        return attemptService.listAttempts(principal.getId());
    }

    @GetMapping("/attempts/{attemptRef}")
    public AttemptDtos.AttemptResponse getAttempt(
            @PathVariable String attemptRef,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return attemptService.getAttempt(principal.getId(), attemptRef);
    }
}
