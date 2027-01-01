package com.debrixa.service;

import com.debrixa.dto.AttemptDtos;
import com.debrixa.dto.GradingDtos;
import com.debrixa.dto.ProgressDtos;
import com.debrixa.entity.*;
import com.debrixa.exception.NotFoundException;
import com.debrixa.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class AttemptService {

    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final QuestionGradingRepository questionGradingRepository;
    private final ActiveTestRepository activeTestRepository;
    private final TestAttemptRepository attemptRepository;
    private final PublicContentService publicContentService;
    private final SqlGradingService gradingService;
    private final ProgressService progressService;

    public AttemptService(
            UserRepository userRepository,
            QuestionRepository questionRepository,
            QuestionGradingRepository questionGradingRepository,
            ActiveTestRepository activeTestRepository,
            TestAttemptRepository attemptRepository,
            PublicContentService publicContentService,
            SqlGradingService gradingService,
            ProgressService progressService
    ) {
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.questionGradingRepository = questionGradingRepository;
        this.activeTestRepository = activeTestRepository;
        this.attemptRepository = attemptRepository;
        this.publicContentService = publicContentService;
        this.gradingService = gradingService;
        this.progressService = progressService;
    }

    @Transactional
    public GradingDtos.EvaluateResponse evaluateQuestion(GradingDtos.EvaluateRequest req, Long userId) {
        Question q = questionRepository.findByCodeAndPublishedTrue(req.questionCode())
                .orElseThrow(() -> new NotFoundException("Question not found."));
        QuestionGrading qg = questionGradingRepository.findById(q.getId())
                .orElseThrow(() -> new NotFoundException("Grading data not found."));

        String mainSql = publicContentService.resolveMainSql(q);
        String hiddenSql = publicContentService.resolveHiddenSql(q, qg);

        GradingDtos.EvaluateResponse res = gradingService.evaluate(
                mainSql, hiddenSql, qg.getSolutionSql(), req.userSql(),
                q.isOrderMatters(), q.isCheckColumnNames(), q.getNumericTolerance()
        );

        Integer attemptCount = null;
        Boolean solved = null;
        if (userId != null && req.recordAttempt()) {
            UserQuestionProgress p = progressService.recordAttempt(userId, q.getCode(), res.ok());
            attemptCount = p.getAttemptCount();
            solved = p.isSolved();
        }

        return new GradingDtos.EvaluateResponse(
                res.ok(), res.code(), res.reason(), res.caseFailed(),
                res.diagnostics(), res.actual(), res.expected(),
                attemptCount, solved
        );
    }

    @Transactional
    public AttemptDtos.AttemptResponse evaluateTest(GradingDtos.EvaluateTestRequest req, Long userId) {
        String attemptRef = (req.attemptRef() != null && !req.attemptRef().isBlank())
                ? req.attemptRef()
                : "att-" + Long.toString(System.currentTimeMillis(), 36) + "-" + UUID.randomUUID().toString().substring(0, 6);

        Map<String, String> answers = req.answers() != null ? req.answers() : Map.of();
        Map<String, Map<String, Integer>> topicStats = new LinkedHashMap<>();
        List<AttemptDtos.AttemptDetailDto> details = new ArrayList<>();
        List<String> validCodes = new ArrayList<>();

        int score = 0, pointsEarned = 0, totalPoints = 0;

        for (String qCode : req.questionCodes()) {
            Optional<Question> qOpt = questionRepository.findByCodeAndPublishedTrue(qCode);
            if (qOpt.isEmpty()) continue;
            Question q = qOpt.get();
            Optional<QuestionGrading> qgOpt = questionGradingRepository.findById(q.getId());
            if (qgOpt.isEmpty()) continue;
            QuestionGrading qg = qgOpt.get();

            validCodes.add(q.getCode());
            int pts = q.getPoints();
            totalPoints += pts;

            String userSql = answers.getOrDefault(q.getCode(), "");
            String mainSql = publicContentService.resolveMainSql(q);
            String hiddenSql = publicContentService.resolveHiddenSql(q, qg);

            GradingDtos.EvaluateResponse g = gradingService.evaluate(
                    mainSql, hiddenSql, qg.getSolutionSql(), userSql,
                    q.isOrderMatters(), q.isCheckColumnNames(), q.getNumericTolerance()
            );

            if (g.ok()) {
                score++;
                pointsEarned += pts;
            }
            Map<String, Integer> ts = topicStats.computeIfAbsent(q.getTopic().getName(), k -> {
                Map<String, Integer> m = new LinkedHashMap<>();
                m.put("correct", 0);
                m.put("total", 0);
                return m;
            });
            ts.put("total", ts.get("total") + 1);
            if (g.ok()) ts.put("correct", ts.get("correct") + 1);

            details.add(new AttemptDtos.AttemptDetailDto(
                    q.getCode(), q.getTitle(), q.getTopic().getName(), q.getDifficulty(),
                    pts, g.ok() ? pts : 0, userSql, qg.getSolutionSql(),
                    g.ok(), g.code(), g.reason(), qg.getExplanation()
            ));
        }

        int total = details.size();
        int pct = total > 0 ? Math.round((score * 100f) / total) : 0;
        int safeDurationSec = Math.max(60, req.durationSec());
        int safeTimeSec = Math.max(0, Math.min(safeDurationSec, req.timeSec()));
        int durationMin = Math.max(1, Math.round(safeDurationSec / 60f));
        Instant now = Instant.now();

        if (userId != null) {
            User user = userRepository.getReferenceById(userId);
            TestAttempt a = new TestAttempt();
            a.setAttemptRef(attemptRef);
            a.setUser(user);
            a.setTitle(req.title());
            a.setScore(score);
            a.setTotalQuestions(total);
            a.setPointsEarned(pointsEarned);
            a.setTotalPoints(totalPoints);
            a.setPct(pct);
            a.setTimeSec(safeTimeSec);
            a.setDurationMin(durationMin);
            a.setAutoSubmitted(req.autoSubmitted());
            a.setQuestionCodes(validCodes);
            a.setTopicStats(topicStats);
            a.setSubmittedAt(now);

            for (AttemptDtos.AttemptDetailDto d : details) {
                TestAttemptDetail td = new TestAttemptDetail();
                td.setAttempt(a);
                td.setQuestionCode(d.id());
                td.setTitle(d.title());
                td.setTopic(d.topic());
                td.setDifficulty(d.difficulty());
                td.setPoints(d.points());
                td.setEarned(d.earned());
                td.setUserSql(d.userSql());
                td.setSolutionSql(d.solutionSql());
                td.setPassed(d.ok());
                td.setResultCode(d.code());
                td.setReason(d.reason());
                td.setExplanation(d.explanation());
                a.getDetails().add(td);
            }
            attemptRepository.save(a);
            activeTestRepository.deleteByUserId(userId);
        }

        return new AttemptDtos.AttemptResponse(
                attemptRef, req.title(), now.toString(),
                score, total, pointsEarned, totalPoints, pct, safeTimeSec,
                req.autoSubmitted(), validCodes, durationMin, topicStats, details
        );
    }

    @Transactional(readOnly = true)
    public List<AttemptDtos.AttemptSummaryResponse> listAttempts(Long userId) {
        return attemptRepository.findAllByUserIdOrderBySubmittedAtDesc(userId).stream()
                .map(a -> new AttemptDtos.AttemptSummaryResponse(
                        a.getAttemptRef(), a.getTitle(), a.getSubmittedAt().toString(),
                        a.getScore(), a.getTotalQuestions(), a.getPointsEarned(), a.getTotalPoints(),
                        a.getPct(), a.getTimeSec(), a.isAutoSubmitted(), a.getDurationMin()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public AttemptDtos.AttemptResponse getAttempt(Long userId, String attemptRef) {
        TestAttempt a = attemptRepository.findByUserIdAndAttemptRef(userId, attemptRef)
                .orElseThrow(() -> new NotFoundException("Attempt not found."));
        List<AttemptDtos.AttemptDetailDto> details = a.getDetails().stream()
                .map(d -> new AttemptDtos.AttemptDetailDto(
                        d.getQuestionCode(), d.getTitle(), d.getTopic(), d.getDifficulty(),
                        d.getPoints(), d.getEarned(), d.getUserSql(), d.getSolutionSql(),
                        d.isPassed(), d.getResultCode(), d.getReason(), d.getExplanation()
                ))
                .toList();
        return new AttemptDtos.AttemptResponse(
                a.getAttemptRef(), a.getTitle(), a.getSubmittedAt().toString(),
                a.getScore(), a.getTotalQuestions(), a.getPointsEarned(), a.getTotalPoints(),
                a.getPct(), a.getTimeSec(), a.isAutoSubmitted(), a.getQuestionCodes(),
                a.getDurationMin(), a.getTopicStats(), details
        );
    }

    @Transactional(readOnly = true)
    public ProgressDtos.ActiveTestDto getActiveTest(Long userId) {
        return activeTestRepository.findByUserId(userId)
                .map(at -> new ProgressDtos.ActiveTestDto(
                        at.getAttemptRef(), at.getTitle(), at.getQuestionCodes(),
                        at.getDurationSec(), at.getStartedAt().toEpochMilli(), at.getEndAt().toEpochMilli(),
                        at.getCurrentIndex(), at.getAnswers(), at.getFlags()
                ))
                .orElse(null);
    }

    @Transactional
    public ProgressDtos.ActiveTestDto saveActiveTest(Long userId, ProgressDtos.ActiveTestDto dto) {
        User user = userRepository.getReferenceById(userId);
        ActiveTest at = activeTestRepository.findByUserId(userId).orElseGet(() -> {
            ActiveTest n = new ActiveTest();
            n.setUser(user);
            return n;
        });
        at.setAttemptRef(dto.id() != null && !dto.id().isBlank() ? dto.id() : "att-" + System.currentTimeMillis());
        at.setTitle(dto.title() != null ? dto.title() : "SQL Test");
        at.setQuestionCodes(dto.qIds() != null ? dto.qIds() : List.of());
        at.setDurationSec(Math.max(60, dto.durationSec()));
        at.setStartedAt(Instant.ofEpochMilli(dto.startedAt() > 0 ? dto.startedAt() : System.currentTimeMillis()));
        at.setEndAt(Instant.ofEpochMilli(dto.endAt() > 0 ? dto.endAt() : System.currentTimeMillis() + 900_000L));
        at.setCurrentIndex(Math.max(0, dto.index()));
        at.setAnswers(dto.answers() != null ? dto.answers() : Map.of());
        at.setFlags(dto.flags() != null ? dto.flags() : List.of());
        at = activeTestRepository.save(at);
        return new ProgressDtos.ActiveTestDto(
                at.getAttemptRef(), at.getTitle(), at.getQuestionCodes(),
                at.getDurationSec(), at.getStartedAt().toEpochMilli(), at.getEndAt().toEpochMilli(),
                at.getCurrentIndex(), at.getAnswers(), at.getFlags()
        );
    }

    @Transactional
    public void deleteActiveTest(Long userId) {
        activeTestRepository.deleteByUserId(userId);
    }
}
