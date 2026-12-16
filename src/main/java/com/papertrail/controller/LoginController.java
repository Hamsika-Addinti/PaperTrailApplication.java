package com.papertrail.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Map;

@Controller
public class LoginController {

    private final JdbcTemplate jdbcTemplate;

    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    public LoginController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String loginUser(
            @RequestParam String email,
            @RequestParam String password,
            HttpSession session,
            Model model) {

        List<Map<String, Object>> users = jdbcTemplate.queryForList(
                "SELECT * FROM users WHERE email = ?",
                email
        );

        if (users.isEmpty()) {
            model.addAttribute("error",
                    "Account not found. Please register first.");
            return "login";
        }

        Map<String, Object> user = users.get(0);

        String storedPassword =
                (String) user.get("password_hash");

        if (!encoder.matches(password, storedPassword)) {
            model.addAttribute("error",
                    "Incorrect password. Please try again.");
            return "login";
        }

        session.setAttribute("userId", user.get("id"));
        session.setAttribute("fullName", user.get("full_name"));

        return "redirect:/dashboard";
    }
    @GetMapping("/logout")
    public String logout(HttpSession session) {

        session.invalidate();

        return "redirect:/login";
    }
}