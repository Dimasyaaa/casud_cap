package ru.kolagmk.casud_cap.controller;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.DocumentRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.service.CacheService;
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
 */

@Controller
@RequestMapping("/api/admin/files")
public class FileUploadController {

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CacheService cacheService;

    // загрузка файла и создание записи о доке в бд
    @PostMapping("/upload")
    public String uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("uploadedById") Integer uploadedById,
            RedirectAttributes redirectAttributes) {

        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return "redirect:/login";
            }

            if (!currentUser.getId().equals(uploadedById)) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "Ошибка: нельзя загружать документ от имени другого пользователя");
                return "redirect:/admin/documents";
            }

            String fileName = fileStorageService.storeFile(file);

            User uploadedBy = userRepository.findById(uploadedById)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            if (title == null || title.trim().isEmpty()) {
                title = extractTitleFromFileName(file.getOriginalFilename());
            }

            Document document = new Document(title, fileName);
            document.setDescription(description);
            document.setFilePath("/uploads/" + fileName);
            document.setUploadedBy(uploadedBy);
            document.setFileSize(file.getSize());
            document.setFileType(file.getContentType());

            documentRepository.save(document);

            // Очищаем кэш документов и других связанных сущностей
            cacheService.clearDocumentsCache();
            cacheService.clearAssignmentsCache();
            cacheService.clearUsersAndAssignmentsCache();

            redirectAttributes.addFlashAttribute("successMessage", "Документ успешно загружен!");
            return "redirect:/admin/documents";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Ошибка при загрузке файла: " + e.getMessage());
            return "redirect:/admin/documents";
        }
    }

    /**
     * Извлечение названия документа из имени файла
     * Убирает расширение и пробелы
     */
    private String extractTitleFromFileName(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return "Без названия";
        }

        // убираем расширение
        String title = fileName;
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0) {
            title = fileName.substring(0, lastDotIndex);
        }

        // убираем пробелы по краям
        title = title.trim();

        // если после очистки пустое - возвращаем дефолтное
        if (title.isEmpty()) {
            return "Без названия";
        }

        return title;
    }

    // скачать файл (скачивание)
    @GetMapping("/download/{fileName}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String fileName) {
        try {
            Path filePath = fileStorageService.loadFiles(fileName);
            Resource resource = new UrlResource(filePath.toUri());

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

    // просмотр файла в браузере (отображение)
    @GetMapping("/view/{fileName}")
    public ResponseEntity<Resource> viewFile(@PathVariable String fileName) {
        try {
            Path filePath = fileStorageService.loadFiles(fileName);
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION,
                                "inline; filename=\"" + fileName + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
}