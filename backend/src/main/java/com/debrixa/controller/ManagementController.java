package com.debrixa.controller;

import com.debrixa.dto.ContentDtos;
import com.debrixa.dto.ManageDtos;
import com.debrixa.service.ManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Management endpoints strictly restricted to ROLE_ADMIN on the server.
 * Named /api/manage to keep public branding discrete; real security is Spring Security role enforcement.
 */
@RestController
@RequestMapping("/api/manage")
@PreAuthorize("hasRole('ADMIN')")
public class ManagementController {

    private final ManagementService managementService;

    public ManagementController(ManagementService managementService) {
        this.managementService = managementService;
    }

    // --- Topics ---
    @GetMapping("/topics")
    public List<ContentDtos.TopicDto> listTopics() {
        return managementService.listTopics();
    }

    @PostMapping("/topics")
    public ResponseEntity<ContentDtos.TopicDto> createTopic(@Valid @RequestBody ManageDtos.TopicRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(managementService.createTopic(req));
    }

    @PutMapping("/topics/{id}")
    public ContentDtos.TopicDto updateTopic(@PathVariable Long id, @Valid @RequestBody ManageDtos.TopicRequest req) {
        return managementService.updateTopic(id, req);
    }

    @DeleteMapping("/topics/{id}")
    public Map<String, Boolean> deleteTopic(@PathVariable Long id) {
        managementService.deleteTopic(id);
        return Map.of("ok", true);
    }

    // --- Datasets ---
    @GetMapping("/datasets")
    public List<ManageDtos.DatasetAdminDto> listDatasets() {
        return managementService.listDatasets();
    }

    @PostMapping("/datasets")
    public ResponseEntity<ManageDtos.DatasetAdminDto> createDataset(@Valid @RequestBody ManageDtos.DatasetRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(managementService.createDataset(req));
    }

    @PutMapping("/datasets/{id}")
    public ManageDtos.DatasetAdminDto updateDataset(@PathVariable Long id, @Valid @RequestBody ManageDtos.DatasetRequest req) {
        return managementService.updateDataset(id, req);
    }

    @DeleteMapping("/datasets/{id}")
    public Map<String, Boolean> deleteDataset(@PathVariable Long id) {
        managementService.deleteDataset(id);
        return Map.of("ok", true);
    }

    // --- Questions ---
    @GetMapping("/questions")
    public List<ManageDtos.QuestionAdminDto> listQuestions() {
        return managementService.listQuestions();
    }

    @PostMapping("/questions")
    public ResponseEntity<ManageDtos.QuestionAdminDto> createQuestion(@Valid @RequestBody ManageDtos.QuestionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(managementService.createQuestion(req));
    }

    @PutMapping("/questions/{id}")
    public ManageDtos.QuestionAdminDto updateQuestion(@PathVariable Long id, @Valid @RequestBody ManageDtos.QuestionRequest req) {
        return managementService.updateQuestion(id, req);
    }

    @DeleteMapping("/questions/{id}")
    public Map<String, Boolean> deleteQuestion(@PathVariable Long id) {
        managementService.deleteQuestion(id);
        return Map.of("ok", true);
    }

    // --- Guides ---
    @GetMapping("/guides")
    public List<ManageDtos.GuideAdminDto> listGuides() {
        return managementService.listGuides();
    }

    @PostMapping("/guides")
    public ResponseEntity<ManageDtos.GuideAdminDto> createGuide(@Valid @RequestBody ManageDtos.GuideRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(managementService.createGuide(req));
    }

    @PutMapping("/guides/{id}")
    public ManageDtos.GuideAdminDto updateGuide(@PathVariable Long id, @Valid @RequestBody ManageDtos.GuideRequest req) {
        return managementService.updateGuide(id, req);
    }

    @DeleteMapping("/guides/{id}")
    public Map<String, Boolean> deleteGuide(@PathVariable Long id) {
        managementService.deleteGuide(id);
        return Map.of("ok", true);
    }

    // --- Test Presets ---
    @GetMapping("/test-presets")
    public List<ManageDtos.TestPresetAdminDto> listPresets() {
        return managementService.listPresets();
    }

    @PostMapping("/test-presets")
    public ResponseEntity<ManageDtos.TestPresetAdminDto> createPreset(@Valid @RequestBody ManageDtos.TestPresetRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(managementService.createPreset(req));
    }

    @PutMapping("/test-presets/{id}")
    public ManageDtos.TestPresetAdminDto updatePreset(@PathVariable Long id, @Valid @RequestBody ManageDtos.TestPresetRequest req) {
        return managementService.updatePreset(id, req);
    }

    @DeleteMapping("/test-presets/{id}")
    public Map<String, Boolean> deletePreset(@PathVariable Long id) {
        managementService.deletePreset(id);
        return Map.of("ok", true);
    }
}
