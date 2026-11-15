package com.mytutorial.onlineexammodule;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@Controller
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminRepository adminRepository;

    @GetMapping({"/", "/home"})
    public String showHome() {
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

    @PostMapping("/login/student")
    public String loginStudent(@RequestParam String username,
                               @RequestParam String password,
                               HttpSession session,
                               Model model) {
        User user = userRepository.findByUsernameAndPassword(username, password);
        if (user != null) {
            session.setAttribute("loggedInUser", user);
            return "redirect:/dashboard";
        }
        model.addAttribute("error", "Invalid student credentials.");
        return "login-student";
    }

    @PostMapping("/login/admin")
    public String loginAdmin(@RequestParam String username,
                             @RequestParam String password,
                             HttpSession session,
                             Model model) {
        Admin admin = adminRepository.findByUsernameAndPassword(username, password);
        if (admin != null) {
            session.setAttribute("loggedInAdmin", admin);
            return "redirect:/admin/dashboard";
        }
        model.addAttribute("error", "Invalid admin credentials.");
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
                               @RequestParam LocalDate birthDate,
                               @RequestParam String role,
                               Model model) {
        if (role.equalsIgnoreCase("ADMIN")) {
            if (adminRepository.findByUsername(username) != null) {
                model.addAttribute("error", "Admin username already exists.");
                return "register";
            }
            Admin newAdmin = new Admin();
            newAdmin.setUsername(username);
            newAdmin.setPassword(password);
            newAdmin.setEmail(email);
            adminRepository.save(newAdmin);
            return "login-admin";
        } else {
            if (userRepository.findByUsername(username) != null) {
                model.addAttribute("error", "Student username already exists.");
                return "register";
            }
            User newUser = new User();
            newUser.setUsername(username);
            newUser.setPassword(password);
            newUser.setEmail(email);
            newUser.setBirthDate(birthDate);
            userRepository.save(newUser);
            return "login-student";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/home";
    }
    @GetMapping("/contact")
    public String showContactPage() {
        return "contact";
    }
    @GetMapping("/login")
    public String redirectToStudentLogin() {
        return "redirect:/login/student";
    }
}