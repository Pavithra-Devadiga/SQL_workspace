package com.debrixa.service;

import com.debrixa.dto.ContentDtos;
import com.debrixa.dto.ManageDtos;
import com.debrixa.entity.*;
import com.debrixa.exception.BadRequestException;
import com.debrixa.exception.ConflictException;
import com.debrixa.exception.NotFoundException;
import com.debrixa.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ManagementService {

    private final TopicRepository topicRepository;
    private final DatasetRepository datasetRepository;
    private final DatasetGradingRepository datasetGradingRepository;
    private final QuestionRepository questionRepository;
    private final QuestionGradingRepository questionGradingRepository;
    private final GuideRepository guideRepository;
    private final TestPresetRepository testPresetRepository;
    private final HtmlSanitizerService sanitizer;
    private final SqlGradingService gradingService;

    public ManagementService(
            TopicRepository topicRepository,
            DatasetRepository datasetRepository,
            DatasetGradingRepository datasetGradingRepository,
            QuestionRepository questionRepository,
            QuestionGradingRepository questionGradingRepository,
            GuideRepository guideRepository,
            TestPresetRepository testPresetRepository,
            HtmlSanitizerService sanitizer,
            SqlGradingService gradingService
    ) {
        this.topicRepository = topicRepository;
        this.datasetRepository = datasetRepository;
        this.datasetGradingRepository = datasetGradingRepository;
        this.questionRepository = questionRepository;
        this.questionGradingRepository = questionGradingRepository;
        this.guideRepository = guideRepository;
        this.testPresetRepository = testPresetRepository;
        this.sanitizer = sanitizer;
        this.gradingService = gradingService;
    }

    // ==================== TOPICS ====================

    @Transactional(readOnly = true)
    public List<ContentDtos.TopicDto> listTopics() {
        return topicRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .map(t -> new ContentDtos.TopicDto(t.getId(), t.getName(), t.getDisplayOrder()))
                .toList();
    }

    @Transactional
    public ContentDtos.TopicDto createTopic(ManageDtos.TopicRequest req) {
        if (topicRepository.existsByNameIgnoreCase(req.name().trim())) {
            throw new ConflictException("Topic already exists.");
        }
        Topic t = new Topic();
        t.setName(req.name().trim());
        t.setDisplayOrder(req.displayOrder());
        t = topicRepository.save(t);
        return new ContentDtos.TopicDto(t.getId(), t.getName(), t.getDisplayOrder());
    }

    @Transactional
    public ContentDtos.TopicDto updateTopic(Long id, ManageDtos.TopicRequest req) {
        Topic t = topicRepository.findById(id).orElseThrow(() -> new NotFoundException("Topic not found."));
        String nextName = req.name().trim();
        if (!t.getName().equalsIgnoreCase(nextName) && topicRepository.existsByNameIgnoreCase(nextName)) {
            throw new ConflictException("Topic name already exists.");
        }
        t.setName(nextName);
        t.setDisplayOrder(req.displayOrder());
        t = topicRepository.save(t);
        return new ContentDtos.TopicDto(t.getId(), t.getName(), t.getDisplayOrder());
    }

    @Transactional
    public void deleteTopic(Long id) {
        if (!topicRepository.existsById(id)) throw new NotFoundException("Topic not found.");
        if (questionRepository.countByTopicId(id) > 0) {
            throw new ConflictException("Cannot delete a topic that still has questions assigned.");
        }
        topicRepository.deleteById(id);
    }

    // ==================== DATASETS ====================

    @Transactional(readOnly = true)
    public List<ManageDtos.DatasetAdminDto> listDatasets() {
        Map<Long, DatasetGrading> gm = datasetGradingRepository.findAll().stream()
                .collect(Collectors.toMap(DatasetGrading::getDatasetId, dg -> dg));
        return datasetRepository.findAllByOrderByCodeAsc().stream()
                .map(d -> toDatasetAdminDto(d, gm.get(d.getId())))
                .toList();
    }

    @Transactional
    public ManageDtos.DatasetAdminDto createDataset(ManageDtos.DatasetRequest req) {
        if (datasetRepository.existsByCode(req.code().trim())) {
            throw new ConflictException("Dataset code already exists.");
        }
        Dataset d = new Dataset();
        d.setCode(req.code().trim());
        d.setName(req.name().trim());
        d.setDescription(req.description());
        d.setMainSql(req.mainSql());
        d = datasetRepository.save(d);

        DatasetGrading dg = new DatasetGrading();
        dg.setDataset(d);
        dg.setHiddenSql(blankToNull(req.hiddenSql()));
        datasetGradingRepository.save(dg);
        return toDatasetAdminDto(d, dg);
    }

    @Transactional
    public ManageDtos.DatasetAdminDto updateDataset(Long id, ManageDtos.DatasetRequest req) {
        Dataset d = datasetRepository.findById(id).orElseThrow(() -> new NotFoundException("Dataset not found."));
        String nextCode = req.code().trim();
        if (!d.getCode().equals(nextCode) && datasetRepository.existsByCode(nextCode)) {
            throw new ConflictException("Dataset code already exists.");
        }
        d.setCode(nextCode);
        d.setName(req.name().trim());
        d.setDescription(req.description());
        d.setMainSql(req.mainSql());
        d = datasetRepository.save(d);

        DatasetGrading dg = datasetGradingRepository.findById(id).orElseGet(() -> {
            DatasetGrading n = new DatasetGrading();
            n.setDataset(datasetRepository.getReferenceById(id));
            return n;
        });
        dg.setHiddenSql(blankToNull(req.hiddenSql()));
        datasetGradingRepository.save(dg);
        return toDatasetAdminDto(d, dg);
    }

    @Transactional
    public void deleteDataset(Long id) {
        if (!datasetRepository.existsById(id)) throw new NotFoundException("Dataset not found.");
        if (questionRepository.countByDatasetId(id) > 0) {
            throw new ConflictException("Cannot delete a dataset that is referenced by existing questions.");
        }
        datasetRepository.deleteById(id);
    }

    // ==================== QUESTIONS ====================

    @Transactional(readOnly = true)
    public List<ManageDtos.QuestionAdminDto> listQuestions() {
        List<Question> qs = questionRepository.findAllByOrderByCodeAsc().stream()
                .sorted(PublicContentService.NATURAL_CODE_ORDER)
                .toList();
        Map<Long, QuestionGrading> gm = questionGradingRepository.findAllById(
                qs.stream().map(Question::getId).toList()
        ).stream().collect(Collectors.toMap(QuestionGrading::getQuestionId, g -> g));
        return qs.stream().map(q -> toQuestionAdminDto(q, gm.get(q.getId()))).toList();
    }

    @Transactional
    public ManageDtos.QuestionAdminDto createQuestion(ManageDtos.QuestionRequest req) {
        String code = req.code().trim();
        if (questionRepository.existsByCode(code)) {
            throw new ConflictException("Question code already exists.");
        }
        Question q = new Question();
        applyQuestionFields(q, req, code);
        q = questionRepository.save(q);

        QuestionGrading qg = new QuestionGrading();
        qg.setQuestion(q);
        qg.setCustomHiddenSql(blankToNull(req.customHiddenSql()));
        qg.setSolutionSql(req.solutionSql().trim());
        qg.setHints(cleanHints(req.hints()));
        qg.setExplanation(req.explanation());

        validateReferenceSql(q, qg);
        questionGradingRepository.save(qg);
        return toQuestionAdminDto(q, qg);
    }

    @Transactional
    public ManageDtos.QuestionAdminDto updateQuestion(Long id, ManageDtos.QuestionRequest req) {
        Question q = questionRepository.findById(id).orElseThrow(() -> new NotFoundException("Question not found."));
        String nextCode = req.code().trim();
        if (!q.getCode().equals(nextCode) && questionRepository.existsByCode(nextCode)) {
            throw new ConflictException("Question code already exists.");
        }
        applyQuestionFields(q, req, nextCode);
        q = questionRepository.save(q);

        QuestionGrading qg = questionGradingRepository.findById(id).orElseGet(() -> {
            QuestionGrading n = new QuestionGrading();
            n.setQuestion(questionRepository.getReferenceById(id));
            return n;
        });
        qg.setCustomHiddenSql(blankToNull(req.customHiddenSql()));
        qg.setSolutionSql(req.solutionSql().trim());
        qg.setHints(cleanHints(req.hints()));
        qg.setExplanation(req.explanation());

        validateReferenceSql(q, qg);
        questionGradingRepository.save(qg);
        return toQuestionAdminDto(q, qg);
    }

    @Transactional
    public void deleteQuestion(Long id) {
        if (!questionRepository.existsById(id)) throw new NotFoundException("Question not found.");
        questionRepository.deleteById(id);
    }

    // ==================== GUIDES ====================

    @Transactional(readOnly = true)
    public List<ManageDtos.GuideAdminDto> listGuides() {
        return guideRepository.findAllByOrderByDisplayOrderAscTitleAsc().stream()
                .map(this::toGuideAdminDto)
                .toList();
    }

    @Transactional
    public ManageDtos.GuideAdminDto createGuide(ManageDtos.GuideRequest req) {
        String slug = req.slug().trim();
        if (guideRepository.existsBySlug(slug)) {
            throw new ConflictException("Guide slug already exists.");
        }
        Guide g = new Guide();
        g.setSlug(slug);
        g.setTitle(req.title().trim());
        g.setReadingTime(req.readingTime().trim());
        g.setBodyHtml(sanitizer.sanitize(req.bodyHtml()));
        g.setDisplayOrder(req.displayOrder());
        g.setPublished(req.published() == null || req.published());
        return toGuideAdminDto(guideRepository.save(g));
    }

    @Transactional
    public ManageDtos.GuideAdminDto updateGuide(Long id, ManageDtos.GuideRequest req) {
        Guide g = guideRepository.findById(id).orElseThrow(() -> new NotFoundException("Guide not found."));
        String slug = req.slug().trim();
        if (!g.getSlug().equals(slug) && guideRepository.existsBySlug(slug)) {
            throw new ConflictException("Guide slug already exists.");
        }
        g.setSlug(slug);
        g.setTitle(req.title().trim());
        g.setReadingTime(req.readingTime().trim());
        g.setBodyHtml(sanitizer.sanitize(req.bodyHtml()));
        g.setDisplayOrder(req.displayOrder());
        if (req.published() != null) g.setPublished(req.published());
        return toGuideAdminDto(guideRepository.save(g));
    }

    @Transactional
    public void deleteGuide(Long id) {
        if (!guideRepository.existsById(id)) throw new NotFoundException("Guide not found.");
        guideRepository.deleteById(id);
    }

    // ==================== TEST PRESETS ====================

    @Transactional(readOnly = true)
    public List<ManageDtos.TestPresetAdminDto> listPresets() {
        return testPresetRepository.findAllByOrderByDisplayOrderAscTitleAsc().stream()
                .map(this::toPresetAdminDto)
                .toList();
    }

    @Transactional
    public ManageDtos.TestPresetAdminDto createPreset(ManageDtos.TestPresetRequest req) {
        String code = req.code().trim();
        if (testPresetRepository.existsByCode(code)) {
            throw new ConflictException("Test preset code already exists.");
        }
        TestPreset p = new TestPreset();
        applyPresetFields(p, req, code);
        return toPresetAdminDto(testPresetRepository.save(p));
    }

    @Transactional
    public ManageDtos.TestPresetAdminDto updatePreset(Long id, ManageDtos.TestPresetRequest req) {
        TestPreset p = testPresetRepository.findById(id).orElseThrow(() -> new NotFoundException("Test preset not found."));
        String code = req.code().trim();
        if (!p.getCode().equals(code) && testPresetRepository.existsByCode(code)) {
            throw new ConflictException("Test preset code already exists.");
        }
        applyPresetFields(p, req, code);
        return toPresetAdminDto(testPresetRepository.save(p));
    }

    @Transactional
    public void deletePreset(Long id) {
        if (!testPresetRepository.existsById(id)) throw new NotFoundException("Test preset not found.");
        testPresetRepository.deleteById(id);
    }

    // ==================== HELPERS ====================

    private void applyQuestionFields(Question q, ManageDtos.QuestionRequest req, String code) {
        Topic topic = topicRepository.findByNameIgnoreCase(req.topic().trim()).orElseGet(() -> {
            Topic nt = new Topic();
            nt.setName(req.topic().trim());
            nt.setDisplayOrder(100);
            return topicRepository.save(nt);
        });
        Dataset ds = null;
        if (req.datasetCode() != null && !req.datasetCode().isBlank()) {
            ds = datasetRepository.findByCode(req.datasetCode().trim())
                    .orElseThrow(() -> new BadRequestException("Referenced dataset does not exist: " + req.datasetCode()));
        }
        if (ds == null && (req.customSetupSql() == null || req.customSetupSql().isBlank())) {
            throw new BadRequestException("Provide either a datasetCode or customSetupSql.");
        }

        q.setCode(code);
        q.setTitle(req.title().trim());
        q.setTopic(topic);
        q.setDifficulty(req.difficulty());
        q.setDataset(ds);
        q.setCustomSetupSql(blankToNull(req.customSetupSql()));
        q.setStatement(req.statement().trim());
        q.setUnderstand(req.understand());
        q.setOrderMatters(req.orderMatters());
        q.setCheckColumnNames(req.checkColumnNames());
        q.setNumericTolerance(req.numericTolerance());
        if (req.published() != null) q.setPublished(req.published());
    }

    private void validateReferenceSql(Question q, QuestionGrading qg) {
        String mainSql = q.getCustomSetupSql() != null && !q.getCustomSetupSql().isBlank()
                ? q.getCustomSetupSql()
                : (q.getDataset() != null ? q.getDataset().getMainSql() : "");
        try {
            gradingService.executeReferenceQuery(mainSql, qg.getSolutionSql());
        } catch (Exception ex) {
            throw new BadRequestException("Reference solution failed against main dataset: " + ex.getMessage());
        }
        String hiddenSql = qg.getCustomHiddenSql();
        if ((hiddenSql == null || hiddenSql.isBlank()) && q.getDataset() != null) {
            hiddenSql = datasetGradingRepository.findById(q.getDataset().getId())
                    .map(DatasetGrading::getHiddenSql)
                    .orElse(null);
        }
        if (hiddenSql != null && !hiddenSql.isBlank()) {
            try {
                gradingService.executeReferenceQuery(hiddenSql, qg.getSolutionSql());
            } catch (Exception ex) {
                throw new BadRequestException("Reference solution failed against hidden Case 2 dataset: " + ex.getMessage());
            }
        }
    }

    private void applyPresetFields(TestPreset p, ManageDtos.TestPresetRequest req, String code) {
        List<String> curated = new ArrayList<>();
        if (req.questionCodes() != null) {
            for (String raw : req.questionCodes()) {
                if (raw == null || raw.isBlank()) continue;
                String qc = raw.trim();
                if (!curated.contains(qc)) {
                    if (!questionRepository.existsByCode(qc)) {
                        throw new BadRequestException("Referenced question does not exist: " + qc);
                    }
                    curated.add(qc);
                }
            }
        }
        p.setCode(code);
        p.setTitle(req.title().trim());
        p.setDifficulty(req.difficulty());
        p.setQuestionCodes(curated);
        p.setQuestionCount(curated.isEmpty() ? req.questionCount() : curated.size());
        p.setDurationMinutes(req.durationMinutes());
        p.setDescription(req.description().trim());
        p.setDisplayOrder(req.displayOrder());
        if (req.active() != null) p.setActive(req.active());
    }

    private List<String> cleanHints(List<String> hints) {
        if (hints == null) return new ArrayList<>();
        return hints.stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private ManageDtos.DatasetAdminDto toDatasetAdminDto(Dataset d, DatasetGrading dg) {
        return new ManageDtos.DatasetAdminDto(
                d.getId(), d.getCode(), d.getName(), d.getDescription(),
                d.getMainSql(), dg != null ? dg.getHiddenSql() : null,
                questionRepository.countByDatasetId(d.getId())
        );
    }

    private ManageDtos.QuestionAdminDto toQuestionAdminDto(Question q, QuestionGrading qg) {
        return new ManageDtos.QuestionAdminDto(
                q.getId(), q.getCode(), q.getTitle(), q.getTopic().getName(), q.getDifficulty(),
                q.getDataset() != null ? q.getDataset().getCode() : null,
                q.getCustomSetupSql(),
                qg != null ? qg.getCustomHiddenSql() : null,
                q.getStatement(), q.getUnderstand(),
                qg != null ? qg.getSolutionSql() : "",
                qg != null ? qg.getHints() : List.of(),
                qg != null ? qg.getExplanation() : "",
                q.isOrderMatters(), q.isCheckColumnNames(), q.getNumericTolerance(),
                q.isPublished()
        );
    }

    private ManageDtos.GuideAdminDto toGuideAdminDto(Guide g) {
        return new ManageDtos.GuideAdminDto(
                g.getId(), g.getSlug(), g.getTitle(), g.getReadingTime(),
                g.getBodyHtml(), g.getDisplayOrder(), g.isPublished()
        );
    }

    private ManageDtos.TestPresetAdminDto toPresetAdminDto(TestPreset p) {
        return new ManageDtos.TestPresetAdminDto(
                p.getId(), p.getCode(), p.getTitle(), p.getDifficulty(),
                p.getQuestionCount(), p.getDurationMinutes(), p.getDescription(),
                p.getDisplayOrder(), p.isActive(),
                p.getQuestionCodes() != null ? p.getQuestionCodes() : List.of()
        );
    }
}
