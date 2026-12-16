package com.papertrail.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Controller
public class RegisterController {

    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    public RegisterController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String password,
            Model model) {

        if (fullName.isBlank() || email.isBlank() || password.isBlank()) {
            model.addAttribute("error", "All fields are required.");
            return "register";
        }

        if (password.length() < 8) {
            model.addAttribute("error",
                    "Password must contain at least 8 characters.");
            return "register";
        }

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?",
                Integer.class, email
        );

        if (count != null && count > 0) {
            model.addAttribute("error",
                    "This email is already registered.");
            return "register";
        }

        String hashedPassword = encoder.encode(password);

        jdbcTemplate.update(
                "INSERT INTO users (full_name, email, password_hash) VALUES (?, ?, ?)",
                fullName, email, hashedPassword
        );

        model.addAttribute("success",
                "Registration successful! You can now log in.");

        return "register";
    }
}