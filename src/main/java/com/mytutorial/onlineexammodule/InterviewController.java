package com.mytutorial.onlineexammodule;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class InterviewController {

    @GetMapping("/admin/interviews")
    public String showInterviewDashboard(@RequestParam(name = "track", defaultValue = "technical") String track,
                                         HttpSession session,
                                         Model model) {
        User user = (User) session.getAttribute("loggedInUser");
        if (user == null || (!"ADMIN".equalsIgnoreCase(user.getRole()) && !"RECRUITER".equalsIgnoreCase(user.getRole()))) {
            return "redirect:/login";
        }

        model.addAttribute("activeTrack", track);
        model.addAttribute("user", user);
        return "admin-interviews";
    }
}