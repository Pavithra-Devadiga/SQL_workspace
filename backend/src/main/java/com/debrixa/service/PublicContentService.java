package com.debrixa.service;

import com.debrixa.dto.ContentDtos;
import com.debrixa.entity.Dataset;
import com.debrixa.entity.DatasetGrading;
import com.debrixa.entity.Question;
import com.debrixa.entity.QuestionGrading;
import com.debrixa.exception.ForbiddenException;
import com.debrixa.exception.NotFoundException;
import com.debrixa.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PublicContentService {

    private final TopicRepository topicRepository;
    private final DatasetRepository datasetRepository;
    private final DatasetGradingRepository datasetGradingRepository;
    private final QuestionRepository questionRepository;
    private final QuestionGradingRepository questionGradingRepository;
    private final GuideRepository guideRepository;
    private final TestPresetRepository testPresetRepository;
    private final UserQuestionProgressRepository progressRepository;
    private final SqlGradingService gradingService;

    public PublicContentService(
            TopicRepository topicRepository,
            DatasetRepository datasetRepository,
            DatasetGradingRepository datasetGradingRepository,
            QuestionRepository questionRepository,
            QuestionGradingRepository questionGradingRepository,
            GuideRepository guideRepository,
            TestPresetRepository testPresetRepository,
            UserQuestionProgressRepository progressRepository,
            SqlGradingService gradingService
    ) {
        this.topicRepository = topicRepository;
        this.datasetRepository = datasetRepository;
        this.datasetGradingRepository = datasetGradingRepository;
        this.questionRepository = questionRepository;
        this.questionGradingRepository = questionGradingRepository;
        this.guideRepository = guideRepository;
        this.testPresetRepository = testPresetRepository;
        this.progressRepository = progressRepository;
        this.gradingService = gradingService;
    }

    @Transactional(readOnly = true)
    public com.debrixa.dto.AuthDtos.PublicStatsResponse getPublicStats() {
        long questions = questionRepository.findAllByPublishedTrueOrderByCodeAsc().size();
        long topics = topicRepository.count();
        long guides = guideRepository.findAllByPublishedTrueOrderByDisplayOrderAscTitleAsc().size();
        long presets = testPresetRepository.findAllByActiveTrueOrderByDisplayOrderAscTitleAsc().size();
        return new com.debrixa.dto.AuthDtos.PublicStatsResponse(questions, topics, guides, presets);
    }

    @Transactional(readOnly = true)
    public List<ContentDtos.TopicDto> listTopics() {
        return topicRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .map(t -> new ContentDtos.TopicDto(t.getId(), t.getName(), t.getDisplayOrder()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ContentDtos.DatasetPublicDto> listDatasets() {
        return datasetRepository.findAllByOrderByCodeAsc().stream()
                .map(d -> new ContentDtos.DatasetPublicDto(d.getCode(), d.getName(), d.getDescription(), d.getMainSql()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ContentDtos.DatasetPublicDto getDataset(String code) {
        Dataset d = datasetRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException("Dataset not found."));
        return new ContentDtos.DatasetPublicDto(d.getCode(), d.getName(), d.getDescription(), d.getMainSql());
    }

    @Transactional(readOnly = true)
    public List<ContentDtos.QuestionPublicDto> listQuestions(String topic, String difficulty, String search) {
        String t = (topic == null || topic.isBlank() || "all".equalsIgnoreCase(topic)) ? "" : topic.trim();
        String d = (difficulty == null || difficulty.isBlank() || "all".equalsIgnoreCase(difficulty)) ? "" : difficulty.trim();
        String s = (search == null || search.isBlank()) ? "" : search.trim();

        List<Question> questions = (t.isEmpty() && d.isEmpty() && s.isEmpty())
                ? questionRepository.findAllByPublishedTrueOrderByCodeAsc()
                : questionRepository.searchPublished(t, d, s);
        Map<Long, QuestionGrading> gradingMap = questionGradingRepository.findAllById(
                questions.stream().map(Question::getId).toList()
        ).stream().collect(Collectors.toMap(QuestionGrading::getQuestionId, g -> g));
        Map<Long, DatasetGrading> dsGradingMap = datasetGradingRepository.findAll().stream()
                .collect(Collectors.toMap(DatasetGrading::getDatasetId, dg -> dg));

        return questions.stream()
                .map(q -> toPublicDto(q, gradingMap.get(q.getId()), dsGradingMap))
                .toList();
    }

    @Transactional(readOnly = true)
    public ContentDtos.QuestionPublicDto getQuestion(String code) {
        Question q = questionRepository.findByCodeAndPublishedTrue(code)
                .orElseThrow(() -> new NotFoundException("Question not found."));
        QuestionGrading qg = questionGradingRepository.findById(q.getId()).orElse(null);
        Map<Long, DatasetGrading> dsGradingMap = datasetGradingRepository.findAll().stream()
                .collect(Collectors.toMap(DatasetGrading::getDatasetId, dg -> dg));
        return toPublicDto(q, qg, dsGradingMap);
    }

    @Transactional(readOnly = true)
    public ContentDtos.QuestionCasesPublicDto getQuestionCasePreview(String code) {
        Question q = questionRepository.findByCodeAndPublishedTrue(code)
                .orElseThrow(() -> new NotFoundException("Question not found."));
        QuestionGrading qg = questionGradingRepository.findById(q.getId())
                .orElseThrow(() -> new NotFoundException("Grading configuration missing."));
        String mainSql = resolveMainSql(q);
        String hiddenSql = resolveHiddenSql(q, qg);
        // Computes Case 1 expected output server-side so solutionSql and hidden Case 2 data never leave the backend
        ContentDtos.QueryResultDto expected = gradingService.executeReferenceQuery(mainSql, qg.getSolutionSql());
        return new ContentDtos.QuestionCasesPublicDto(
                q.getCode(),
                mainSql,
                expected,
                hiddenSql != null && !hiddenSql.isBlank()
        );
    }

    @Transactional(readOnly = true)
    public ContentDtos.HintResponseDto getHint(String code, int index, Long userId, int guestAttempts) {
        Question q = questionRepository.findByCodeAndPublishedTrue(code)
                .orElseThrow(() -> new NotFoundException("Question not found."));
        int attempts = guestAttempts;
        if (userId != null) {
            attempts = progressRepository.findByUserIdAndQuestionCode(userId, code)
                    .map(p -> p.getAttemptCount())
                    .orElse(0);
        }
        if (attempts < 2) {
            throw new ForbiddenException("Make at least 2 submit attempts to unlock hints.");
        }
        QuestionGrading qg = questionGradingRepository.findById(q.getId())
                .orElseThrow(() -> new NotFoundException("Hints not found."));
        List<String> hints = qg.getHints() != null ? qg.getHints() : List.of();
        if (hints.isEmpty()) {
            throw new NotFoundException("No hints available for this question.");
        }
        int safeIdx = Math.max(0, Math.min(index - 1, hints.size() - 1));
        return new ContentDtos.HintResponseDto(q.getCode(), safeIdx + 1, hints.size(), hints.get(safeIdx));
    }

    @Transactional(readOnly = true)
    public ContentDtos.SolutionResponseDto getSolution(String code) {
        Question q = questionRepository.findByCodeAndPublishedTrue(code)
                .orElseThrow(() -> new NotFoundException("Question not found."));
        QuestionGrading qg = questionGradingRepository.findById(q.getId())
                .orElseThrow(() -> new NotFoundException("Solution not found."));
        return new ContentDtos.SolutionResponseDto(q.getCode(), qg.getSolutionSql(), qg.getExplanation());
    }

    @Transactional(readOnly = true)
    public List<ContentDtos.GuideDto> listGuides() {
        return guideRepository.findAllByPublishedTrueOrderByDisplayOrderAscTitleAsc().stream()
                .map(g -> new ContentDtos.GuideDto(g.getSlug(), g.getTitle(), g.getReadingTime(), g.getBodyHtml(), g.getDisplayOrder()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ContentDtos.GuideDto getGuide(String slug) {
        return guideRepository.findBySlugAndPublishedTrue(slug)
                .map(g -> new ContentDtos.GuideDto(g.getSlug(), g.getTitle(), g.getReadingTime(), g.getBodyHtml(), g.getDisplayOrder()))
                .orElseThrow(() -> new NotFoundException("Guide not found."));
    }

    @Transactional(readOnly = true)
    public List<ContentDtos.TestPresetDto> listTestPresets() {
        return testPresetRepository.findAllByActiveTrueOrderByDisplayOrderAscTitleAsc().stream()
                .map(p -> new ContentDtos.TestPresetDto(p.getCode(), p.getTitle(), p.getDifficulty(), p.getQuestionCount(), p.getDurationMinutes(), p.getDescription()))
                .toList();
    }

    public String resolveMainSql(Question q) {
        if (q.getCustomSetupSql() != null && !q.getCustomSetupSql().isBlank()) {
            return q.getCustomSetupSql();
        }
        return q.getDataset() != null ? q.getDataset().getMainSql() : "";
    }

    public String resolveHiddenSql(Question q, QuestionGrading qg) {
        if (qg != null && qg.getCustomHiddenSql() != null && !qg.getCustomHiddenSql().isBlank()) {
            return qg.getCustomHiddenSql();
        }
        if (q.getDataset() != null) {
            return datasetGradingRepository.findById(q.getDataset().getId())
                    .map(DatasetGrading::getHiddenSql)
                    .orElse(null);
        }
        return null;
    }

    private ContentDtos.QuestionPublicDto toPublicDto(
            Question q,
            QuestionGrading qg,
            Map<Long, DatasetGrading> dsGradingMap
    ) {
        int hintCount = (qg != null && qg.getHints() != null) ? qg.getHints().size() : 0;
        boolean hasHidden = (qg != null && qg.getCustomHiddenSql() != null && !qg.getCustomHiddenSql().isBlank());
        if (!hasHidden && q.getDataset() != null) {
            DatasetGrading dg = dsGradingMap.get(q.getDataset().getId());
            hasHidden = dg != null && dg.getHiddenSql() != null && !dg.getHiddenSql().isBlank();
        }
        return new ContentDtos.QuestionPublicDto(
                q.getCode(),
                q.getTitle(),
                q.getTopic().getName(),
                q.getDifficulty(),
                q.getPoints(),
                q.getDataset() != null ? q.getDataset().getCode() : null,
                q.getCustomSetupSql(),
                q.getStatement(),
                q.getUnderstand(),
                q.isOrderMatters(),
                q.isCheckColumnNames(),
                q.getNumericTolerance(),
                hintCount,
                hasHidden
        );
    }
}
