package com.mytutorial.onlineexammodule;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;
import java.util.stream.Collectors;

@Controller
public class ExamTakingController {

    @Autowired private ExamRepository examRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private ExamAttemptRepository examAttemptRepository;
    @Autowired private ExamApplicationRepository examApplicationRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private SavedExamRepository savedExamRepository;
    @Autowired private GradingStrategy gradingStrategy;
    @Autowired @Qualifier("negativeMarkingStrategy") private NegativeMarkingGradingStrategy negativeMarkingStrategy;
    @Autowired private AsyncAuditService asyncAuditService;

    private User getCurrentUser(HttpSession session) {
        User sessionUser = (User) session.getAttribute("loggedInUser");
        if (sessionUser == null) return null;
        return userRepository.findById(sessionUser.getId()).orElse(sessionUser);
    }

    @GetMapping("/dashboard")
    public String showStudentDashboard(HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        List<ExamAttempt> attempts = examAttemptRepository.findByUserIdOrderByAttemptTimeDesc(user.getId());
        List<ExamApplication> applications = examApplicationRepository.findByUserId(user.getId());
        List<Exam> activeExams = examRepository.findByActive(true);

        long passedCount = attempts.stream().filter(a -> Boolean.TRUE.equals(a.getPassed())).count();
        double avgScore = attempts.isEmpty() ? 0.0 :
                Math.round(attempts.stream().mapToDouble(ExamAttempt::getPercentage).average().orElse(0.0) * 10.0) / 10.0;
        double bestScore = attempts.isEmpty() ? 0.0 :
                Math.round(attempts.stream().mapToDouble(ExamAttempt::getPercentage).max().orElse(0.0) * 10.0) / 10.0;

        Set<Long> appliedExamIds = applications.stream()
                .filter(app -> app.getExam() != null)
                .map(app -> app.getExam().getId())
                .collect(Collectors.toSet());

        model.addAttribute("user", user);
        model.addAttribute("universityExams", activeExams.stream().filter(e -> "UNIVERSITY_EXAM".equalsIgnoreCase(e.getExamType())).toList());
        model.addAttribute("entryTests", activeExams.stream().filter(e -> "ENTRY_TEST".equalsIgnoreCase(e.getExamType())).toList());
        model.addAttribute("certExams", activeExams.stream().filter(e -> "CERTIFICATION".equalsIgnoreCase(e.getExamType())).toList());
        model.addAttribute("practiceExams", activeExams.stream().filter(e -> "PRACTICE_MOCK".equalsIgnoreCase(e.getExamType())).toList());
        model.addAttribute("appliedExamIds", appliedExamIds);
        model.addAttribute("applications", applications);
        model.addAttribute("attempts", attempts);
        model.addAttribute("totalCompleted", attempts.size());
        model.addAttribute("passedCount", passedCount);
        model.addAttribute("avgScore", avgScore);
        model.addAttribute("bestScore", bestScore);
        model.addAttribute("passRate", attempts.isEmpty() ? 0 : Math.round((passedCount * 100.0) / attempts.size()));
        model.addAttribute("announcements", announcementRepository.findTop5ByOrderByCreatedAtDesc());
        model.addAttribute("unreadCount", notificationRepository.countByUserIdAndIsReadFalse(user.getId()));
        model.addAttribute("savedCount", savedExamRepository.findByUserIdOrderBySavedAtDesc(user.getId()).size());
        model.addAttribute("certCount", attempts.stream().filter(a -> Boolean.TRUE.equals(a.getPassed())).count());
        return "dashboard";
    }

    @GetMapping("/exams")
    public String listExams(@RequestParam(required = false) String type,
                            HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        List<Exam> exams = (type != null && !type.isBlank() && !"ALL".equalsIgnoreCase(type))
                ? examRepository.findByExamTypeAndActive(type.toUpperCase(), true)
                : examRepository.findByActive(true);

        Set<Long> bookmarkedIds = savedExamRepository.findByUserIdOrderBySavedAtDesc(user.getId()).stream()
                .filter(s -> s.getExam() != null)
                .map(s -> s.getExam().getId())
                .collect(Collectors.toSet());

        model.addAttribute("user", user);
        model.addAttribute("exams", exams);
        model.addAttribute("bookmarkedExamIds", bookmarkedIds);
        model.addAttribute("selectedType", type != null ? type.toUpperCase() : "ALL");
        return "exam-list";
    }

