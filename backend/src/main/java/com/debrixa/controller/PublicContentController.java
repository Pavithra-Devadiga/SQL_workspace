package com.debrixa.controller;

import com.debrixa.dto.ContentDtos;
import com.debrixa.security.UserPrincipal;
import com.debrixa.service.PublicContentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PublicContentController {

    private final PublicContentService contentService;

    public PublicContentController(PublicContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/public/stats")
    public com.debrixa.dto.AuthDtos.PublicStatsResponse publicStats() {
        return contentService.getPublicStats();
    }

    @GetMapping("/topics")
    public List<ContentDtos.TopicDto> listTopics() {
        return contentService.listTopics();
    }

    @GetMapping("/datasets")
    public List<ContentDtos.DatasetPublicDto> listDatasets() {
        return contentService.listDatasets();
    }

    @GetMapping("/datasets/{code}")
    public ContentDtos.DatasetPublicDto getDataset(@PathVariable String code) {
        return contentService.getDataset(code);
    }

    @GetMapping("/questions")
    public List<ContentDtos.QuestionPublicDto> listQuestions(
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String search
    ) {
        return contentService.listQuestions(topic, difficulty, search);
    }

    @GetMapping("/questions/{code}")
    public ContentDtos.QuestionPublicDto getQuestion(@PathVariable String code) {
        return contentService.getQuestion(code);
    }

    @GetMapping("/questions/{code}/cases")
    public ContentDtos.QuestionCasesPublicDto getQuestionCases(@PathVariable String code) {
        return contentService.getQuestionCasePreview(code);
    }

    @GetMapping("/questions/{code}/hint")
    public ContentDtos.HintResponseDto getHint(
            @PathVariable String code,
            @RequestParam(defaultValue = "1") int index,
            @RequestParam(defaultValue = "0") int guestAttempts,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long userId = principal != null ? principal.getId() : null;
        return contentService.getHint(code, index, userId, guestAttempts);
    }

    @GetMapping("/questions/{code}/solution")
    public ContentDtos.SolutionResponseDto getSolution(@PathVariable String code) {
        return contentService.getSolution(code);
    }

    @GetMapping("/guides")
    public List<ContentDtos.GuideDto> listGuides() {
        return contentService.listGuides();
    }

    @GetMapping("/guides/{slug}")
    public ContentDtos.GuideDto getGuide(@PathVariable String slug) {
        return contentService.getGuide(slug);
    }

    @GetMapping("/test-presets")
    public List<ContentDtos.TestPresetDto> listTestPresets() {
        return contentService.listTestPresets();
    }
}
