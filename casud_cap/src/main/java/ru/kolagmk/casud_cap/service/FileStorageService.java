package ru.kolagmk.casud_cap.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * сервис для работы с файловым хранилищем
 * умеет:
 * сохранять
 * загружать,
 * удалять файлы
 * безопасная работа с файлами(нормализация путей и обработка ошибок)
 */

@Service
public class FileStorageService {

    private final Path fileStorageLocation;

    //путь к папке файлов
    public FileStorageService(@Value("${file.upload-dir}") String uploadDir) {
        this.fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.fileStorageLocation);
        } catch (IOException e) {
            throw new RuntimeException("Не получилось создать папку для загрузки файлов!!!", e);
        }
    }

    //сохранение фала
    public String storeFile(MultipartFile file) {
        String originalFileName = file.getOriginalFilename();

        //получение расширения файла
        String fileExtension = "";
        if (originalFileName != null && originalFileName.contains(".")) {
            fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
        }

        String fileName = UUID.randomUUID().toString() + fileExtension;

        try {
            Path targetLocation = this.fileStorageLocation.resolve(fileName);
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            return fileName;
        } catch (IOException e) {
            throw new RuntimeException("Не удалось сохранить файл!!!", e);
        }
    }

    //загрузка файла ля скачивания
    public Path loadFiles(String fileName){
        return this.fileStorageLocation.resolve(fileName).normalize();
    }

    // удаление файла
    public void deleteFile(String fileName) {
        try {
            Path filePath = this.fileStorageLocation.resolve(fileName).normalize();
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new RuntimeException("не удалось удалить файл: " + fileName, e);
        }
    }
}