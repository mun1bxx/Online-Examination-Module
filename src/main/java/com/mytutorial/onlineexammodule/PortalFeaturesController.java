package com.mytutorial.onlineexammodule;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;
import java.util.stream.Collectors;

@Controller
public class PortalFeaturesController {

    @Autowired private UserRepository userRepository;
    @Autowired private ExamRepository examRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private ExamAttemptRepository examAttemptRepository;
    @Autowired private ExamApplicationRepository examApplicationRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private SavedExamRepository savedExamRepository;
    @Autowired private ExamFeedbackRepository examFeedbackRepository;
    @Autowired private AsyncAuditService asyncAuditService;

    private User getCurrentUser(HttpSession session) {
        User u = (User) session.getAttribute("loggedInUser");
        if (u == null) return null;
        return userRepository.findById(u.getId()).orElse(u);
    }

    private Admin getAdmin(HttpSession session) {
        return (Admin) session.getAttribute("loggedInAdmin");
    }

    // ---- 1. PUBLIC CREDENTIAL VERIFICATION PORTAL ----
    @GetMapping("/verify")
    public String verifyCredential(@RequestParam(required = false) String code, Model model) {
        if (code != null && !code.isBlank()) {
            String trimmed = code.trim().toUpperCase();
            Optional<ExamAttempt> found = examAttemptRepository.findByVerificationCodeIgnoreCase(trimmed);
            if (found.isEmpty() && trimmed.startsWith("NXA-")) {
                try {
                    long parsedId = Long.parseLong(trimmed.substring(4));
                    found = examAttemptRepository.findById(parsedId);
                } catch (NumberFormatException ignored) {}
            }
            model.addAttribute("searchedCode", trimmed);
            model.addAttribute("verifiedAttempt", found.orElse(null));
        }
        return "verify";
    }

    // ---- 2. DIGITAL CERTIFICATES WALLET & PRINTABLE CERTIFICATE ----
    @GetMapping("/certificates")
    public String viewCertificates(HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        List<ExamAttempt> earned = examAttemptRepository.findByUserIdOrderByAttemptTimeDesc(user.getId()).stream()
                .filter(a -> Boolean.TRUE.equals(a.getPassed()) && a.getPercentage() >= 50.0)
                .toList();

        model.addAttribute("user", user);
        model.addAttribute("certificates", earned);
        model.addAttribute("unreadCount", notificationRepository.countByUserIdAndIsReadFalse(user.getId()));
        return "certificates";
    }

    @GetMapping("/exam/certificate/{attemptId}")
    public String viewCertificate(@PathVariable Long attemptId, HttpSession session, Model model) {
        User user = getCurrentUser(session);
        Admin admin = getAdmin(session);
        if (user == null && admin == null) return "redirect:/login/student";

        ExamAttempt attempt = examAttemptRepository.findById(attemptId).orElse(null);
        if (attempt == null) return "redirect:/certificates";
        if (admin == null && !Objects.equals(attempt.getUser().getId(), user.getId())) {
            return "redirect:/certificates";
        }
        if (!Boolean.TRUE.equals(attempt.getPassed())) {
            return "redirect:/exam/review/" + attemptId;
        }

        model.addAttribute("attempt", attempt);
        model.addAttribute("user", attempt.getUser());
        return "certificate-print";
    }

    // ---- 3. INTERACTIVE 3D FLASHCARDS & STUDY HUB ----
    @GetMapping("/study-hub")
    public String showStudyHub(@RequestParam(required = false) String topic, HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        List<Question> allQuestions = questionRepository.findAll();
        Set<String> topics = allQuestions.stream()
                .map(Question::getTopic)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(TreeSet::new));

        List<Question> cards = (topic != null && !topic.isBlank() && !"ALL".equalsIgnoreCase(topic))
                ? allQuestions.stream().filter(q -> topic.equalsIgnoreCase(q.getTopic())).toList()
                : allQuestions;

