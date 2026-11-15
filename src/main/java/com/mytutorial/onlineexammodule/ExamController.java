package com.mytutorial.onlineexammodule;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/admin")
public class ExamController {

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamAttemptRepository examAttemptRepository;

    @GetMapping("/dashboard")
    public String showAdminDashboard(HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("loggedInAdmin");
        if (admin == null) return "redirect:/login/admin";

        model.addAttribute("admin", admin);
        model.addAttribute("exams", examRepository.findAll());
        model.addAttribute("submissions", examAttemptRepository.findAll());
        return "admin-dashboard";
    }

    @GetMapping("/manage-exams")
    public String manageExams(HttpSession session, Model model) {
        Admin admin = (Admin) session.getAttribute("loggedInAdmin");
        if (admin == null) return "redirect:/login/admin";

        model.addAttribute("admin", admin);
        model.addAttribute("exams", examRepository.findAll());
        return "admin-manage-exams";
    }

    @GetMapping("/delete-exam/{id}")
    public String deleteExam(@PathVariable Long id, HttpSession session) {
        if (session.getAttribute("loggedInAdmin") == null) return "redirect:/login/admin";
        examRepository.deleteById(id);
        return "redirect:/admin/manage-exams";
    }

    // Exam creation utilizing the Factory Pattern
    @PostMapping("/create-exam")
    public String createExam(@RequestParam String title,
                             @RequestParam String description,
                             @RequestParam int timeLimitMinutes,
                             @RequestParam String examType,
                             @RequestParam(required = false) String institutionName,
                             @RequestParam(required = false) String testDate,
                             HttpSession session) {
        if (session.getAttribute("loggedInAdmin") == null) return "redirect:/login/admin";

        LocalDateTime parsedDate = (testDate != null && !testDate.isBlank()) ? LocalDateTime.parse(testDate) : null;

        Exam exam = ExamFactory.createExam(examType, title, description, timeLimitMinutes, institutionName, parsedDate);
        examRepository.save(exam);
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/add-question")
    public String addQuestion(@RequestParam Long examId,
                              @RequestParam String content,
                              @RequestParam String optionA,
                              @RequestParam String optionB,
                              @RequestParam String optionC,
                              @RequestParam String optionD,
                              @RequestParam String correctAnswer,
                              HttpSession session) {
        if (session.getAttribute("loggedInAdmin") == null) return "redirect:/login/admin";

        Exam exam = examRepository.findById(examId).orElse(null);
        if (exam != null) {
            Question q = new Question();
            q.setContent(content);
            q.setOptionA(optionA);
            q.setOptionB(optionB);
            q.setOptionC(optionC);
            q.setOptionD(optionD);
            q.setCorrectAnswer(correctAnswer);
            q.setExam(exam);
            questionRepository.save(q);
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/remark/{id}")
    public String updateRemarks(@PathVariable Long id,
                                @RequestParam int adjustedScore,
                                HttpSession session) {
        if (session.getAttribute("loggedInAdmin") == null) return "redirect:/login/admin";

        ExamAttempt attempt = examAttemptRepository.findById(id).orElse(null);
        if (attempt != null) {
            attempt.setScore(adjustedScore);
            examAttemptRepository.save(attempt);
        }
        return "redirect:/admin/dashboard";
    }
}