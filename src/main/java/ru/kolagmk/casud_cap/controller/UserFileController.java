package ru.kolagmk.casud_cap.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import ru.kolagmk.casud_cap.service.FileStorageService;

import java.nio.file.Path;

@Controller
@RequestMapping("/api/user/files")
public class UserFileController {

    @Autowired
    private FileStorageService fileStorageService;

    // просмотр файла в браузере (для пользователей)
    @GetMapping("/view/{fileName}")
    @ResponseBody
    public ResponseEntity<Resource> viewFile(@PathVariable String fileName) {
        try {
            Path filePath = fileStorageService.loadFiles(fileName);
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                // Определяем тип контента
                MediaType contentType = getContentType(fileName);

                return ResponseEntity.ok()
                        .contentType(contentType)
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

    // Определение типа контента по расширению файла
    private MediaType getContentType(String fileName) {
        String lowerFileName = fileName.toLowerCase();

        if (lowerFileName.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF;
        } else if (lowerFileName.endsWith(".jpg") || lowerFileName.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        } else if (lowerFileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        } else if (lowerFileName.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        } else if (lowerFileName.endsWith(".txt")) {
            return MediaType.TEXT_PLAIN;
        } else if (lowerFileName.endsWith(".html") || lowerFileName.endsWith(".htm")) {
            return MediaType.TEXT_HTML;
        } else if (lowerFileName.endsWith(".xml")) {
            return MediaType.APPLICATION_XML;
        } else if (lowerFileName.endsWith(".json")) {
            return MediaType.APPLICATION_JSON;
        } else if (lowerFileName.endsWith(".doc")) {
            return new MediaType("application", "msword");
        } else if (lowerFileName.endsWith(".docx")) {
            return new MediaType("application", "vnd.openxmlformats-officedocument.wordprocessingml.document");
        } else if (lowerFileName.endsWith(".xls")) {
            return new MediaType("application", "vnd.ms-excel");
        } else if (lowerFileName.endsWith(".xlsx")) {
            return new MediaType("application", "vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        }

        // По умолчанию - бинарный файл
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}