        model.addAttribute("user", user);
        model.addAttribute("topics", topics);
        model.addAttribute("selectedTopic", topic != null ? topic : "ALL");
        model.addAttribute("flashcards", cards);
        model.addAttribute("unreadCount", notificationRepository.countByUserIdAndIsReadFalse(user.getId()));
        return "study-hub";
    }

    // ---- 4. IN-APP NOTIFICATIONS CENTER ----
    @GetMapping("/notifications")
    public String viewNotifications(HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        List<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        model.addAttribute("user", user);
        model.addAttribute("notifications", notifications);
        model.addAttribute("unreadCount", notificationRepository.countByUserIdAndIsReadFalse(user.getId()));
        return "notifications";
    }

    @PostMapping("/notifications/read-all")
    public String markAllRead(HttpSession session, RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        }
        redirectAttributes.addFlashAttribute("success", "All notifications marked as read.");
        return "redirect:/notifications";
    }

    // ---- 5. BOOKMARKS / SAVED EXAMS ----
    @GetMapping("/bookmarks")
    public String viewBookmarks(HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        model.addAttribute("user", user);
        model.addAttribute("savedExams", savedExamRepository.findByUserIdOrderBySavedAtDesc(user.getId()));
        model.addAttribute("unreadCount", notificationRepository.countByUserIdAndIsReadFalse(user.getId()));
        return "bookmarks";
    }

    @PostMapping("/bookmarks/toggle/{examId}")
    public String toggleBookmark(@PathVariable Long examId,
                                 @RequestHeader(value = "Referer", required = false) String referer,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        Optional<SavedExam> existing = savedExamRepository.findByUserIdAndExamId(user.getId(), examId);
        if (existing.isPresent()) {
            savedExamRepository.delete(existing.get());
            redirectAttributes.addFlashAttribute("success", "Assessment removed from bookmarks.");
        } else {
            Exam exam = examRepository.findById(examId).orElse(null);
            if (exam != null) {
                savedExamRepository.save(new SavedExam(user, exam));
                redirectAttributes.addFlashAttribute("success", "Assessment saved to your bookmarks.");
            }
        }
        return "redirect:" + (referer != null && !referer.isBlank() ? referer : "/exams");
    }

    // ---- 6. EXAM FEEDBACK & RATINGS ----
    @PostMapping("/exam/{examId}/feedback")
    public String submitFeedback(@PathVariable Long examId,
                                 @RequestParam int rating,
                                 @RequestParam(required = false) String comment,
                                 @RequestParam(required = false) Long attemptId,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User user = getCurrentUser(session);
        if (user == null) return "redirect:/login/student";

        Exam exam = examRepository.findById(examId).orElse(null);
        if (exam != null) {
            ExamFeedback fb = new ExamFeedback();
            fb.setUser(user);
            fb.setExam(exam);
            fb.setRating(Math.max(1, Math.min(5, rating)));
            fb.setComment(comment);
            examFeedbackRepository.save(fb);
            asyncAuditService.logEventAsync(user.getUsername(), "STUDENT", "FEEDBACK",
                    "Rated '" + exam.getTitle() + "' " + rating + "/5 stars.");
            redirectAttributes.addFlashAttribute("success", "Thank you for rating this assessment!");
        }
        if (attemptId != null) return "redirect:/exam/review/" + attemptId;
        return "redirect:/dashboard";
    }

    // ---- 7. ADMIN CANDIDATE DIRECTORY ----
    @GetMapping("/admin/students")
    public String viewCandidateDirectory(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        List<User> users = userRepository.findAll();
        List<Map<String, Object>> directory = new ArrayList<>();
        for (User u : users) {
            List<ExamAttempt> atts = examAttemptRepository.findByUserId(u.getId());
            double avg = atts.isEmpty() ? 0.0 :
                    Math.round(atts.stream().mapToDouble(ExamAttempt::getPercentage).average().orElse(0.0) * 10.0) / 10.0;
            long passed = atts.stream().filter(a -> Boolean.TRUE.equals(a.getPassed())).count();
            long apps = examApplicationRepository.findByUserId(u.getId()).size();
            Map<String, Object> row = new HashMap<>();
            row.put("user", u);
            row.put("attempts", atts.size());
            row.put("passed", passed);
            row.put("avgScore", avg);
            row.put("applications", apps);
            directory.add(row);
        }

        model.addAttribute("admin", admin);
        model.addAttribute("directory", directory);
        model.addAttribute("totalCandidates", users.size());
        return "admin-students";
    }

    // ---- 8. ADMIN FEEDBACK INSIGHTS ----
    @GetMapping("/admin/feedback")
    public String viewAdminFeedback(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        List<ExamFeedback> feedbackList = examFeedbackRepository.findAllByOrderByCreatedAtDesc();
        double avgRating = feedbackList.isEmpty() ? 0.0 :
                Math.round(feedbackList.stream().mapToInt(ExamFeedback::getRating).average().orElse(0.0) * 10.0) / 10.0;

        model.addAttribute("admin", admin);
        model.addAttribute("feedbackList", feedbackList);
        model.addAttribute("avgRating", avgRating);
        model.addAttribute("totalFeedback", feedbackList.size());
        return "admin-feedback";
    }
}
