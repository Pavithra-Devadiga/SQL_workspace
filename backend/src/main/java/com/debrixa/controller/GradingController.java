package com.debrixa.controller;

import com.debrixa.dto.AttemptDtos;
import com.debrixa.dto.GradingDtos;
import com.debrixa.security.UserPrincipal;
import com.debrixa.service.AttemptService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/grading")
public class GradingController {

    private final AttemptService attemptService;

    public GradingController(AttemptService attemptService) {
        this.attemptService = attemptService;
    }

    @PostMapping("/evaluate")
    public GradingDtos.EvaluateResponse evaluateQuestion(
            @Valid @RequestBody GradingDtos.EvaluateRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = principal != null ? principal.getId() : null;
        return attemptService.evaluateQuestion(req, userId);
    }

    @PostMapping("/evaluate-test")
    public AttemptDtos.AttemptResponse evaluateTest(
            @Valid @RequestBody GradingDtos.EvaluateTestRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = principal != null ? principal.getId() : null;
        return attemptService.evaluateTest(req, userId);
    }
}
