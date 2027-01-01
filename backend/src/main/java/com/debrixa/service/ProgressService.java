package com.debrixa.service;

import com.debrixa.dto.AttemptDtos;
import com.debrixa.dto.ProgressDtos;
import com.debrixa.entity.*;
import com.debrixa.exception.NotFoundException;
import com.debrixa.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class ProgressService {

    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final UserQuestionProgressRepository progressRepository;
    private final ActiveTestRepository activeTestRepository;
    private final TestAttemptRepository attemptRepository;

    public ProgressService(
            UserRepository userRepository,
            QuestionRepository questionRepository,
            UserQuestionProgressRepository progressRepository,
            ActiveTestRepository activeTestRepository,
            TestAttemptRepository attemptRepository
    ) {
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.progressRepository = progressRepository;
        this.activeTestRepository = activeTestRepository;
        this.attemptRepository = attemptRepository;
    }

    @Transactional(readOnly = true)
    public ProgressDtos.UserProgressResponse getProgress(Long userId) {
        Map<String, Boolean> solved = new LinkedHashMap<>();
        List<String> bookmarks = new ArrayList<>();
        List<String> revisions = new ArrayList<>();
        Map<String, String> drafts = new LinkedHashMap<>();
        Map<String, String> notes = new LinkedHashMap<>();
        Map<String, Integer> attemptsByQ = new LinkedHashMap<>();

        for (UserQuestionProgress p : progressRepository.findAllByUserId(userId)) {
            String code = p.getQuestion().getCode();
            if (p.isSolved()) solved.put(code, true);
            if (p.isBookmarked()) bookmarks.add(code);
            if (p.isInRevision()) revisions.add(code);
            if (p.getDraftSql() != null && !p.getDraftSql().isEmpty()) drafts.put(code, p.getDraftSql());
            if (p.getPersonalNote() != null && !p.getPersonalNote().isEmpty()) notes.put(code, p.getPersonalNote());
            if (p.getAttemptCount() > 0) attemptsByQ.put(code, p.getAttemptCount());
        }
        return new ProgressDtos.UserProgressResponse(solved, bookmarks, revisions, drafts, notes, attemptsByQ);
    }

    @Transactional
    public void setBookmark(Long userId, String questionCode, boolean value) {
        UserQuestionProgress p = getOrCreate(userId, questionCode);
        p.setBookmarked(value);
        progressRepository.save(p);
    }

    @Transactional
    public void setRevision(Long userId, String questionCode, boolean value) {
        UserQuestionProgress p = getOrCreate(userId, questionCode);
        p.setInRevision(value);
        progressRepository.save(p);
    }

    @Transactional
    public void saveDraft(Long userId, String questionCode, String text) {
        UserQuestionProgress p = getOrCreate(userId, questionCode);
        p.setDraftSql(text != null ? text : "");
        progressRepository.save(p);
    }

    @Transactional
    public void saveNote(Long userId, String questionCode, String text) {
        UserQuestionProgress p = getOrCreate(userId, questionCode);
        p.setPersonalNote(text != null ? text : "");
        progressRepository.save(p);
    }

    @Transactional
    public UserQuestionProgress recordAttempt(Long userId, String questionCode, boolean passed) {
        UserQuestionProgress p = getOrCreate(userId, questionCode);
        p.setAttemptCount(p.getAttemptCount() + 1);
        if (passed && !p.isSolved()) {
            p.setSolved(true);
            p.setSolvedAt(Instant.now());
        }
        return progressRepository.save(p);
    }

    @Transactional
    public ProgressDtos.GuestMigrationResponse migrateGuestData(Long userId, ProgressDtos.GuestMigrationRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found."));

        int solvedMerged = 0, bookmarksMerged = 0, revisionsMerged = 0, draftsMerged = 0, notesMerged = 0, attemptsImported = 0;
        boolean activeTestImported = false, themeUpdated = false;

        if ("light".equals(req.theme()) || "dark".equals(req.theme())) {
            user.setThemePreference(req.theme());
            userRepository.save(user);
            themeUpdated = true;
        }

        Set<String> allCodes = new HashSet<>();
        if (req.solved() != null) allCodes.addAll(req.solved().keySet());
        if (req.bookmarks() != null) allCodes.addAll(req.bookmarks());
        if (req.revisions() != null) allCodes.addAll(req.revisions());
        if (req.drafts() != null) allCodes.addAll(req.drafts().keySet());
        if (req.notes() != null) allCodes.addAll(req.notes().keySet());
        if (req.attemptsByQ() != null) allCodes.addAll(req.attemptsByQ().keySet());

        Map<String, Question> questionsByCode = new HashMap<>();
        for (Question q : questionRepository.findAll()) {
            if (allCodes.contains(q.getCode())) questionsByCode.put(q.getCode(), q);
        }

        Set<String> bmSet = req.bookmarks() != null ? new HashSet<>(req.bookmarks()) : Set.of();
        Set<String> revSet = req.revisions() != null ? new HashSet<>(req.revisions()) : Set.of();

        for (String code : allCodes) {
            Question q = questionsByCode.get(code);
            if (q == null) continue; // safely ignore deleted/unknown guest custom IDs

            UserQuestionProgressId id = new UserQuestionProgressId(userId, q.getId());
            UserQuestionProgress p = progressRepository.findById(id).orElseGet(() -> {
                UserQuestionProgress np = new UserQuestionProgress();
                np.setId(id);
                np.setUser(user);
                np.setQuestion(q);
                return np;
            });

            boolean changed = false;
            if (req.solved() != null && Boolean.TRUE.equals(req.solved().get(code)) && !p.isSolved()) {
                p.setSolved(true);
                p.setSolvedAt(Instant.now());
                solvedMerged++;
                changed = true;
            }
            if (bmSet.contains(code) && !p.isBookmarked()) {
                p.setBookmarked(true);
                bookmarksMerged++;
                changed = true;
            }
            if (revSet.contains(code) && !p.isInRevision()) {
                p.setInRevision(true);
                revisionsMerged++;
                changed = true;
            }
            if (req.drafts() != null && req.drafts().get(code) != null && !req.drafts().get(code).isBlank()
                    && (p.getDraftSql() == null || p.getDraftSql().isBlank())) {
                p.setDraftSql(req.drafts().get(code));
                draftsMerged++;
                changed = true;
            }
            if (req.notes() != null && req.notes().get(code) != null && !req.notes().get(code).isBlank()
                    && (p.getPersonalNote() == null || p.getPersonalNote().isBlank())) {
                p.setPersonalNote(req.notes().get(code));
                notesMerged++;
                changed = true;
            }
            if (req.attemptsByQ() != null && req.attemptsByQ().get(code) != null) {
                int guestAttempts = Math.max(0, req.attemptsByQ().get(code));
                if (guestAttempts > p.getAttemptCount()) {
                    p.setAttemptCount(guestAttempts);
                    changed = true;
                }
            }
            if (changed) {
                progressRepository.save(p);
            }
        }

        // Import completed attempts idempotently (skip if attemptRef already exists)
        if (req.attempts() != null) {
            for (AttemptDtos.AttemptMigrationDto dto : req.attempts()) {
                if (dto == null || dto.id() == null || dto.id().isBlank()) continue;
                String scopedRef = dto.id().length() > 60 ? dto.id().substring(0, 60) : dto.id();
                if (attemptRepository.existsByAttemptRef(scopedRef)) continue;

                TestAttempt a = new TestAttempt();
                a.setAttemptRef(scopedRef);
                a.setUser(user);
                a.setTitle(dto.title() != null ? dto.title() : "SQL Test");
                a.setScore(dto.score());
                a.setTotalQuestions(dto.total());
                a.setPointsEarned(dto.pointsEarned() != null ? dto.pointsEarned() : dto.score());
                a.setTotalPoints(dto.totalPoints() != null ? dto.totalPoints() : dto.total());
                a.setPct(dto.pct());
                a.setTimeSec(dto.timeSec());
                a.setDurationMin(dto.durationMin());
                a.setAutoSubmitted(dto.autoSubmitted());
                a.setQuestionCodes(dto.qIds() != null ? dto.qIds() : List.of());
                a.setTopicStats(dto.topicStats() != null ? dto.topicStats() : Map.of());
                try {
                    a.setSubmittedAt(dto.date() != null ? Instant.parse(dto.date()) : Instant.now());
                } catch (Exception ex) {
                    a.setSubmittedAt(Instant.now());
                }

                if (dto.details() != null) {
                    for (AttemptDtos.AttemptDetailDto d : dto.details()) {
                        TestAttemptDetail td = new TestAttemptDetail();
                        td.setAttempt(a);
                        td.setQuestionCode(d.id() != null ? d.id() : "Q");
                        td.setTitle(d.title() != null ? d.title() : "");
                        td.setTopic(d.topic() != null ? d.topic() : "");
                        td.setDifficulty(d.difficulty() != null ? d.difficulty() : "Easy");
                        td.setPoints(d.points());
                        td.setEarned(d.earned());
                        td.setUserSql(d.userSql());
                        td.setSolutionSql(d.solutionSql() != null ? d.solutionSql() : "");
                        td.setPassed(d.ok());
                        td.setResultCode(d.code());
                        td.setReason(d.reason());
                        td.setExplanation(d.explanation());
                        a.getDetails().add(td);
                    }
                }
                attemptRepository.save(a);
                attemptsImported++;
            }
        }

        // Import active test only if user doesn't already have one on the server
        if (req.activeTest() != null && activeTestRepository.findByUserId(userId).isEmpty()) {
            ProgressDtos.ActiveTestDto g = req.activeTest();
            ActiveTest at = new ActiveTest();
            at.setUser(user);
            at.setAttemptRef(g.id() != null && !g.id().isBlank() ? g.id() : "att-" + System.currentTimeMillis());
            at.setTitle(g.title() != null ? g.title() : "SQL Test");
            at.setQuestionCodes(g.qIds() != null ? g.qIds() : List.of());
            at.setDurationSec(Math.max(60, g.durationSec()));
            at.setStartedAt(Instant.ofEpochMilli(g.startedAt() > 0 ? g.startedAt() : System.currentTimeMillis()));
            at.setEndAt(Instant.ofEpochMilli(g.endAt() > 0 ? g.endAt() : System.currentTimeMillis() + 900_000L));
            at.setCurrentIndex(Math.max(0, g.index()));
            at.setAnswers(g.answers() != null ? g.answers() : Map.of());
            at.setFlags(g.flags() != null ? g.flags() : List.of());
            activeTestRepository.save(at);
            activeTestImported = true;
        }

        return new ProgressDtos.GuestMigrationResponse(
                solvedMerged, bookmarksMerged, revisionsMerged, draftsMerged, notesMerged,
                attemptsImported, activeTestImported, themeUpdated, Instant.now()
        );
    }

    private UserQuestionProgress getOrCreate(Long userId, String questionCode) {
        Question q = questionRepository.findByCode(questionCode)
                .orElseThrow(() -> new NotFoundException("Question not found."));
        UserQuestionProgressId id = new UserQuestionProgressId(userId, q.getId());
        return progressRepository.findById(id).orElseGet(() -> {
            User user = userRepository.getReferenceById(userId);
            UserQuestionProgress p = new UserQuestionProgress();
            p.setId(id);
            p.setUser(user);
            p.setQuestion(q);
            return p;
        });
    }
}