    @GetMapping("/entry-tests")
    public String showEntryTests(HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        List<Exam> entryTests = examRepository.findByExamTypeAndActive("ENTRY_TEST", true);
        List<ExamApplication> applications = examApplicationRepository.findByUserId(user.getId());

        Map<Long, ExamApplication> applicationByExamId = new HashMap<>();
        for (ExamApplication app : applications) {
            if (app.getExam() != null) {
                applicationByExamId.put(app.getExam().getId(), app);
            }
        }

        model.addAttribute("user", user);
        model.addAttribute("entryTests", entryTests);
        model.addAttribute("applications", applications);
        model.addAttribute("appliedExamIds", applicationByExamId.keySet());
        model.addAttribute("applicationByExamId", applicationByExamId);
        return "entry-tests";
    }

    @PostMapping("/entry-tests/apply/{examId}")
    public String applyForExam(@PathVariable Long examId, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        if (!examApplicationRepository.existsByUserIdAndExamId(user.getId(), examId)) {
            Exam exam = examRepository.findById(examId).orElse(null);
            if (exam != null) {
                ExamApplication app = new ExamApplication();
                app.setUser(user);
                app.setExam(exam);
                app.setStatus("APPLIED");
                examApplicationRepository.save(app);
                app.setAdmitCardCode("ADM-" + String.format("%05d", app.getId()));
                examApplicationRepository.save(app);
                asyncAuditService.logEventAsync(user.getUsername(), "STUDENT", "APPLICATION",
                        "Applied for entry test: " + exam.getTitle());
                redirectAttributes.addFlashAttribute("success", "Application submitted for '" + exam.getTitle() + "'. Your Admit Card is ready!");
            }
        } else {
            redirectAttributes.addFlashAttribute("success", "You have already applied for this entry test.");
        }
        return "redirect:/entry-tests";
    }

    @GetMapping("/entry-tests/admit-card/{applicationId}")
    public String viewAdmitCard(@PathVariable Long applicationId, HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        ExamApplication app = examApplicationRepository.findById(applicationId).orElse(null);
        if (app == null || app.getUser() == null || !Objects.equals(app.getUser().getId(), user.getId())) {
            return "redirect:/entry-tests";
        }
        model.addAttribute("application", app);
        model.addAttribute("user", user);
        return "admit-card";
    }

    // Take Examination Interface (Proctored Split-Screen Engine)
    @GetMapping("/exam/{id}")
    public String takeExam(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        Exam exam = examRepository.findById(id).orElse(null);
        if (exam == null || !exam.isActive()) {
            redirectAttributes.addFlashAttribute("error", "This examination is unavailable or currently paused.");
            return "redirect:/dashboard";
        }

        long priorAttempts = examAttemptRepository.countByUserIdAndExamId(user.getId(), id);
        if (priorAttempts >= exam.getMaxAttempts()) {
            redirectAttributes.addFlashAttribute("error", "Maximum attempts (" + exam.getMaxAttempts() + ") reached for '" + exam.getTitle() + "'.");
            return "redirect:/dashboard";
        }

        List<Question> questions = new ArrayList<>(questionRepository.findByExamId(id));
        if (questions.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "This examination is currently locked because faculty have not added questions yet.");
            return "redirect:/dashboard";
        }

        if (Boolean.TRUE.equals(exam.getShuffleQuestions())) {
            Collections.shuffle(questions);
        }

