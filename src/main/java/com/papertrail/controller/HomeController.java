package com.papertrail.controller;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.jdbc.core.JdbcTemplate;

import jakarta.servlet.http.HttpSession;

@Controller
public class HomeController {

    private final JdbcTemplate jdbcTemplate;

    public HomeController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {

        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            return "redirect:/login";
        }

        Integer totalDocuments = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE user_id = ?",
                Integer.class,
                userId
        );

        model.addAttribute("totalDocuments", totalDocuments);
        List<Map<String, Object>> recentDocuments =
                jdbcTemplate.queryForList(
                        "SELECT document_name, file_type, uploaded_at " +
                                "FROM documents WHERE user_id = ? " +
                                "ORDER BY uploaded_at DESC LIMIT 5",
                        userId
                );

        model.addAttribute("recentDocuments", recentDocuments);

        model.addAttribute("fullName", session.getAttribute("fullName"));

        return "dashboard";
    }
}