package com.mytutorial.onlineexammodule;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamAttemptRepository examAttemptRepository;

    @Autowired
    private AnnouncementRepository announcementRepository;

    @Autowired
    private SupportTicketRepository supportTicketRepository;

    @Autowired
    private AsyncAuditService asyncAuditService;

    @GetMapping({"/", "/home"})
    public String showHome(Model model) {
        model.addAttribute("totalExams", examRepository.countByActive(true));
        model.addAttribute("totalCandidates", userRepository.count());
        model.addAttribute("totalAttempts", examAttemptRepository.count());
        model.addAttribute("featuredExams", examRepository.findByActive(true).stream().limit(4).toList());
        model.addAttribute("announcements", announcementRepository.findTop5ByOrderByCreatedAtDesc());
        return "home";
    }

    @GetMapping("/login/student")
    public String showStudentLogin() {
        return "login-student";
    }

    @GetMapping("/login/admin")
    public String showAdminLogin() {
        return "login-admin";
    }

    @GetMapping("/forgot-password")
    public String showForgotPassword() {
        return "forgot-password";
    }

    @PostMapping("/login/student")
    public String loginStudent(@RequestParam String username,
                               @RequestParam String password,
                               HttpSession session,
                               Model model) {
        User user = userRepository.findByUsernameAndPassword(username.trim(), password);
        if (user != null) {
            session.setAttribute("loggedInUser", user);
            asyncAuditService.logEventAsync(user.getUsername(), "STUDENT", "LOGIN", "Candidate signed into NexaAssess Portal.");
            return "redirect:/dashboard";
        }
        model.addAttribute("error", "Invalid student username or password.");
        return "login-student";
    }

    @PostMapping("/login/admin")
    public String loginAdmin(@RequestParam String username,
                             @RequestParam String password,
                             HttpSession session,
                             Model model) {
        Admin admin = adminRepository.findByUsernameAndPassword(username.trim(), password);
        if (admin != null) {
            session.setAttribute("loggedInAdmin", admin);
            asyncAuditService.logEventAsync(admin.getUsername(), "ADMIN", "LOGIN", "Administrator signed into Command Center.");
            return "redirect:/admin/dashboard";
        }
        model.addAttribute("error", "Invalid administrator credentials.");
        return "login-admin";
    }

    @GetMapping("/register")
    public String showRegisterForm() {
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@RequestParam String username,
                               @RequestParam String password,
                               @RequestParam String email,
                               @RequestParam(required = false) String fullName,
                               @RequestParam(required = false) String department,
                               @RequestParam(required = false) LocalDate birthDate,
                               @RequestParam(defaultValue = "CANDIDATE") String role,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        String cleanUser = username.trim();
        if ("ADMIN".equalsIgnoreCase(role)) {
            if (adminRepository.findByUsername(cleanUser) != null) {
                model.addAttribute("error", "Admin username already exists.");
                return "register";
            }
            Admin newAdmin = new Admin();
            newAdmin.setUsername(cleanUser);
            newAdmin.setPassword(password);
            newAdmin.setEmail(email);
            adminRepository.save(newAdmin);
            asyncAuditService.logEventAsync(cleanUser, "ADMIN", "REGISTER", "New administrator account created.");
            redirectAttributes.addFlashAttribute("success", "Admin account created! You can sign in now.");
            return "redirect:/login/admin";
        } else {
            if (userRepository.findByUsername(cleanUser) != null) {
                model.addAttribute("error", "Student username already exists.");
                return "register";
            }
            User newUser = new User();
            newUser.setUsername(cleanUser);
            newUser.setPassword(password);
            newUser.setEmail(email);
            newUser.setFullName(fullName);
            newUser.setDepartment(department);
            newUser.setBirthDate(birthDate);
            newUser.setRole("CANDIDATE");
            userRepository.save(newUser);
            asyncAuditService.logEventAsync(cleanUser, "STUDENT", "REGISTER", "New candidate account registered.");
            redirectAttributes.addFlashAttribute("success", "Candidate account created! Welcome to NexaAssess.");
            return "redirect:/login/student";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        User u = (User) session.getAttribute("loggedInUser");
        Admin a = (Admin) session.getAttribute("loggedInAdmin");
        if (u != null) asyncAuditService.logEventAsync(u.getUsername(), "STUDENT", "LOGOUT", "Candidate signed out.");
        if (a != null) asyncAuditService.logEventAsync(a.getUsername(), "ADMIN", "LOGOUT", "Administrator signed out.");
        session.invalidate();
        return "redirect:/home";
    }

    @GetMapping("/contact")
    public String showContactPage() {
        return "contact";
    }

    @PostMapping("/contact")
    public String submitSupportTicket(@RequestParam String senderName,
                                      @RequestParam String senderEmail,
                                      @RequestParam String category,
                                      @RequestParam String subject,
                                      @RequestParam String message,
                                      RedirectAttributes redirectAttributes) {
        SupportTicket ticket = new SupportTicket();
        ticket.setSenderName(senderName);
        ticket.setSenderEmail(senderEmail);
        ticket.setCategory(category);
        ticket.setSubject(subject);
        ticket.setMessage(message);
        ticket.setStatus("OPEN");
        supportTicketRepository.save(ticket);

        asyncAuditService.logEventAsync(senderName, "PUBLIC", "TICKET_CREATE", "Submitted support ticket: " + subject);
        redirectAttributes.addFlashAttribute("success", "Support ticket #" + ticket.getId() + " received! Our team will respond shortly.");
        return "redirect:/contact";
    }

    @GetMapping("/login")
    public String redirectToStudentLogin() {
        return "redirect:/login/student";
    }
}