        model.addAttribute("user", user);
        model.addAttribute("exam", exam);
        model.addAttribute("questions", questions);
        model.addAttribute("attemptNumber", priorAttempts + 1);
        return "take-exam";
    }

    // Submit Exam & Auto-Grade using Strategy Pattern + Async Audit Logger
    @PostMapping("/exam/{id}/submit")
    public String submitExam(@PathVariable Long id,
                             @RequestParam Map<String, String> allParams,
                             HttpSession session) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        Exam exam = examRepository.findById(id).orElse(null);
        if (exam == null) return "redirect:/dashboard";

        List<Question> questions = questionRepository.findByExamId(id);
        int correct = 0;
        int wrong = 0;
        int total = questions.size();
        StringBuilder answersEncoded = new StringBuilder();

        for (Question q : questions) {
            String candidateAnswer = allParams.get("question_" + q.getId());
            if (candidateAnswer != null && !candidateAnswer.isBlank()) {
                String cleanAns = candidateAnswer.trim().toUpperCase();
                answersEncoded.append(q.getId()).append("=").append(cleanAns).append(";");
                if (cleanAns.equalsIgnoreCase(q.getCorrectAnswer().trim())) {
                    correct++;
                } else {
                    wrong++;
                }
            }
        }

        int tabSwitches = parseIntSafe(allParams.get("tabSwitchCount"), 0);
        int timeTakenSeconds = parseIntSafe(allParams.get("timeTakenSeconds"), 0);

        double percentage;
        if (Boolean.TRUE.equals(exam.getNegativeMarking())) {
            percentage = negativeMarkingStrategy.calculateNegativeMarkedPercentage(correct, wrong, total);
        } else {
            percentage = gradingStrategy.calculatePercentage(correct, total);
        }

        boolean passed = percentage >= exam.getPassingPercentage();
        String grade = computeGrade(percentage);
        String status = (Boolean.TRUE.equals(exam.getProctoringEnabled()) && tabSwitches >= 3) ? "FLAGGED" : "COMPLETED";

        ExamAttempt attempt = new ExamAttempt();
        attempt.setUser(user);
        attempt.setExam(exam);
        attempt.setScore(correct);
        attempt.setTotalQuestions(total);
        attempt.setPercentage(percentage);
        attempt.setPassed(passed);
        attempt.setGrade(grade);
        attempt.setTimeTakenSeconds(timeTakenSeconds);
        attempt.setTabSwitchCount(tabSwitches);
        attempt.setStatus(status);
        attempt.setAnswersData(answersEncoded.toString());
        examAttemptRepository.save(attempt);

        attempt.setVerificationCode("NXA-" + String.format("%06d", attempt.getId()));
        examAttemptRepository.save(attempt);

        asyncAuditService.logExamSubmissionAsync(user.getUsername(), exam.getTitle(), correct);
        if (passed) {
            notificationRepository.save(new Notification(user,
                    "Certificate Unlocked!",
                    "You passed '" + exam.getTitle() + "' with " + percentage + "% (Grade " + grade + "). Your digital certificate is ready.",
                    "CERT", "/exam/certificate/" + attempt.getId()));
        } else {
            notificationRepository.save(new Notification(user,
                    "Assessment Graded",
                    "Your submission for '" + exam.getTitle() + "' scored " + percentage + "%. Review explanations to master every topic.",
                    "INFO", "/exam/review/" + attempt.getId()));
        }
        if ("FLAGGED".equals(status)) {
            asyncAuditService.logEventAsync(user.getUsername(), "SYSTEM", "PROCTOR_FLAG",
                    "Flagged attempt #" + attempt.getId() + " (" + tabSwitches + " tab switches) on '" + exam.getTitle() + "'.");
            notificationRepository.save(new Notification(user,
                    "Proctoring Alert",
                    "Attempt #" + attempt.getId() + " on '" + exam.getTitle() + "' was flagged due to " + tabSwitches + " tab switches.",
                    "WARNING", "/exam/review/" + attempt.getId()));
        }

        return "redirect:/exam/review/" + attempt.getId();
    }

    // Full Post-Exam Result, Analytics & Question-by-Question Review
    @GetMapping("/exam/review/{attemptId}")
    public String viewExamReview(@PathVariable Long attemptId, HttpSession session, Model model) {
        User user = getCurrentUser(session);
        Admin admin = (Admin) session.getAttribute("loggedInAdmin");
        if (user == null && admin == null) return "redirect:/login/student";

        ExamAttempt attempt = examAttemptRepository.findById(attemptId).orElse(null);
        if (attempt == null) return "redirect:/dashboard";
        if (admin == null && !Objects.equals(attempt.getUser().getId(), user.getId())) {
            return "redirect:/dashboard";
        }

        List<Question> questions = attempt.getExam() != null ? questionRepository.findByExamId(attempt.getExam().getId()) : List.of();
        Map<Long, String> userAnswers = parseAnswers(attempt.getAnswersData());

        Map<String, int[]> topicStats = new LinkedHashMap<>();
        int answeredCount = 0;
        for (Question q : questions) {
            String topic = q.getTopic();
            topicStats.putIfAbsent(topic, new int[]{0, 0}); // [correct, total]
            topicStats.get(topic)[1]++;
            String picked = userAnswers.get(q.getId());
            if (picked != null && !picked.isBlank()) {
                answeredCount++;
                if (picked.equalsIgnoreCase(q.getCorrectAnswer().trim())) {
                    topicStats.get(topic)[0]++;
                }
            }
        }

        List<String> topicLabels = new ArrayList<>();
        List<Integer> topicPcts = new ArrayList<>();
        for (Map.Entry<String, int[]> entry : topicStats.entrySet()) {
            topicLabels.add(entry.getKey());
            int[] st = entry.getValue();
            topicPcts.add(st[1] > 0 ? Math.round((st[0] * 100.0f) / st[1]) : 0);
        }

        model.addAttribute("user", user);
        model.addAttribute("isAdminView", admin != null);
        model.addAttribute("attempt", attempt);
        model.addAttribute("exam", attempt.getExam());
        model.addAttribute("questions", questions);
        model.addAttribute("userAnswers", userAnswers);
        model.addAttribute("answeredCount", answeredCount);
        model.addAttribute("wrongCount", Math.max(0, answeredCount - attempt.getScore()));
        model.addAttribute("unansweredCount", Math.max(0, questions.size() - answeredCount));
        model.addAttribute("topicLabels", topicLabels);
        model.addAttribute("topicPcts", topicPcts);
        return "exam-result";
    }

    // Candidate Historical Transcripts & Performance Trend
    @GetMapping("/history")
    public String showCandidateHistory(HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        List<ExamAttempt> attempts = examAttemptRepository.findByUserIdOrderByAttemptTimeDesc(user.getId());
        List<ExamAttempt> chrono = new ArrayList<>(attempts);
        Collections.reverse(chrono);

        List<String> trendLabels = chrono.stream()
                .map(a -> a.getExam() != null ? (a.getExam().getTitle().length() > 14 ? a.getExam().getTitle().substring(0, 14) + "…" : a.getExam().getTitle()) : "Exam")
                .toList();
        List<Double> trendScores = chrono.stream().map(ExamAttempt::getPercentage).toList();

        model.addAttribute("attempts", attempts);
        model.addAttribute("user", user);
        model.addAttribute("trendLabels", trendLabels);
        model.addAttribute("trendScores", trendScores);
        return "history";
    }

    // Printable Official Transcript Report
    @GetMapping("/exam/transcript/{attemptId}")
    public String viewTranscript(@PathVariable Long attemptId, HttpSession session, Model model) {
        User user = getCurrentUser(session);
        Admin admin = (Admin) session.getAttribute("loggedInAdmin");
        if (user == null && admin == null) return "redirect:/login/student";

        ExamAttempt attempt = examAttemptRepository.findById(attemptId).orElse(null);
        if (attempt == null) return "redirect:/dashboard";
        if (admin == null && !Objects.equals(attempt.getUser().getId(), user.getId())) {
            return "redirect:/dashboard";
        }

        model.addAttribute("attempt", attempt);
        model.addAttribute("user", attempt.getUser());
        return "transcript-print";
    }

    // Global Leaderboard & Rankings
    @GetMapping("/leaderboard")
    public String viewLeaderboard(HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        List<ExamAttempt> allAttempts = examAttemptRepository.findAll();
        Map<Long, List<ExamAttempt>> byUser = allAttempts.stream()
                .filter(a -> a.getUser() != null)
                .collect(Collectors.groupingBy(a -> a.getUser().getId()));

        List<Map<String, Object>> rankings = new ArrayList<>();
        for (Map.Entry<Long, List<ExamAttempt>> e : byUser.entrySet()) {
            User candidate = e.getValue().get(0).getUser();
            List<ExamAttempt> list = e.getValue();
            double avg = Math.round(list.stream().mapToDouble(ExamAttempt::getPercentage).average().orElse(0.0) * 10.0) / 10.0;
            double best = Math.round(list.stream().mapToDouble(ExamAttempt::getPercentage).max().orElse(0.0) * 10.0) / 10.0;
            long passed = list.stream().filter(a -> Boolean.TRUE.equals(a.getPassed())).count();
            Map<String, Object> row = new HashMap<>();
            row.put("user", candidate);
            row.put("attempts", list.size());
            row.put("passed", passed);
            row.put("avgScore", avg);
            row.put("bestScore", best);
            row.put("isMe", Objects.equals(candidate.getId(), user.getId()));
            rankings.add(row);
        }
        rankings.sort((a, b) -> Double.compare((Double) b.get("avgScore"), (Double) a.get("avgScore")));

        model.addAttribute("user", user);
        model.addAttribute("rankings", rankings);
        model.addAttribute("topAttempts", examAttemptRepository.findAll().stream()
                .sorted((a, b) -> Double.compare(b.getPercentage(), a.getPercentage()))
                .limit(10).toList());
        return "leaderboard";
    }

    // Student Profile & Account Settings
    @GetMapping("/profile")
    public String viewProfile(HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        model.addAttribute("user", user);
        model.addAttribute("attemptsCount", examAttemptRepository.findByUserId(user.getId()).size());
        model.addAttribute("applicationsCount", examApplicationRepository.findByUserId(user.getId()).size());
        return "profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestParam(required = false) String fullName,
                                @RequestParam(required = false) String email,
                                @RequestParam(required = false) String department,
                                @RequestParam(required = false) String registrationNumber,
                                @RequestParam(required = false) String phone,
                                @RequestParam(required = false) String targetUniversity,
                                @RequestParam(required = false) String bio,
                                @RequestParam(required = false) String newPassword,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        user.setFullName(fullName);
        if (email != null && !email.isBlank()) user.setEmail(email);
        user.setDepartment(department);
        user.setRegistrationNumber(registrationNumber);
        user.setPhone(phone);
        user.setTargetUniversity(targetUniversity);
        user.setBio(bio);
        if (newPassword != null && !newPassword.isBlank()) {
            user.setPassword(newPassword);
        }
        userRepository.save(user);
        session.setAttribute("loggedInUser", user);

        redirectAttributes.addFlashAttribute("success", "Your candidate profile has been updated.");
        return "redirect:/profile";
    }

    private Map<Long, String> parseAnswers(String encoded) {
        Map<Long, String> map = new HashMap<>();
        if (encoded == null || encoded.isBlank()) return map;
        for (String pair : encoded.split(";")) {
            if (pair.contains("=")) {
                String[] kv = pair.split("=", 2);
                try {
                    map.put(Long.parseLong(kv[0].trim()), kv[1].trim().toUpperCase());
                } catch (NumberFormatException ignored) {}
            }
        }
        return map;
    }

    private int parseIntSafe(String val, int fallback) {
        if (val == null || val.isBlank()) return fallback;
        try { return Integer.parseInt(val.trim()); } catch (NumberFormatException e) { return fallback; }
    }

    private String computeGrade(double pct) {
        if (pct >= 90) return "A+";
        if (pct >= 80) return "A";
        if (pct >= 70) return "B+";
        if (pct >= 60) return "B";
        if (pct >= 50) return "C";
        return "F";
    }
}
