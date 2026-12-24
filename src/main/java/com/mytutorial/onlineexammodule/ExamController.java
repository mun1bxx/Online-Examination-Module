package com.mytutorial.onlineexammodule;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class ExamController {

    @Autowired private ExamRepository examRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private ExamAttemptRepository examAttemptRepository;
    @Autowired private ExamApplicationRepository examApplicationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private SupportTicketRepository supportTicketRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AsyncAuditService asyncAuditService;

    private Admin getAdmin(HttpSession session) {
        return (Admin) session.getAttribute("loggedInAdmin");
    }

    @GetMapping("/dashboard")
    public String showAdminDashboard(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        List<Exam> exams = examRepository.findAllByOrderByIdDesc();
        List<ExamAttempt> attempts = examAttemptRepository.findAllByOrderByAttemptTimeDesc();
        List<ExamApplication> applications = examApplicationRepository.findAll();

        long passedCount = attempts.stream().filter(a -> Boolean.TRUE.equals(a.getPassed())).count();
        long failedCount = attempts.size() - passedCount;
        long flaggedCount = attempts.stream().filter(a -> "FLAGGED".equalsIgnoreCase(a.getStatus()) || a.getTabSwitchCount() >= 3).count();
        double avgScore = attempts.isEmpty() ? 0.0 :
                Math.round(attempts.stream().mapToDouble(ExamAttempt::getPercentage).average().orElse(0.0) * 10.0) / 10.0;

        // Per-exam average score data for Chart.js
        List<String> chartExamLabels = new ArrayList<>();
        List<Double> chartExamAvgs = new ArrayList<>();
        for (Exam ex : exams.stream().limit(6).toList()) {
            List<ExamAttempt> exAtts = attempts.stream()
                    .filter(a -> a.getExam() != null && Objects.equals(a.getExam().getId(), ex.getId()))
                    .toList();
            String shortTitle = ex.getTitle().length() > 18 ? ex.getTitle().substring(0, 18) + "..." : ex.getTitle();
            chartExamLabels.add(shortTitle);
            double exAvg = exAtts.isEmpty() ? 0.0 :
                    Math.round(exAtts.stream().mapToDouble(ExamAttempt::getPercentage).average().orElse(0.0) * 10.0) / 10.0;
            chartExamAvgs.add(exAvg);
        }

        model.addAttribute("admin", admin);
        model.addAttribute("exams", exams);
        model.addAttribute("submissions", attempts.stream().limit(8).toList());
        model.addAttribute("totalExams", exams.size());
        model.addAttribute("activeExams", exams.stream().filter(Exam::isActive).count());
        model.addAttribute("totalQuestions", questionRepository.count());
        model.addAttribute("totalStudents", userRepository.count());
        model.addAttribute("totalSubmissions", attempts.size());
        model.addAttribute("totalApplications", applications.size());
        model.addAttribute("openTickets", supportTicketRepository.countByStatus("OPEN"));
        model.addAttribute("passedCount", passedCount);
        model.addAttribute("failedCount", failedCount);
        model.addAttribute("flaggedCount", flaggedCount);
        model.addAttribute("avgScore", avgScore);
        model.addAttribute("chartExamLabels", chartExamLabels);
        model.addAttribute("chartExamAvgs", chartExamAvgs);
        model.addAttribute("recentLogs", auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream().limit(6).toList());
        return "admin-dashboard";
    }

    @GetMapping("/manage-exams")
    public String manageExams(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        model.addAttribute("admin", admin);
        model.addAttribute("exams", examRepository.findAllByOrderByIdDesc());
        return "admin-manage-exams";
    }

    @GetMapping("/create-exam")
    public String showCreateExamPage(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        model.addAttribute("admin", admin);
        return "create-exam";
    }

    @PostMapping("/create-exam")
    public String createExam(@RequestParam String title,
                             @RequestParam String description,
                             @RequestParam int timeLimitMinutes,
                             @RequestParam String examType,
                             @RequestParam(required = false) String institutionName,
                             @RequestParam(required = false) String testDate,
                             @RequestParam(defaultValue = "Computer Science") String category,
                             @RequestParam(defaultValue = "MEDIUM") String difficulty,
                             @RequestParam(defaultValue = "50") int passingPercentage,
                             @RequestParam(defaultValue = "false") boolean negativeMarking,
                             @RequestParam(defaultValue = "true") boolean proctoringEnabled,
                             @RequestParam(defaultValue = "true") boolean shuffleQuestions,
                             @RequestParam(defaultValue = "5") int maxAttempts,
                             @RequestParam(required = false) String instructions,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        LocalDateTime parsedDate = (testDate != null && !testDate.isBlank()) ? LocalDateTime.parse(testDate) : null;
        Exam exam = ExamFactory.createExam(examType, title, description, timeLimitMinutes, institutionName, parsedDate,
                category, difficulty, passingPercentage, negativeMarking, proctoringEnabled, shuffleQuestions, maxAttempts, instructions);
        examRepository.save(exam);

        asyncAuditService.logEventAsync(admin.getUsername(), "ADMIN", "EXAM_CREATE",
                "Created " + exam.getExamType() + ": " + exam.getTitle());
        redirectAttributes.addFlashAttribute("success", "Assessment '" + title + "' created! Now add questions to unlock it for candidates.");
        return "redirect:/admin/exams/" + exam.getId() + "/questions";
    }

    @GetMapping("/exams/{id}/toggle")
    public String toggleExamActive(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        Exam exam = examRepository.findById(id).orElse(null);
        if (exam != null) {
            exam.setActive(!exam.isActive());
            examRepository.save(exam);
            asyncAuditService.logEventAsync(admin.getUsername(), "ADMIN", "EXAM_TOGGLE",
                    (exam.isActive() ? "Activated" : "Deactivated") + " exam: " + exam.getTitle());
            redirectAttributes.addFlashAttribute("success", "Exam status updated to " + (exam.isActive() ? "ACTIVE" : "PAUSED") + ".");
        }
        return "redirect:/admin/manage-exams";
    }

    @GetMapping("/exams/{id}/duplicate")
    public String duplicateExam(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        Exam orig = examRepository.findById(id).orElse(null);
        if (orig != null) {
            Exam copy = ExamFactory.createExam(
                    orig.getExamType(), orig.getTitle() + " (Copy)", orig.getDescription(),
                    orig.getTimeLimitMinutes(), orig.getInstitutionName(), orig.getTestDate(),
                    orig.getCategory(), orig.getDifficulty(), orig.getPassingPercentage(),
                    Boolean.TRUE.equals(orig.getNegativeMarking()), Boolean.TRUE.equals(orig.getProctoringEnabled()),
                    Boolean.TRUE.equals(orig.getShuffleQuestions()), orig.getMaxAttempts(), orig.getInstructions()
            );
            copy.setActive(false);
            examRepository.save(copy);

            for (Question q : questionRepository.findByExamId(orig.getId())) {
                Question qc = new Question();
                qc.setExam(copy);
                qc.setContent(q.getContent());
                qc.setOptionA(q.getOptionA());
                qc.setOptionB(q.getOptionB());
                qc.setOptionC(q.getOptionC());
                qc.setOptionD(q.getOptionD());
                qc.setCorrectAnswer(q.getCorrectAnswer());
                qc.setTopic(q.getTopic());
                qc.setDifficulty(q.getDifficulty());
                qc.setMarks(q.getMarks());
                qc.setExplanation(q.getExplanation());
                questionRepository.save(qc);
            }
            redirectAttributes.addFlashAttribute("success", "Duplicated exam '" + orig.getTitle() + "' as paused draft.");
        }
        return "redirect:/admin/manage-exams";
    }

    @GetMapping("/delete-exam/{id}")
    public String deleteExam(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        Exam exam = examRepository.findById(id).orElse(null);
        if (exam != null) {
            String title = exam.getTitle();
            // Detach attempts or handle gracefully
            List<ExamAttempt> linkedAttempts = examAttemptRepository.findByExamId(id);
            examAttemptRepository.deleteAll(linkedAttempts);
            List<ExamApplication> linkedApps = examApplicationRepository.findAll().stream()
                    .filter(a -> a.getExam() != null && Objects.equals(a.getExam().getId(), id)).toList();
            examApplicationRepository.deleteAll(linkedApps);
            examRepository.deleteById(id);
            asyncAuditService.logEventAsync(admin.getUsername(), "ADMIN", "EXAM_DELETE", "Deleted exam: " + title);
            redirectAttributes.addFlashAttribute("success", "Deleted exam '" + title + "'.");
        }
        return "redirect:/admin/manage-exams";
    }

    // Dedicated Question Bank Manager
    @GetMapping("/exams/{examId}/questions")
    public String manageQuestions(@PathVariable Long examId, HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        Exam exam = examRepository.findById(examId).orElse(null);
        if (exam == null) return "redirect:/admin/manage-exams";

        model.addAttribute("admin", admin);
        model.addAttribute("exam", exam);
        model.addAttribute("questions", questionRepository.findByExamId(examId));
        return "admin-questions";
    }

    @PostMapping("/add-question")
    public String addQuestion(@RequestParam Long examId,
                              @RequestParam String content,
                              @RequestParam String optionA,
                              @RequestParam String optionB,
                              @RequestParam String optionC,
                              @RequestParam String optionD,
                              @RequestParam String correctAnswer,
                              @RequestParam(defaultValue = "Core Concepts") String topic,
                              @RequestParam(defaultValue = "MEDIUM") String difficulty,
                              @RequestParam(defaultValue = "1") int marks,
                              @RequestParam(required = false) String explanation,
                              @RequestParam(required = false) String redirectTo,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        Exam exam = examRepository.findById(examId).orElse(null);
        if (exam != null) {
            Question q = new Question();
            q.setContent(content);
            q.setOptionA(optionA);
            q.setOptionB(optionB);
            q.setOptionC(optionC);
            q.setOptionD(optionD);
            q.setCorrectAnswer(correctAnswer.toUpperCase());
            q.setTopic(topic);
            q.setDifficulty(difficulty);
            q.setMarks(Math.max(1, marks));
            q.setExplanation(explanation);
            q.setExam(exam);
            questionRepository.save(q);
            redirectAttributes.addFlashAttribute("success", "Question added to '" + exam.getTitle() + "'.");
        }
        if ("questions".equals(redirectTo)) {
            return "redirect:/admin/exams/" + examId + "/questions";
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/exams/{examId}/questions/bulk")
    public String bulkImportQuestions(@PathVariable Long examId,
                                      @RequestParam String csvContent,
                                      HttpSession session,
                                      RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        Exam exam = examRepository.findById(examId).orElse(null);
        if (exam == null) return "redirect:/admin/manage-exams";

        int imported = 0;
        for (String line : csvContent.split("\\r?\\n")) {
            if (line.trim().isEmpty()) continue;
            String[] parts = line.split("\\|");
            if (parts.length >= 6) {
                Question q = new Question();
                q.setExam(exam);
                q.setContent(parts[0].trim());
                q.setOptionA(parts[1].trim());
                q.setOptionB(parts[2].trim());
                q.setOptionC(parts[3].trim());
                q.setOptionD(parts[4].trim());
                q.setCorrectAnswer(parts[5].trim().toUpperCase());
                q.setTopic(parts.length >= 7 && !parts[6].isBlank() ? parts[6].trim() : "General");
                q.setExplanation(parts.length >= 8 ? parts[7].trim() : "");
                q.setDifficulty("MEDIUM");
                q.setMarks(1);
                questionRepository.save(q);
                imported++;
            }
        }
        redirectAttributes.addFlashAttribute("success", "Bulk imported " + imported + " questions into '" + exam.getTitle() + "'.");
        return "redirect:/admin/exams/" + examId + "/questions";
    }

    @GetMapping("/exams/{examId}/questions/{qId}/delete")
    public String deleteQuestion(@PathVariable Long examId, @PathVariable Long qId,
                                 HttpSession session, RedirectAttributes redirectAttributes) {
        if (getAdmin(session) == null) return "redirect:/login/admin";
        questionRepository.deleteById(qId);
        redirectAttributes.addFlashAttribute("success", "Question removed from question bank.");
        return "redirect:/admin/exams/" + examId + "/questions";
    }

    // All Results & Remarks Management
    @GetMapping("/results")
    public String viewAllResults(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        model.addAttribute("admin", admin);
        model.addAttribute("submissions", examAttemptRepository.findAllByOrderByAttemptTimeDesc());
        return "admin-results";
    }

    @PostMapping("/remark/{id}")
    public String updateRemarks(@PathVariable Long id,
                                @RequestParam int adjustedScore,
                                @RequestParam(required = false) String adminRemarks,
                                @RequestParam(required = false) String status,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        ExamAttempt attempt = examAttemptRepository.findById(id).orElse(null);
        if (attempt != null) {
            attempt.setScore(adjustedScore);
            if (attempt.getTotalQuestions() > 0) {
                double pct = Math.round(((double) adjustedScore * 10000.0) / attempt.getTotalQuestions()) / 100.0;
                attempt.setPercentage(pct);
                int passReq = attempt.getExam() != null ? attempt.getExam().getPassingPercentage() : 50;
                attempt.setPassed(pct >= passReq);
                attempt.setGrade(calculateGrade(pct));
            }
            if (adminRemarks != null && !adminRemarks.isBlank()) {
                attempt.setAdminRemarks(adminRemarks);
            }
            attempt.setStatus(status != null && !status.isBlank() ? status : "REMARKED");
            examAttemptRepository.save(attempt);
            asyncAuditService.logEventAsync(admin.getUsername(), "ADMIN", "REMARK",
                    "Adjusted attempt #" + id + " score to " + adjustedScore + "/" + attempt.getTotalQuestions());
            redirectAttributes.addFlashAttribute("success", "Score & remarks updated for Attempt #" + id + ".");
        }
        return "redirect:/admin/results";
    }

    // Export Results as CSV
    @GetMapping("/results/export")
    public void exportResultsCsv(HttpSession session, HttpServletResponse response) throws IOException {
        if (getAdmin(session) == null) {
            response.sendRedirect("/login/admin");
            return;
        }
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"nexaassess-results.csv\"");
        PrintWriter writer = response.getWriter();
        writer.println("Attempt ID,Candidate,Email,Assessment,Score,Total,Percentage,Grade,Passed,Tab Switches,Status,Submitted At");
        for (ExamAttempt a : examAttemptRepository.findAllByOrderByAttemptTimeDesc()) {
            String candidate = a.getUser() != null ? safeCsv(a.getUser().getFullName()) : "Unknown";
            String email = a.getUser() != null ? safeCsv(a.getUser().getEmail()) : "";
            String exam = a.getExam() != null ? safeCsv(a.getExam().getTitle()) : "Unknown";
            writer.printf("%d,%s,%s,%s,%d,%d,%.2f,%s,%s,%d,%s,%s%n",
                    a.getId(), candidate, email, exam, a.getScore(), a.getTotalQuestions(),
                    a.getPercentage(), a.getGrade(), Boolean.TRUE.equals(a.getPassed()) ? "PASS" : "FAIL",
                    a.getTabSwitchCount(), a.getStatus(),
                    a.getAttemptTime() != null ? a.getAttemptTime().toString() : "");
        }
        writer.flush();
    }

    // Entry Test Applications Management
    @GetMapping("/applications")
    public String viewApplications(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        model.addAttribute("admin", admin);
        model.addAttribute("applications", examApplicationRepository.findAll());
        return "admin-applications";
    }

    @PostMapping("/applications/{id}/status")
    public String updateApplicationStatus(@PathVariable Long id,
                                          @RequestParam String status,
                                          @RequestParam(required = false) String adminNote,
                                          HttpSession session,
                                          RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        ExamApplication app = examApplicationRepository.findById(id).orElse(null);
        if (app != null) {
            app.setStatus(status.toUpperCase());
            if (adminNote != null) app.setAdminNote(adminNote);
            if (app.getAdmitCardCode() == null || app.getAdmitCardCode().isBlank()) {
                app.setAdmitCardCode("ADM-" + String.format("%05d", app.getId()));
            }
            examApplicationRepository.save(app);
            asyncAuditService.logEventAsync(admin.getUsername(), "ADMIN", "APPLICATION",
                    "Set application #" + id + " status to " + status.toUpperCase());
            redirectAttributes.addFlashAttribute("success", "Application #" + id + " marked as " + status.toUpperCase() + ".");
        }
        return "redirect:/admin/applications";
    }

    // Announcements Management
    @GetMapping("/announcements")
    public String manageAnnouncements(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        model.addAttribute("admin", admin);
        model.addAttribute("announcements", announcementRepository.findAllByOrderByCreatedAtDesc());
        return "admin-announcements";
    }

    @PostMapping("/announcements")
    public String postAnnouncement(@RequestParam String title,
                                   @RequestParam String message,
                                   @RequestParam(defaultValue = "INFO") String priority,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        announcementRepository.save(new Announcement(title, message, priority, admin.getUsername()));
        asyncAuditService.logEventAsync(admin.getUsername(), "ADMIN", "ANNOUNCEMENT", "Posted notice: " + title);
        redirectAttributes.addFlashAttribute("success", "Announcement published across the portal.");
        return "redirect:/admin/announcements";
    }

    @GetMapping("/announcements/{id}/delete")
    public String deleteAnnouncement(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        if (getAdmin(session) == null) return "redirect:/login/admin";
        announcementRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("success", "Announcement removed.");
        return "redirect:/admin/announcements";
    }

    // Audit Logs Viewer
    @GetMapping("/audit-logs")
    public String viewAuditLogs(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        model.addAttribute("admin", admin);
        model.addAttribute("logs", auditLogRepository.findTop100ByOrderByCreatedAtDesc());
        return "admin-audit-logs";
    }

    // Support Tickets Desk
    @GetMapping("/tickets")
    public String viewTickets(HttpSession session, Model model) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        model.addAttribute("admin", admin);
        model.addAttribute("tickets", supportTicketRepository.findAllByOrderByCreatedAtDesc());
        return "admin-tickets";
    }

    @PostMapping("/tickets/{id}/resolve")
    public String resolveTicket(@PathVariable Long id,
                                @RequestParam String status,
                                @RequestParam(required = false) String adminReply,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        Admin admin = getAdmin(session);
        if (admin == null) return "redirect:/login/admin";

        SupportTicket ticket = supportTicketRepository.findById(id).orElse(null);
        if (ticket != null) {
            ticket.setStatus(status);
            ticket.setAdminReply(adminReply);
            supportTicketRepository.save(ticket);
            redirectAttributes.addFlashAttribute("success", "Support ticket #" + id + " updated to " + status + ".");
        }
        return "redirect:/admin/tickets";
    }

    private String calculateGrade(double pct) {
        if (pct >= 90) return "A+";
        if (pct >= 80) return "A";
        if (pct >= 70) return "B+";
        if (pct >= 60) return "B";
        if (pct >= 50) return "C";
        return "F";
    }

    private String safeCsv(String val) {
        if (val == null) return "";
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }
}
