package com.papertrail.controller;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.jdbc.core.JdbcTemplate;

import jakarta.servlet.http.HttpSession;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
public class DocumentController {

    private final JdbcTemplate jdbcTemplate;

    public DocumentController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/documents")
    public String showDocuments(
            @RequestParam(required = false) String keyword,
            HttpSession session,
            Model model) {

        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            return "redirect:/login";
        }

        List<Map<String, Object>> documents;

        if (keyword == null || keyword.isBlank()) {

            documents = jdbcTemplate.queryForList(
                    "SELECT * FROM documents WHERE user_id = ? ORDER BY uploaded_at DESC",
                    userId
            );

        } else {

            documents = jdbcTemplate.queryForList(
                    "SELECT * FROM documents WHERE user_id = ? AND document_name LIKE ? ORDER BY uploaded_at DESC",
                    userId,
                    "%" + keyword.trim() + "%"
            );
        }

        model.addAttribute("documents", documents);
        model.addAttribute("keyword", keyword);

        return "documents";
    }

    @PostMapping("/upload")
    public String uploadDocument(
            @RequestParam("file") MultipartFile file,
            HttpSession session) {

        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            return "redirect:/login";
        }

        if (file.isEmpty()) {
            return "redirect:/documents";
        }

        try {
            String originalName = file.getOriginalFilename();

            if (originalName == null || originalName.isBlank()) {
                return "redirect:/documents";
            }

            String extension = originalName.substring(
                    originalName.lastIndexOf('.') + 1
            ).toLowerCase();

            if (!List.of("pdf", "docx", "txt").contains(extension)) {
                return "redirect:/documents";
            }

            Path uploadDirectory = Path.of("uploads").toAbsolutePath();

            Files.createDirectories(uploadDirectory);

            String storedName = UUID.randomUUID() + "." + extension;

            Path filePath = uploadDirectory.resolve(storedName);

            file.transferTo(filePath);

            jdbcTemplate.update(
                    "INSERT INTO documents " +
                            "(user_id, document_name, file_name, file_path, file_type, file_size) " +
                            "VALUES (?, ?, ?, ?, ?, ?)",
                    userId,
                    originalName,
                    storedName,
                    filePath.toString(),
                    file.getContentType(),
                    file.getSize()
            );

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/documents";
    }
    @GetMapping("/download/{id}")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable int id,
            HttpSession session) {

        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            List<Map<String, Object>> result =
                    jdbcTemplate.queryForList(
                            "SELECT * FROM documents WHERE id = ? AND user_id = ?",
                            id, userId
                    );

            if (result.isEmpty()) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> document = result.get(0);

            Path path = Path.of((String) document.get("file_path"));
            Resource resource = new UrlResource(path.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" +
                                    document.get("document_name") + "\"")
                    .body(resource);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
    @PostMapping("/delete/{id}")
    public String deleteDocument(
            @PathVariable int id,
            HttpSession session) {

        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            return "redirect:/login";
        }

        try {
            List<Map<String, Object>> result =
                    jdbcTemplate.queryForList(
                            "SELECT * FROM documents WHERE id = ? AND user_id = ?",
                            id, userId
                    );

            if (!result.isEmpty()) {

                String filePath = (String) result.get(0).get("file_path");

                Files.deleteIfExists(Path.of(filePath));

                jdbcTemplate.update(
                        "DELETE FROM documents WHERE id = ? AND user_id = ?",
                        id, userId
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "redirect:/documents";
    }
}