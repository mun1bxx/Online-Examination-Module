package com.mytutorial.onlineexammodule;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class ExamTakingController {

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamAttemptRepository examAttemptRepository;

    @Autowired
    private ExamApplicationRepository examApplicationRepository;

    @Autowired
    private GradingStrategy gradingStrategy; // Strategy Pattern Injection

    @Autowired
    private AsyncAuditService asyncAuditService; // Threading Injection (@Async)

    // Student Dashboard Overview
    @GetMapping("/dashboard")
    public String showStudentDashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null) return "redirect:/login/student";

        model.addAttribute("user", user);
        model.addAttribute("universityExams", examRepository.findByExamTypeAndActive("UNIVERSITY_EXAM", true));
        model.addAttribute("entryTests", examRepository.findByExamTypeAndActive("ENTRY_TEST", true));
        model.addAttribute("applications", examApplicationRepository.findByUserId(user.getId()));
        model.addAttribute("attempts", examAttemptRepository.findByUserId(user.getId()));
        return "dashboard";
    }

    // Available Regular Exams Catalog
    @GetMapping("/exams")
    public String listExams(HttpSession session, Model model) {
        if (session.getAttribute("loggedInUser") == null) return "redirect:/login/student";

        model.addAttribute("exams", examRepository.findByExamTypeAndActive("UNIVERSITY_EXAM", true));
        return "exam-list";
    }

    // University Entry Tests Hub & Admissions
    @GetMapping("/entry-tests")
    public String showEntryTests(HttpSession session, Model model) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null) return "redirect:/login/student";

        List<Exam> entryTests = examRepository.findByExamTypeAndActive("ENTRY_TEST", true);
        List<ExamApplication> applications = examApplicationRepository.findByUserId(user.getId());

        Set<Long> appliedExamIds = applications.stream()
                .map(app -> app.getExam().getId())
                .collect(Collectors.toSet());

        model.addAttribute("user", user);
        model.addAttribute("entryTests", entryTests);
        model.addAttribute("appliedExamIds", appliedExamIds);
        return "entry-tests";
    }

    // Apply for a University Entry Test
    @PostMapping("/entry-tests/apply/{examId}")
    public String applyForExam(@PathVariable Long examId, HttpSession session) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null) return "redirect:/login/student";

        if (!examApplicationRepository.existsByUserIdAndExamId(user.getId(), examId)) {
            Exam exam = examRepository.findById(examId).orElse(null);
            if (exam != null) {
                ExamApplication app = new ExamApplication();
                app.setUser(user);
                app.setExam(exam);
                examApplicationRepository.save(app);
            }
        }
        return "redirect:/entry-tests";
    }

    // Take Examination Interface
    @GetMapping("/exam/{id}")
    public String takeExam(@PathVariable Long id, HttpSession session, Model model) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null) return "redirect:/login/student";

        Exam exam = examRepository.findById(id).orElse(null);
        if (exam == null) return "redirect:/dashboard";

        List<Question> questions = questionRepository.findByExamId(id);
        if (questions.isEmpty()) {
            model.addAttribute("error", "This examination is currently locked because faculty have not added questions yet.");
            model.addAttribute("user", user);
            model.addAttribute("universityExams", examRepository.findByExamTypeAndActive("UNIVERSITY_EXAM", true));
            model.addAttribute("entryTests", examRepository.findByExamTypeAndActive("ENTRY_TEST", true));
            model.addAttribute("attempts", examAttemptRepository.findByUserId(user.getId()));
            return "dashboard";
        }

        model.addAttribute("exam", exam);
        model.addAttribute("questions", questions);
        return "take-exam";
    }

    // Submit Exam & Auto-Grade using Strategy Pattern + Background Threading
    @PostMapping("/exam/{id}/submit")
    public String submitExam(@PathVariable Long id,
                             @RequestParam Map<String, String> allParams,
                             HttpSession session,
                             Model model) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null) return "redirect:/login/student";

        Exam exam = examRepository.findById(id).orElse(null);
        List<Question> questions = questionRepository.findByExamId(id);

        int score = 0;
        int total = questions.size();

        for (Question q : questions) {
            String candidateAnswer = allParams.get("question_" + q.getId());
            if (candidateAnswer != null && candidateAnswer.trim().equalsIgnoreCase(q.getCorrectAnswer().trim())) {
                score++;
            }
        }

        // Strategy Pattern execution for percentage calculation
        double percentage = gradingStrategy.calculatePercentage(score, total);

        ExamAttempt attempt = new ExamAttempt();
        attempt.setUser(user);
        attempt.setExam(exam);
        attempt.setScore(score);
        attempt.setTotalQuestions(total);
        attempt.setPercentage(percentage);
        examAttemptRepository.save(attempt);

        // Background Threading execution (@Async audit logger)
        asyncAuditService.logExamSubmissionAsync(user.getUsername(), exam.getTitle(), score);

        model.addAttribute("exam", exam);
        model.addAttribute("score", score);
        model.addAttribute("total", total);
        model.addAttribute("percentage", (int) percentage);
        return "exam-result";
    }

    // Candidate Historical Transcripts
    @GetMapping("/history")
    public String showCandidateHistory(HttpSession session, Model model) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null) return "redirect:/login/student";

        List<ExamAttempt> attempts = examAttemptRepository.findByUserId(user.getId());
        model.addAttribute("attempts", attempts);
        model.addAttribute("user", user);
        return "history";
    }

    // Printable Official Transcript Report
    @GetMapping("/exam/transcript/{attemptId}")
    public String viewTranscript(@PathVariable Long attemptId, HttpSession session, Model model) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null) return "redirect:/login/student";

        ExamAttempt attempt = examAttemptRepository.findById(attemptId).orElse(null);
        if (attempt == null || !attempt.getUser().getId().equals(user.getId())) {
            return "redirect:/dashboard";
        }

        model.addAttribute("attempt", attempt);
        model.addAttribute("user", user);
        return "transcript-print";
    }
}