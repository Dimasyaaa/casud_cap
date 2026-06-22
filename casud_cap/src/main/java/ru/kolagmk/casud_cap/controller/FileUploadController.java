package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.DocumentRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.service.FileStorageService;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.UrlResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import jakarta.servlet.http.HttpSession;

import java.nio.file.Path;

/**
 * контроллер для управления загрузкой и скачиванием файлов.
 * эндпоинты для:
 * загрузки файлов с созданием соответствующего дока
 * скачивания файлов
 */

@Controller
@RequestMapping("/api/admin/files")
public class FileUploadController {

    //репозитории

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private UserRepository userRepository;

    //загрузка файла и создание записи о доке в бд
    //проверка прав пользователя и валидацию данных
    @PostMapping("/upload")
    public String uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("uploadedById") Integer uploadedById,
            HttpSession session,
            Model model) {

        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return "redirect:/login";
            }

            // проверка,что загружает тот же пользователь, что и в сессии
            if (!currentUser.getId().equals(uploadedById)) {
                model.addAttribute("error", "Ошибка: нельзя загружать документ от имени другого пользователя");
                return "documents/upload";
            }

            String fileName = fileStorageService.storeFile(file);

            User uploadedBy = userRepository.findById(uploadedById)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            Document document = new Document(title, fileName);
            document.setDescription(description);
            document.setFilePath("/uploads/" + fileName);
            document.setUploadedBy(uploadedBy);
            document.setFileSize(file.getSize());
            document.setFileType(file.getContentType());

            documentRepository.save(document);

            session.setAttribute("uploadSuccess", "Документ успешно загружен");

            return "redirect:/web/documents";

        } catch (Exception e) {
            model.addAttribute("error", "Ошибка при загрузке файла: " + e.getMessage());
            return "documents/upload";
        }
    }

    // скачать файл по его имени из файлового хранилища
    @GetMapping("/download/{fileName}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String fileName) {
        try {
            Path filePath = fileStorageService.loadFiles(fileName);
            Resource resource = new UrlResource(filePath.toUri());

            // заголовок Content‑Disposition для принудительного скачивания файла
            if (resource.exists() && resource.isReadable()) {
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION,
                                "attachment; filename=\"" + fileName + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
}